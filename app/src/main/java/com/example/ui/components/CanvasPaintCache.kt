package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface

/**
 * Reusable native Paint and Typeface cache shared across Canvas drawing routines.
 * Eliminates per-frame object allocations and GC stutter on Android devices.
 */
object CanvasPaintCache {
    val boldTypeface: Typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    val monoBoldTypeface: Typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)

    val signTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = boldTypeface
    }

    val signSubTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    val monoBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = monoBoldTypeface
    }
}
