package com.example.apppruebacuatro

import android.content.Context

object CalibrationManager {
    private const val PREFS_NAME = "CalibrationPrefs"
    private const val KEY_WIDTH_FACTOR = "width_factor"
    private const val KEY_HEIGHT_FACTOR = "height_factor"
    private const val KEY_CALIBRATION_DATE = "calibration_date"
    private const val KEY_CALIBRATION_DISTANCE = "calibration_distance"
    private const val KEY_FOCAL_LENGTH = "focal_length"
    private const val KEY_SENSOR_WIDTH = "sensor_width"
    private const val KEY_SENSOR_HEIGHT = "sensor_height"

    fun saveCalibration(context: Context, data: CalibrationData) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
            putFloat(KEY_WIDTH_FACTOR, data.widthFactor)
            putFloat(KEY_HEIGHT_FACTOR, data.heightFactor)
            putString(KEY_CALIBRATION_DATE, data.calibrationDate)
            putFloat(KEY_CALIBRATION_DISTANCE, data.calibrationDistance)
            data.focalLength?.let { putFloat(KEY_FOCAL_LENGTH, it) }
            data.sensorWidth?.let { putFloat(KEY_SENSOR_WIDTH, it) }
            data.sensorHeight?.let { putFloat(KEY_SENSOR_HEIGHT, it) }
            apply()
        }
    }

    fun getCalibration(context: Context): CalibrationData? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return if (prefs.contains(KEY_WIDTH_FACTOR)) {
            CalibrationData(
                widthFactor = prefs.getFloat(KEY_WIDTH_FACTOR, 0f),
                heightFactor = prefs.getFloat(KEY_HEIGHT_FACTOR, 0f),
                calibrationDate = prefs.getString(KEY_CALIBRATION_DATE, "") ?: "",
                calibrationDistance = prefs.getFloat(KEY_CALIBRATION_DISTANCE, 0f),
                focalLength = if (prefs.contains(KEY_FOCAL_LENGTH)) prefs.getFloat(KEY_FOCAL_LENGTH, 0f) else null,
                sensorWidth = if (prefs.contains(KEY_SENSOR_WIDTH)) prefs.getFloat(KEY_SENSOR_WIDTH, 0f) else null,
                sensorHeight = if (prefs.contains(KEY_SENSOR_HEIGHT)) prefs.getFloat(KEY_SENSOR_HEIGHT, 0f) else null
            )
        } else {
            null
        }
    }

    fun hasCalibration(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .contains(KEY_WIDTH_FACTOR)
    }
}