package com.aprifinance.app.feature.scanner

import com.google.mlkit.vision.text.Text
import kotlin.math.abs

object OcrLayoutReconstructor {
  /**
   * Reconstructs horizontal receipt rows from ML Kit bounding boxes so left-column
   * item names and right-column prices on thermal receipts are paired on the same line.
   */
  fun reconstructLines(visionText: Text): String {
    val lines = visionText.textBlocks
      .flatMap { it.lines }
      .mapNotNull { line ->
        val box = line.boundingBox ?: return@mapNotNull null
        if (line.text.isBlank()) return@mapNotNull null
        PositionedLine(
          text = line.text.trim(),
          centerY = box.exactCenterY(),
          left = box.left,
          height = box.height().coerceAtLeast(10),
        )
      }

    if (lines.isEmpty()) return visionText.text

    val avgHeight = lines.map { it.height }.average().toFloat().coerceAtLeast(12f)
    val rowTolerance = avgHeight * 0.65f
    val sortedByY = lines.sortedBy { it.centerY }

    val rows = mutableListOf<MutableList<PositionedLine>>()
    for (line in sortedByY) {
      val targetRow = rows.lastOrNull()?.let { currentRow ->
        val anchorY = currentRow.map { it.centerY }.average().toFloat()
        if (abs(line.centerY - anchorY) <= rowTolerance) currentRow else null
      }
      if (targetRow != null) {
        targetRow.add(line)
      } else {
        rows.add(mutableListOf(line))
      }
    }

    return rows.joinToString("\n") { row ->
      row.sortedBy { it.left }.joinToString(" ") { it.text }
    }
  }

  private data class PositionedLine(
    val text: String,
    val centerY: Float,
    val left: Int,
    val height: Int,
  )
}
