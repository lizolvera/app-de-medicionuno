package com.example.apppruebacuatro

import java.util.*

data class HistoryItem(
    val id: Long = 0,
    val imagePath: String,
    val distance: String,
    val resolution: String? = null,
    val originalResolution: String? = null,
    val realWidth: Float? = null,
    val realHeight: Float? = null,
    val area: Float? = null,
    val diameter: Float? = null,
    val radius: Float? = null,
    val isCircle: Boolean = false,
    val isPerfectCircle: Boolean = false,
    val isCalibrated: Boolean = false,
    val calibrationDate: String? = null,
    val widthFactor: Float? = null,
    val heightFactor: Float? = null,
    val timestamp: Long = System.currentTimeMillis()
)