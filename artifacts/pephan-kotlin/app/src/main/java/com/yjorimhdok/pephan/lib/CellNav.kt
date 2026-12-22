package com.yjorimhdok.pephan.lib

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/cell-nav.ts
 *
 * Numeric cell navigation helpers (pure Kotlin index logic cho LazyColumn/Grid FocusRequester).
 */
private val ADVANCE_KEYS = setOf(
    "Enter",
    "NumpadEnter",
    ".",
    ",",
    ";",
    "NumpadDecimal",
    "ArrowDown",
)

private val SEPARATOR_RE = Regex("[.,;\\n\\r]")
private val NON_DIGIT_RE = Regex("\\D")

data class CellCoord(
    val col: Int,
    val row: Int,
)

fun isCellAdvanceKey(key: String): Boolean = key in ADVANCE_KEYS

fun isCellPrevKey(key: String): Boolean = key == "ArrowUp"

fun hasCellSeparator(rawValue: String): Boolean = SEPARATOR_RE.containsMatchIn(rawValue)

fun stripNonDigits(rawValue: String): String = rawValue.replace(NON_DIGIT_RE, "")

fun nextCellCoord(
    col: Int,
    row: Int,
    rowCount: Int,
    colCount: Int,
    onAddColumn: (() -> Unit)? = null,
): CellCoord? {
    val nextRow = row + 1
    if (nextRow < rowCount) return CellCoord(col = col, row = nextRow)
    val nextCol = col + 1
    if (nextCol < colCount) return CellCoord(col = nextCol, row = 0)
    if (onAddColumn != null) {
        onAddColumn()
        return CellCoord(col = nextCol, row = 0)
    }
    return null
}

fun prevCellCoord(
    col: Int,
    row: Int,
    getRowCount: (colIdx: Int) -> Int,
): CellCoord? {
    if (row > 0) return CellCoord(col = col, row = row - 1)
    if (col > 0) {
        val prevCol = col - 1
        val prevLastRow = (getRowCount(prevCol) - 1).coerceAtLeast(0)
        return CellCoord(col = prevCol, row = prevLastRow)
    }
    return null
}
