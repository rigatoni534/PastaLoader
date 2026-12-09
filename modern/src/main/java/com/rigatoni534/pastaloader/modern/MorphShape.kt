package com.rigatoni534.pastaloader.modern

import android.graphics.Matrix
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.toPath

/** A shape partway through morphing between two Material shapes, optionally turned by [rotation] degrees. */
class MorphShape(
    private val morph: Morph,
    private val progress: Float,
    private val rotation: Float = 0f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = morph.toPath(progress)
        // A turning shape's bumps can reach past its box: shrink it a little so nothing is cut off.
        val fit = if (rotation != 0f) 0.9f else 1f
        val matrix = Matrix().apply {
            setScale(size.width * fit, size.height * fit)
            postTranslate(size.width * (1f - fit) / 2f, size.height * (1f - fit) / 2f)
            if (rotation != 0f) postRotate(rotation, size.width / 2f, size.height / 2f)
        }
        path.transform(matrix)
        return Outline.Generic(path.asComposePath())
    }
}
