package com.example.core.model

import kotlin.math.abs

data class GridCellRect(
    val pageIndex: Int,
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int
)

data class OccupiedCell(
    val pageIndex: Int,
    val col: Int,
    val row: Int
)

sealed class PlacementValidation {
    data object Valid : PlacementValidation()
    data class Invalid(
        val reason: String,
        val suggestion: GridCellRect? = null
    ) : PlacementValidation()
}

object WidgetGridLayoutEngine {

    fun rectsOverlap(
        x1: Int,
        y1: Int,
        w1: Int,
        h1: Int,
        x2: Int,
        y2: Int,
        w2: Int,
        h2: Int
    ): Boolean {
        return x1 < x2 + w2 && x1 + w1 > x2 && y1 < y2 + h2 && y1 + h1 > y2
    }

    fun isWithinBounds(
        col: Int,
        row: Int,
        colSpan: Int,
        rowSpan: Int,
        cols: Int,
        rows: Int
    ): Boolean {
        return col >= 0 &&
            row >= 0 &&
            colSpan >= 1 &&
            rowSpan >= 1 &&
            col + colSpan <= cols &&
            row + rowSpan <= rows
    }

    fun canPlaceWidget(
        widgets: List<PlacedWidget>,
        pageIndex: Int,
        col: Int,
        row: Int,
        colSpan: Int,
        rowSpan: Int,
        cols: Int,
        rows: Int,
        excludeWidgetId: String? = null,
        occupiedCells: List<OccupiedCell> = emptyList()
    ): Boolean {
        if (!isWithinBounds(col, row, colSpan, rowSpan, cols, rows)) return false
        val collidesWidget = widgets.any { other ->
            other.id != excludeWidgetId &&
                other.pageIndex == pageIndex &&
                rectsOverlap(col, row, colSpan, rowSpan, other.gridCol, other.gridRow, other.colSpan, other.rowSpan)
        }
        if (collidesWidget) return false
        val collidesOccupied = occupiedCells.any { cell ->
            cell.pageIndex == pageIndex &&
                rectsOverlap(col, row, colSpan, rowSpan, cell.col, cell.row, 1, 1)
        }
        return !collidesOccupied
    }

    fun findFirstFreeSlot(
        widgets: List<PlacedWidget>,
        preferredPage: Int,
        cols: Int,
        rows: Int,
        colSpan: Int,
        rowSpan: Int,
        pageCount: Int,
        excludeWidgetId: String? = null,
        occupiedCells: List<OccupiedCell> = emptyList()
    ): GridCellRect? {
        val safeCols = cols.coerceAtLeast(1)
        val safeRows = rows.coerceAtLeast(1)
        val safePages = pageCount.coerceAtLeast(1)
        val wSpan = colSpan.coerceIn(1, safeCols)
        val hSpan = rowSpan.coerceIn(1, safeRows)
        val startPage = preferredPage.coerceIn(0, safePages - 1)

        val orderedPages = buildList {
            add(startPage)
            for (offset in 1 until safePages) {
                add((startPage + offset) % safePages)
            }
        }

        for (page in orderedPages) {
            for (r in 0..(safeRows - hSpan)) {
                for (c in 0..(safeCols - wSpan)) {
                    if (canPlaceWidget(widgets, page, c, r, wSpan, hSpan, safeCols, safeRows, excludeWidgetId, occupiedCells)) {
                        return GridCellRect(page, c, r, wSpan, hSpan)
                    }
                }
            }
        }
        return null
    }

    fun findNearestFreeSlot(
        widgets: List<PlacedWidget>,
        preferredPage: Int,
        targetCol: Int,
        targetRow: Int,
        cols: Int,
        rows: Int,
        colSpan: Int,
        rowSpan: Int,
        pageCount: Int,
        excludeWidgetId: String? = null,
        occupiedCells: List<OccupiedCell> = emptyList()
    ): GridCellRect? {
        val safeCols = cols.coerceAtLeast(1)
        val safeRows = rows.coerceAtLeast(1)
        val safePages = pageCount.coerceAtLeast(1)
        val wSpan = colSpan.coerceIn(1, safeCols)
        val hSpan = rowSpan.coerceIn(1, safeRows)
        val startPage = preferredPage.coerceIn(0, safePages - 1)
        val clampedTargetCol = targetCol.coerceIn(0, (safeCols - wSpan).coerceAtLeast(0))
        val clampedTargetRow = targetRow.coerceIn(0, (safeRows - hSpan).coerceAtLeast(0))

        if (canPlaceWidget(widgets, startPage, clampedTargetCol, clampedTargetRow, wSpan, hSpan, safeCols, safeRows, excludeWidgetId, occupiedCells)) {
            return GridCellRect(startPage, clampedTargetCol, clampedTargetRow, wSpan, hSpan)
        }

        val candidatesOnPreferred = mutableListOf<Pair<Int, GridCellRect>>()
        for (r in 0..(safeRows - hSpan)) {
            for (c in 0..(safeCols - wSpan)) {
                if (canPlaceWidget(widgets, startPage, c, r, wSpan, hSpan, safeCols, safeRows, excludeWidgetId, occupiedCells)) {
                    val dist = abs(c - clampedTargetCol) + abs(r - clampedTargetRow)
                    candidatesOnPreferred.add(dist to GridCellRect(startPage, c, r, wSpan, hSpan))
                }
            }
        }
        if (candidatesOnPreferred.isNotEmpty()) {
            return candidatesOnPreferred.minWith(compareBy<Pair<Int, GridCellRect>> { it.first }
                .thenBy { it.second.row }
                .thenBy { it.second.col }).second
        }

        // Fallback to other pages in order
        for (offset in 1 until safePages) {
            val page = (startPage + offset) % safePages
            for (r in 0..(safeRows - hSpan)) {
                for (c in 0..(safeCols - wSpan)) {
                    if (canPlaceWidget(widgets, page, c, r, wSpan, hSpan, safeCols, safeRows, excludeWidgetId, occupiedCells)) {
                        return GridCellRect(page, c, r, wSpan, hSpan)
                    }
                }
            }
        }
        return null
    }

    fun findAvailableSlots(
        widgets: List<PlacedWidget>,
        cols: Int,
        rows: Int,
        pageCount: Int,
        colSpan: Int,
        rowSpan: Int,
        excludeWidgetId: String? = null,
        occupiedCells: List<OccupiedCell> = emptyList()
    ): List<GridCellRect> {
        val safeCols = cols.coerceAtLeast(1)
        val safeRows = rows.coerceAtLeast(1)
        val safePages = pageCount.coerceAtLeast(1)
        val wSpan = colSpan.coerceIn(1, safeCols)
        val hSpan = rowSpan.coerceIn(1, safeRows)
        val result = mutableListOf<GridCellRect>()
        for (page in 0 until safePages) {
            for (r in 0..(safeRows - hSpan)) {
                for (c in 0..(safeCols - wSpan)) {
                    if (canPlaceWidget(widgets, page, c, r, wSpan, hSpan, safeCols, safeRows, excludeWidgetId, occupiedCells)) {
                        result.add(GridCellRect(page, c, r, wSpan, hSpan))
                    }
                }
            }
        }
        return result
    }

    fun validateMove(
        widgets: List<PlacedWidget>,
        widget: PlacedWidget,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        cols: Int,
        rows: Int,
        pageCount: Int,
        occupiedCells: List<OccupiedCell> = emptyList()
    ): PlacementValidation {
        val safeCols = cols.coerceAtLeast(1)
        val safeRows = rows.coerceAtLeast(1)
        val safePages = pageCount.coerceAtLeast(1)
        if (targetPage !in 0 until safePages) {
            val suggestion = findNearestFreeSlot(
                widgets, 0, targetCol, targetRow, safeCols, safeRows,
                widget.colSpan, widget.rowSpan, safePages, widget.id, occupiedCells
            )
            return PlacementValidation.Invalid(
                reason = "Page ${targetPage + 1} is out of range.",
                suggestion = suggestion
            )
        }

        val wSpan = widget.colSpan.coerceIn(1, safeCols)
        val hSpan = widget.rowSpan.coerceIn(1, safeRows)
        if (!isWithinBounds(targetCol, targetRow, wSpan, hSpan, safeCols, safeRows)) {
            val suggestion = findNearestFreeSlot(
                widgets, targetPage, targetCol, targetRow, safeCols, safeRows,
                wSpan, hSpan, safePages, widget.id, occupiedCells
            )
            return PlacementValidation.Invalid(
                reason = "Position exceeds home screen boundaries.",
                suggestion = suggestion
            )
        }

        if (canPlaceWidget(widgets, targetPage, targetCol, targetRow, wSpan, hSpan, safeCols, safeRows, widget.id, occupiedCells)) {
            return PlacementValidation.Valid
        }

        val suggestion = findNearestFreeSlot(
            widgets, targetPage, targetCol, targetRow, safeCols, safeRows,
            wSpan, hSpan, safePages, widget.id, occupiedCells
        )
        val suggestionText = suggestion?.let {
            " Suggested slot: Page ${it.pageIndex + 1} (${it.col + 1},${it.row + 1})."
        } ?: " No free space fits ${wSpan}×${hSpan}."
        return PlacementValidation.Invalid(
            reason = "Space is occupied at Page ${targetPage + 1} (${targetCol + 1},${targetRow + 1}).$suggestionText",
            suggestion = suggestion
        )
    }

    fun validateResize(
        widgets: List<PlacedWidget>,
        widget: PlacedWidget,
        requestedColSpan: Int,
        requestedRowSpan: Int,
        cols: Int,
        rows: Int,
        pageCount: Int,
        occupiedCells: List<OccupiedCell> = emptyList()
    ): Pair<PlacementValidation, GridCellRect?> {
        val safeCols = cols.coerceAtLeast(1)
        val safeRows = rows.coerceAtLeast(1)
        val safePages = pageCount.coerceAtLeast(1)
        if (requestedColSpan !in 1..safeCols || requestedRowSpan !in 1..safeRows) {
            return PlacementValidation.Invalid(
                reason = "Widget size ${requestedColSpan}×${requestedRowSpan} exceeds ${safeCols}×${safeRows} grid.",
                suggestion = null
            ) to null
        }

        // First attempt at exact current origin
        if (canPlaceWidget(
                widgets, widget.pageIndex, widget.gridCol, widget.gridRow,
                requestedColSpan, requestedRowSpan, safeCols, safeRows, widget.id, occupiedCells
            )
        ) {
            val rect = GridCellRect(widget.pageIndex, widget.gridCol, widget.gridRow, requestedColSpan, requestedRowSpan)
            return PlacementValidation.Valid to rect
        }

        // If edge-clipped cleanly inside grid (e.g., resizing wider from rightmost column), try shifting inside bounds without overlapping
        val clampedCol = widget.gridCol.coerceIn(0, (safeCols - requestedColSpan).coerceAtLeast(0))
        val clampedRow = widget.gridRow.coerceIn(0, (safeRows - requestedRowSpan).coerceAtLeast(0))
        if (canPlaceWidget(
                widgets, widget.pageIndex, clampedCol, clampedRow,
                requestedColSpan, requestedRowSpan, safeCols, safeRows, widget.id, occupiedCells
            )
        ) {
            val rect = GridCellRect(widget.pageIndex, clampedCol, clampedRow, requestedColSpan, requestedRowSpan)
            return PlacementValidation.Valid to rect
        }

        val suggestion = findNearestFreeSlot(
            widgets, widget.pageIndex, clampedCol, clampedRow, safeCols, safeRows,
            requestedColSpan, requestedRowSpan, safePages, widget.id, occupiedCells
        )
        val suggestionText = suggestion?.let {
            " Suggested free slot: Page ${it.pageIndex + 1} (${it.col + 1},${it.row + 1})."
        } ?: " Remove or move adjacent widgets first."
        return PlacementValidation.Invalid(
            reason = "Cannot resize to ${requestedColSpan}×${requestedRowSpan} — space occupied.$suggestionText",
            suggestion = suggestion
        ) to null
    }

    fun sanitizeWidgetLayout(
        widgets: List<PlacedWidget>,
        cols: Int,
        rows: Int,
        pageCount: Int,
        occupiedCells: List<OccupiedCell> = emptyList()
    ): List<PlacedWidget> {
        val safeCols = cols.coerceAtLeast(1)
        val safeRows = rows.coerceAtLeast(1)
        val safePages = pageCount.coerceAtLeast(1)
        val seenIds = mutableSetOf<String>()
        val seenAppWidgetIds = mutableSetOf<Int>()
        val accepted = mutableListOf<PlacedWidget>()

        widgets.forEach { raw ->
            if (!seenIds.add(raw.id)) return@forEach
            if (raw.appWidgetId >= 0 && !seenAppWidgetIds.add(raw.appWidgetId)) return@forEach

            val spanC = raw.colSpan.coerceIn(1, safeCols)
            val spanR = raw.rowSpan.coerceIn(1, safeRows)
            val page = raw.pageIndex.coerceIn(0, safePages - 1)
            val col = raw.gridCol.coerceIn(0, (safeCols - spanC).coerceAtLeast(0))
            val row = raw.gridRow.coerceIn(0, (safeRows - spanR).coerceAtLeast(0))

            if (canPlaceWidget(accepted, page, col, row, spanC, spanR, safeCols, safeRows, null, occupiedCells)) {
                accepted.add(raw.copy(pageIndex = page, gridCol = col, gridRow = row, colSpan = spanC, rowSpan = spanR))
            } else {
                val relocated = findNearestFreeSlot(
                    accepted, page, col, row, safeCols, safeRows, spanC, spanR, safePages, null, occupiedCells
                )
                if (relocated != null) {
                    accepted.add(
                        raw.copy(
                            pageIndex = relocated.pageIndex,
                            gridCol = relocated.col,
                            gridRow = relocated.row,
                            colSpan = spanC,
                            rowSpan = spanR
                        )
                    )
                }
            }
        }
        return accepted
    }

    fun hasAnyOverlap(widgets: List<PlacedWidget>): Boolean {
        for (i in widgets.indices) {
            val a = widgets[i]
            for (j in (i + 1) until widgets.size) {
                val b = widgets[j]
                if (a.pageIndex == b.pageIndex &&
                    rectsOverlap(a.gridCol, a.gridRow, a.colSpan, a.rowSpan, b.gridCol, b.gridRow, b.colSpan, b.rowSpan)
                ) {
                    return true
                }
            }
        }
        return false
    }

    fun supportedSizePresetsFor(
        type: WidgetType,
        gridColumns: Int,
        gridRows: Int
    ): List<Pair<Int, Int>> {
        val safeCols = gridColumns.coerceAtLeast(1)
        val safeRows = gridRows.coerceAtLeast(1)
        val defaultPair = type.defaultCols.coerceIn(1, safeCols) to type.defaultRows.coerceIn(1, safeRows)
        val candidates = when (type) {
            WidgetType.CLOCK_MINIMAL,
            WidgetType.CLOCK_MINIMAL_DATE,
            WidgetType.WEATHER_MINIMAL,
            WidgetType.BATT_MINIMAL,
            WidgetType.SYS_BATTERY,
            WidgetType.SYS_STORAGE,
            WidgetType.SYS_NETWORK,
            WidgetType.SYS_WIFI,
            WidgetType.SYS_RAM,
            WidgetType.SYS_UPTIME,
            WidgetType.MUSIC_NOW_PLAYING,
            WidgetType.PROD_COUNTDOWN -> listOf(1 to 1, 2 to 1, 2 to 2, 4 to 1)
            WidgetType.CLOCK_VERTICAL -> listOf(1 to 2, 1 to 3, 2 to 2)
            WidgetType.PROD_MONTHLY_CALENDAR -> listOf(4 to 2, 4 to 3, 4 to 4)
            else -> listOf(2 to 1, 2 to 2, 3 to 2, 4 to 1, 4 to 2, 4 to 3)
        }
        return (listOf(defaultPair) + candidates)
            .distinct()
            .filter { (c, r) -> c in 1..safeCols && r in 1..safeRows }
    }
}
