
package com.kindmops.chesshelper

import android.graphics.Bitmap
import android.graphics.Color

data class BoardCell(
    val row: Int,
    val column: Int,
    val averageColor: Int
)

class BoardRecognizer {

    fun analyze(bitmap: Bitmap): List<BoardCell> {
        val cells = mutableListOf<BoardCell>()

        val cellWidth = bitmap.width / 8
        val cellHeight = bitmap.height / 8

        if (cellWidth <= 0 || cellHeight <= 0) {
            return emptyList()
        }

        for (row in 0 until 8) {
            for (column in 0 until 8) {

                val x = column * cellWidth
                val y = row * cellHeight

                var red = 0L
                var green = 0L
                var blue = 0L
                var count = 0L

                for (dy in cellHeight / 4 until cellHeight * 3 / 4) {
                    for (dx in cellWidth / 4 until cellWidth * 3 / 4) {
                        val color = bitmap.getPixel(x + dx, y + dy)

                        red += Color.red(color)
                        green += Color.green(color)
                        blue += Color.blue(color)
                        count++
                    }
                }

                if (count > 0) {
                    val averageColor = Color.rgb(
                        (red / count).toInt(),
                        (green / count).toInt(),
                        (blue / count).toInt()
                    )

                    cells.add(
                        BoardCell(
                            row = row,
                            column = column,
                            averageColor = averageColor
                        )
                    )
                }
            }
        }

        return cells
    }
}
