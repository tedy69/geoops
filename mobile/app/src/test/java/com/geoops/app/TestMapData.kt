package com.geoops.app

import com.geoops.app.data.local.geo.MapBoundaries
import com.geoops.app.domain.geo.GeoJsonBounds
import java.io.File

object TestMapData {
    fun loadBoundaries(): MapBoundaries {
        val shared = File(System.getProperty("geoops.shared") ?: "../../shared")
        val country = File(shared, "map-styles/indonesia-country.geojson").readText()
        val provinces = File(shared, "map-styles/indonesia-provinces.geojson").readText()
        return MapBoundaries(
            countryGeoJson = country,
            provinceGeoJson = provinces,
            indonesiaBounds = requireNotNull(GeoJsonBounds.boundsOf(country)),
        )
    }
}
