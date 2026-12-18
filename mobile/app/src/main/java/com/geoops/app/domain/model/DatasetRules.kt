package com.geoops.app.domain.model

import java.time.LocalDate
import java.time.ZoneId

object FilterRules {
    private val slugPattern = Regex("^[a-z][a-z0-9-]{0,63}$")
    private val maxSearchLength = 160

    fun validate(filter: Filter, regionCodes: Set<String>) {
        if (filter.startInclusive != null && filter.endExclusive != null &&
            !filter.startInclusive.isBefore(filter.endExclusive)
        ) {
            throw IllegalArgumentException("The end date must follow the start date.")
        }
        if (filter.categories.distinct().size != filter.categories.size ||
            filter.categories.any { !slugPattern.matches(it) }
        ) {
            throw IllegalArgumentException("Use unique category IDs in lowercase.")
        }
        if (filter.regionCodes.distinct().size != filter.regionCodes.size ||
            filter.regionCodes.any { it !in regionCodes }
        ) {
            throw IllegalArgumentException("Use unique region codes from the bundled province catalog.")
        }
    }

    fun validateSearch(text: String) {
        if (text.trim().length > maxSearchLength) {
            throw IllegalArgumentException("Use up to 160 characters to search records.")
        }
    }

    fun validateTable(options: TableOptions) {
        if (options.pageSize !in 1..100) {
            throw IllegalArgumentException("Page size must be between 1 and 100.")
        }
        validateSearch(options.search)
    }

    fun previousPeriod(
        filter: Filter,
        coverage: Pair<LocalDate, LocalDate>?,
    ): Pair<LocalDate, LocalDate>? {
        val start = filter.startInclusive ?: return null
        val end = filter.endExclusive ?: return null
        val (first, last) = coverage ?: return null
        val span = java.time.temporal.ChronoUnit.DAYS.between(start, end)
        val previousStart = start.minusDays(span)
        return if (!previousStart.isBefore(first) && !end.isAfter(last.plusDays(1))) {
            previousStart to start
        } else {
            null
        }
    }
}

object DatasetRules {
    private val idPattern = Regex("^[A-Za-z0-9][A-Za-z0-9_.-]{0,63}$")
    private val categoryPattern = Regex("^[a-z][a-z0-9-]{0,63}$")
    private val unitPattern = Regex("^[a-z][a-z0-9-]{0,31}$")
    private val regionPattern = Regex("^ID-[A-Z]{2}$")
    private val timestampPattern = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{3})?Z$")

    val zone: ZoneId = ZoneId.of("Asia/Jakarta")

    fun validate(records: DatasetRecords) {
        validateMetadata(records.metadata)
        val regionCodes = records.regions.keys
        val facilityIds = mutableSetOf<String>()
        records.facilities.forEach { facility ->
            validateId(facility.id, "Facility")
            require(facilityIds.add(facility.id)) { "Use a unique ID for each facility." }
            validateLabel(facility.name, "Facility")
            validateLocation(facility.regionCode, facility.coordinates, regionCodes, "Facility")
        }
        val assetIds = mutableSetOf<String>()
        records.assets.forEach { asset ->
            validateId(asset.id, "Asset")
            require(assetIds.add(asset.id)) { "Use a unique ID for each asset." }
            validateLabel(asset.name, "Asset")
            require(asset.facilityId in facilityIds) { "Choose a facility ID defined in the file." }
            validateLocation(asset.regionCode, asset.coordinates, regionCodes, "Asset")
        }
        val activityIds = mutableSetOf<String>()
        records.activities.forEach { activity ->
            validateId(activity.id, "Activity")
            require(activityIds.add(activity.id)) { "Use a unique ID for each activity." }
            require(activity.assetId in assetIds) { "Choose an asset ID defined in the file." }
            validateLocation(activity.regionCode, activity.coordinates, regionCodes, "Activity")
            require(categoryPattern.matches(activity.category)) {
                "Use a category ID in lowercase."
            }
            require(unitPattern.matches(activity.unit)) { "Use a unit ID in lowercase." }
            require(activity.value.isFinite()) { "Use a finite numeric value." }
            require(activity.localDate.year in 0..9999) { "Use a timestamp with a four-digit local year." }
        }
        val relationshipIds = mutableSetOf<String>()
        val pairs = mutableSetOf<Pair<String, String>>()
        records.relationships.forEach { relationship ->
            validateId(relationship.id, "Relationship")
            require(relationshipIds.add(relationship.id)) { "Use a unique ID for each relationship." }
            require(relationship.source != relationship.target) {
                "Choose two different entities defined in the file."
            }
            val ids = listOf(relationship.source, relationship.target)
            require(ids.all { endpoint ->
                when (endpoint.type) {
                    EntityType.Asset -> endpoint.id in assetIds
                    EntityType.Facility -> endpoint.id in facilityIds
                }
            }) { "Choose two different entities defined in the file." }
            require(relationship.weight.isFinite() && relationship.weight > 0.0) {
                "Use a positive, finite weight."
            }
            val pair = relationship.source.nodeId to relationship.target.nodeId
            val ordered = if (pair.first <= pair.second) pair else pair.second to pair.first
            require(pairs.add(ordered)) { "Keep one undirected link per pair of entities." }
        }
    }

    fun parseTimestamp(raw: String): java.time.Instant {
        require(timestampPattern.matches(raw)) { "Expected a valid UTC timestamp with Z." }
        val instant = java.time.Instant.parse(raw)
        require(localDate(instant).year in 0..9999) {
            "Use a timestamp with a four-digit local year."
        }
        return instant
    }

    fun localDate(instant: java.time.Instant): LocalDate = instant.atZone(zone).toLocalDate()

    fun graphPosition(ordinal: Int, totalEntities: Int): GraphPosition {
        if (totalEntities <= 0) return GraphPosition(0.0, 0.0)
        val angle = (ordinal.toDouble() / totalEntities.toDouble()) * Math.PI * 2.0
        return GraphPosition(kotlin.math.cos(angle), kotlin.math.sin(angle))
    }

    private fun validateMetadata(metadata: DatasetMetadata) {
        require(metadata.schemaVersion == 1 && metadata.datasetVersion > 0) {
            "Dataset metadata must use schema version 1 and a positive version."
        }
        require(idPattern.matches(metadata.datasetId)) { "Use a valid dataset ID." }
        require(metadata.label.isNotBlank() && metadata.label.length <= 160) { "Use a valid dataset label." }
        require(metadata.provenance.isNotBlank() && metadata.provenance.length <= 160) {
            "Use a valid provenance label."
        }
        require(metadata.timeZone == "Asia/Jakarta") {
            "Dataset metadata must use the Asia/Jakarta time zone."
        }
    }

    private fun validateId(id: String, subject: String) {
        require(idPattern.matches(id)) {
            "$subject IDs use up to 64 letters, digits, periods, hyphens or underscores."
        }
    }

    private fun validateLabel(label: String, subject: String) {
        require(label.isNotBlank() && label.length <= 160 && !label.contains('\u0000')) {
            "$subject names use 1 to 160 characters."
        }
    }

    private fun validateLocation(
        regionCode: String,
        coordinates: Coordinates,
        regionCodes: Set<String>,
        subject: String,
    ) {
        require(regionPattern.matches(regionCode) && regionCode in regionCodes) {
            "$subject region codes must exist in the bundled province catalog."
        }
        require(coordinates.longitude in -180.0..180.0 && coordinates.latitude in -90.0..90.0) {
            "Use longitude from -180 to 180 and latitude from -90 to 90."
        }
    }
}
