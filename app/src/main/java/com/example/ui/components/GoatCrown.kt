package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** The little crown that marks premium themes. */
val GoatCrown: ImageVector by lazy {
  ImageVector.Builder("GoatCrown", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black)) {
      moveTo(3f, 7.5f)
      lineTo(8f, 11f)
      lineTo(12f, 4f)
      lineTo(16f, 11f)
      lineTo(21f, 7.5f)
      lineTo(19.2f, 17f)
      lineTo(4.8f, 17f)
      close()
      moveTo(4.8f, 18.5f)
      lineTo(19.2f, 18.5f)
      lineTo(19.2f, 20.5f)
      lineTo(4.8f, 20.5f)
      close()
    }
  }.build()
}
