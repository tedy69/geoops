package com.geoops.app.feature.network

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged

@Composable
internal fun Modifier.graphGestures(
    onTap: (Offset) -> Unit,
    onPan: (Offset) -> Unit,
    onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
): Modifier {
    val currentOnTap = rememberUpdatedState(onTap)
    val currentOnPan = rememberUpdatedState(onPan)
    val currentOnTransform = rememberUpdatedState(onTransform)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startPosition = down.position
            var transformed = false
            var active = true
            while (active) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) {
                    active = false
                    break
                }
                if (pressed.size >= 2) {
                    val zoomChange = event.calculateZoom()
                    val panChange = event.calculatePan()
                    val centroid = event.calculateCentroid(useCurrent = false)
                    if (!transformed) transformed = true
                    if (centroid.isSpecified &&
                        ((zoomChange != 1f && zoomChange.isFinite()) || panChange != Offset.Zero)
                    ) {
                        currentOnTransform.value(centroid, panChange, zoomChange)
                    }
                    event.changes.forEach { change ->
                        if (change.positionChanged()) change.consume()
                    }
                } else {
                    val change = pressed.first()
                    val delta = change.position - change.previousPosition
                    if (!transformed &&
                        (change.position - startPosition).getDistance() > viewConfiguration.touchSlop
                    ) {
                        transformed = true
                    }
                    if (transformed && delta != Offset.Zero) {
                        currentOnPan.value(delta)
                        change.consume()
                    }
                    if (transformed) {
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                }
            }
            if (!transformed) {
                currentOnTap.value(startPosition)
            }
        }
    }
}
