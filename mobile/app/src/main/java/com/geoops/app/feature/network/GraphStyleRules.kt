package com.geoops.app.feature.network

import com.geoops.app.domain.model.EntityType
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object GraphStyleRules {
    fun nodeRadiusDp(degree: Int, type: EntityType): Float {
        val base = 3f + sqrt(max(0, degree).toFloat()) * 1.4f
        val facilityOffset = if (type == EntityType.Facility) 1f else 0f
        return min(9.5f, base + facilityOffset)
    }

    fun edgeWidthDp(weight: Double): Float =
        min(2.4f, 0.75f + max(0.0, weight).toFloat() * 0.25f)

    fun densityScale(widthDp: Float, heightDp: Float, nodeCount: Int): Float {
        if (widthDp <= 0f || heightDp <= 0f || nodeCount <= 0) return 1f
        val areaPerNode = widthDp * heightDp / nodeCount.toFloat()
        return min(1f, sqrt(areaPerNode) / 24f).coerceAtLeast(0.65f)
    }
}
