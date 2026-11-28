package org.fossify.gallery.compose.screens.viewer

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs

private const val DOUBLE_TAP_SLOP_MULTIPLIER = 4f
private const val SLOP_HALF_FACTOR = 0.5f

internal suspend fun PointerInputScope.handleZoomTapAndHoldGestures(
    state: ZoomState,
    onSingleTap: () -> Unit,
    onDoubleTap: ((Offset, IntSize) -> Unit)?,
    preferFillOnDoubleTap: Boolean,
    snapToFill: Boolean,
    onSnapToFill: (() -> Unit)?,
    onLongPressStart: (() -> Unit)?,
    onLongPressEnd: (() -> Unit)?,
) {
    val touchSlop = viewConfiguration.touchSlop
    val doubleTapSlop = touchSlop * DOUBLE_TAP_SLOP_MULTIPLIER
    val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis
    val longPressTimeout = viewConfiguration.longPressTimeoutMillis

    awaitEachGesture {
        val firstDown = awaitFirstDown(requireUnconsumed = false)
        val firstUp = withTimeoutOrNull(longPressTimeout) {
            waitForUpWithinSlop(firstDown.position, touchSlop)
        }
        if (firstUp == null) {
            awaitLongPressHoldIfStillDown(
                startPosition = firstDown.position,
                touchSlop = touchSlop,
                onLongPressStart = onLongPressStart,
                onLongPressEnd = onLongPressEnd,
            )
            return@awaitEachGesture
        }

        val secondDown = awaitSecondTapDown(doubleTapTimeout)
        if (secondDown == null || (secondDown.position - firstDown.position).getDistance() > doubleTapSlop) {
            onSingleTap()
            return@awaitEachGesture
        }

        val result = trackSecondTapOrOneHandedZoom(
            secondDown = secondDown,
            touchSlop = touchSlop,
            state = state,
            size = size,
        )
        when (result) {
            SecondTapOutcome.ONE_HANDED_ZOOM -> {
                if (snapToFill && state.snapToFillIfClose()) onSnapToFill?.invoke()
            }
            SecondTapOutcome.DOUBLE_TAP -> {
                onDoubleTap?.invoke(secondDown.position, size)
                    ?: state.cycleZoom(secondDown.position, size, preferFill = preferFillOnDoubleTap)
            }
            SecondTapOutcome.CANCELLED -> Unit
        }
    }
}

private enum class SecondTapOutcome {
    DOUBLE_TAP,
    ONE_HANDED_ZOOM,
    CANCELLED,
}

private suspend fun AwaitPointerEventScope.awaitLongPressHoldIfStillDown(
    startPosition: Offset,
    touchSlop: Float,
    onLongPressStart: (() -> Unit)?,
    onLongPressEnd: (() -> Unit)?,
) {
    if (onLongPressStart == null) return
    val changes = currentEvent.changes
    val first = changes.firstOrNull() ?: return
    val singleHeld = changes.count { it.pressed } == 1 &&
        (first.position - startPosition).getDistance() <= touchSlop
    if (!singleHeld) return
    onLongPressStart()
    try {
        while (true) {
            val ev = awaitPointerEvent()
            ev.changes.filter { it.positionChanged() }.forEach { it.consume() }
            if (ev.changes.none { it.pressed }) break
        }
    } finally {
        onLongPressEnd?.invoke()
    }
}

private suspend fun AwaitPointerEventScope.awaitSecondTapDown(
    timeoutMillis: Long,
): PointerInputChange? = withTimeoutOrNull(timeoutMillis) {
    var down: PointerInputChange? = null
    while (down == null) {
        val ev = awaitPointerEvent()
        down = ev.changes.firstOrNull { it.pressed && !it.previousPressed }
    }
    down
}

private suspend fun AwaitPointerEventScope.trackSecondTapOrOneHandedZoom(
    secondDown: PointerInputChange,
    touchSlop: Float,
    state: ZoomState,
    size: IntSize,
): SecondTapOutcome {
    val anchor = secondDown.position
    var lastY = anchor.y
    var didOneHandedDrag = false
    var outcome: SecondTapOutcome? = null
    try {
        while (outcome == null) {
            val ev = awaitPointerEvent()
            val active = ev.changes.firstOrNull { it.id == secondDown.id }
            outcome = checkSecondTapTerminalOutcome(ev, active, anchor, touchSlop, didOneHandedDrag)
            if (outcome == null && active != null) {
                didOneHandedDrag = applyOneHandedZoomStep(
                    active = active,
                    anchor = anchor,
                    lastY = lastY,
                    touchSlop = touchSlop,
                    alreadyZooming = didOneHandedDrag,
                    state = state,
                    size = size,
                )
                lastY = active.position.y
            }
        }
    } finally {
        state.oneHandedZoomActive = false
    }
    return outcome
}

private fun checkSecondTapTerminalOutcome(
    ev: PointerEvent,
    active: PointerInputChange?,
    anchor: Offset,
    touchSlop: Float,
    didOneHandedDrag: Boolean,
): SecondTapOutcome? = when {
    ev.changes.count { it.pressed } > 1 -> SecondTapOutcome.CANCELLED
    active == null || !active.pressed -> {
        if (didOneHandedDrag) SecondTapOutcome.ONE_HANDED_ZOOM else SecondTapOutcome.DOUBLE_TAP
    }
    !didOneHandedDrag && isHorizontalDragPastSlop(active.position, anchor, touchSlop) -> {
        SecondTapOutcome.CANCELLED
    }
    else -> null
}

private fun isHorizontalDragPastSlop(position: Offset, anchor: Offset, touchSlop: Float): Boolean {
    val totalDx = abs(position.x - anchor.x)
    val totalDy = abs(position.y - anchor.y)
    return totalDx > touchSlop && totalDx > totalDy
}

private fun applyOneHandedZoomStep(
    active: PointerInputChange,
    anchor: Offset,
    lastY: Float,
    touchSlop: Float,
    alreadyZooming: Boolean,
    state: ZoomState,
    size: IntSize,
): Boolean {
    val zooming = alreadyZooming || abs(active.position.y - anchor.y) > touchSlop * SLOP_HALF_FACTOR
    if (!zooming) return false
    state.oneHandedZoomActive = true
    val dy = active.position.y - lastY
    if (dy != 0f) {
        state.onTransform(anchor, Offset.Zero, computeOneHandedZoomFactor(dy), size)
    }
    active.consume()
    return true
}

private suspend fun AwaitPointerEventScope.waitForUpWithinSlop(
    startPosition: Offset,
    touchSlop: Float,
): PointerInputChange? {
    while (true) {
        val event = awaitPointerEvent()
        if (event.changes.count { it.pressed } > 1) return null
        val change = event.changes.firstOrNull() ?: return null
        val withinSlop = (change.position - startPosition).getDistance() <= touchSlop
        if (!change.pressed) return if (!change.isConsumed && withinSlop) change else null
        if (change.isConsumed || !withinSlop) return null
    }
}

internal suspend fun PointerInputScope.handleZoomTransformGestures(
    state: ZoomState,
    onZoomGestureStart: (() -> Unit)?,
    snapToFill: Boolean,
    onSnapToFill: (() -> Unit)?,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var zoomStartNotified = false
        var didPinch = false
        do {
            val event = awaitPointerEvent()
            if (state.oneHandedZoomActive) continue
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount >= 2) didPinch = true
            if (state.isZoomed || pressedCount >= 2) {
                if (!state.isZoomed && !zoomStartNotified) {
                    zoomStartNotified = true
                    onZoomGestureStart?.invoke()
                }
                applyZoomTransformEvent(event, state, size)
            }
        } while (event.changes.any { it.pressed })
        if (snapToFill && didPinch && state.snapToFillIfClose()) {
            onSnapToFill?.invoke()
        }
    }
}

private fun applyZoomTransformEvent(
    event: PointerEvent,
    state: ZoomState,
    size: IntSize,
) {
    val zoom = event.calculateZoom()
    val pan = event.calculatePan()
    if (zoom != 1f || pan != Offset.Zero) {
        state.onTransform(event.calculateCentroid(), pan, zoom, size)
        event.changes.forEach { if (it.positionChanged()) it.consume() }
    }
}
