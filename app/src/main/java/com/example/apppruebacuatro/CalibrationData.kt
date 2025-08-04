package com.example.apppruebacuatro

data class CalibrationData(
    val widthFactor: Float,
    val heightFactor: Float,
    val calibrationDate: String,
    val calibrationDistance: Float,
    val focalLength: Float? = null,
    val sensorWidth: Float? = null,
    val sensorHeight: Float? = null
)