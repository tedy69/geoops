package com.geoops.app.data.repository

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.SortColumn
import com.geoops.app.domain.model.SortDirection
import com.geoops.app.domain.model.TableOptions

internal object ActivitySqlBuilder {
    private const val FROM =
        "FROM activities a " +
            "INNER JOIN assets asset ON asset.id = a.assetId " +
            "INNER JOIN regions region ON region.code = a.regionCode"

    private data class Where(val sql: String, val args: List<Any>)

    fun filteredActivities(filter: Filter): SupportSQLiteQuery {
        val where = filterWhere(filter)
        return query(
            "SELECT a.*, asset.name AS assetName, region.name AS regionName $FROM${where.sql} ORDER BY a.sourceOrder ASC",
            where.args,
        )
    }

    fun count(filter: Filter, search: String? = null): SupportSQLiteQuery {
        val where = filterWhere(filter, search)
        return query("SELECT COUNT(*) $FROM${where.sql}", where.args)
    }

    fun page(filter: Filter, options: TableOptions): SupportSQLiteQuery {
        val where = filterWhere(filter, options.search)
        val order = orderBy(options)
        val offset = options.page * options.pageSize
        return query(
            "SELECT a.*, asset.name AS assetName, region.name AS regionName $FROM${where.sql} " +
                "ORDER BY $order LIMIT ? OFFSET ?",
            where.args + listOf(options.pageSize, offset),
        )
    }

    fun activeAssets(filter: Filter): SupportSQLiteQuery {
        val where = filterWhere(filter)
        return query(
            "SELECT DISTINCT asset.id AS id, asset.name AS name, asset.facilityId AS facilityId, " +
                "asset.regionCode AS regionCode, assetRegion.name AS regionName, " +
                "asset.longitude AS longitude, asset.latitude AS latitude $FROM " +
                "INNER JOIN regions assetRegion ON assetRegion.code = asset.regionCode${where.sql} " +
                "ORDER BY asset.id ASC",
            where.args,
        )
    }

    private fun filterWhere(filter: Filter, search: String? = null): Where {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<Any>()
        filter.startInclusive?.let {
            clauses += "a.localDate >= ?"
            args += it.toString()
        }
        filter.endExclusive?.let {
            clauses += "a.localDate < ?"
            args += it.toString()
        }
        if (filter.categories.isNotEmpty()) {
            clauses += "a.category IN (${placeholders(filter.categories.size)})"
            args.addAll(filter.categories)
        }
        if (filter.regionCodes.isNotEmpty()) {
            clauses += "a.regionCode IN (${placeholders(filter.regionCodes.size)})"
            args.addAll(filter.regionCodes)
        }
        val text = search?.trim()?.lowercase().orEmpty()
        if (text.isNotEmpty()) {
            clauses += (
                "(instr(lower(a.id), ?) > 0 " +
                    "OR instr(lower(asset.name), ?) > 0 " +
                    "OR instr(lower(a.category), ?) > 0 " +
                    "OR instr(lower(a.regionCode), ?) > 0 " +
                    "OR instr(lower(region.name), ?) > 0 " +
                    "OR instr(lower(replace(a.category, '-', ' ')), ?) > 0)"
                )
            repeat(6) { args += text }
        }
        return if (clauses.isEmpty()) {
            Where("", emptyList())
        } else {
            Where(" WHERE ${clauses.joinToString(" AND ")}", args)
        }
    }

    private fun orderBy(options: TableOptions): String {
        val direction = if (options.sort.direction == SortDirection.Asc) "ASC" else "DESC"
        return when (options.sort.column) {
            SortColumn.Timestamp -> "a.timestampEpochMillis $direction, a.id ASC"
            SortColumn.ActivityId -> "a.id $direction, a.id ASC"
            SortColumn.Asset -> "asset.name $direction, a.id ASC"
            SortColumn.Region -> "region.name $direction, a.id ASC"
            SortColumn.Category -> "a.category $direction, a.id ASC"
            SortColumn.Status ->
                "CASE a.status WHEN 'completed' THEN 0 WHEN 'scheduled' THEN 1 " +
                    "WHEN 'needs-review' THEN 2 ELSE 3 END $direction, a.id ASC"
            SortColumn.Value -> "a.unit ASC, a.value $direction, a.id ASC"
        }
    }

    private fun placeholders(count: Int): String = List(count) { "?" }.joinToString(", ")

    private fun query(sql: String, args: List<Any>): SupportSQLiteQuery =
        SimpleSQLiteQuery(sql, args.toTypedArray())
}
