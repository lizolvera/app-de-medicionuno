package com.example.apppruebacuatro

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.textfield.TextInputEditText
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.PI

class SecondStep : AppCompatActivity() {

    private lateinit var btnResultado: Button
    private lateinit var distanceInput: TextInputEditText
    private lateinit var calibrationInfoLabel: TextView
    private lateinit var warningText: TextView

    private var croppedImageUri: Uri? = null
    private var resolutionText: String = "Desconocida"
    private var originalResolutionText: String = "Desconocida"
    private var isCircle: Boolean = false

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.TRANSPARENT
        setContentView(R.layout.activity_second_step)

        btnResultado = findViewById(R.id.btnResult)
        distanceInput = findViewById(R.id.tvDistancePlaceholderPhoto)
        calibrationInfoLabel = findViewById(R.id.tvCalibrationInfo)
        warningText = findViewById(R.id.tvWarning)

        croppedImageUri = intent.getStringExtra("IMAGE_URI")?.let { Uri.parse(it) }
        resolutionText = intent.getStringExtra("RESOLUTION_TEXT") ?: "Desconocida"
        originalResolutionText = intent.getStringExtra("ORIGINAL_RESOLUTION") ?: "Desconocida"
        isCircle = intent.getBooleanExtra("IS_CIRCLE", false)

        btnResultado.setOnClickListener(this::eventollamarresultado)

        updateCalibrationInfo()
    }

    private fun updateCalibrationInfo() {
        val calibrationData = CalibrationManager.getCalibration(this)
        calibrationInfoLabel.text = if (calibrationData != null) {
            "Calibrado el ${calibrationData.calibrationDate} a ${calibrationData.calibrationDistance} cm"
        } else {
            "No hay datos de calibración"
        }
    }

    fun eventollamarresultado(v: View) {
        val distanceText = distanceInput.text?.toString()?.trim()
        if (distanceText.isNullOrEmpty()) {
            Toast.makeText(this, "Por favor ingresa la distancia", Toast.LENGTH_SHORT).show()
            distanceInput.requestFocus()
            return
        }

        val currentDistance = distanceText.toFloatOrNull()
        if (currentDistance == null || currentDistance <= 0) {
            Toast.makeText(this, "Distancia inválida", Toast.LENGTH_SHORT).show()
            return
        }

        val calibrationData = CalibrationManager.getCalibration(this)
        if (calibrationData == null) {
            Toast.makeText(this, "No hay datos de calibración", Toast.LENGTH_SHORT).show()
            return
        }

        val croppedDimensions = resolutionText.lowercase().replace("×", "x").split("x")
        if (croppedDimensions.size != 2) {
            Toast.makeText(this, "Error en las resoluciones", Toast.LENGTH_SHORT).show()
            return
        }

        val pixelWidth = croppedDimensions[0].trim().toFloatOrNull()
        val pixelHeight = croppedDimensions[1].trim().toFloatOrNull()
        if (pixelWidth == null || pixelHeight == null) {
            Toast.makeText(this, "Datos inválidos de resolución", Toast.LENGTH_SHORT).show()
            return
        }

        // Variables para los resultados
        val realWidth: Float
        val realHeight: Float
        val area: Float
        val diameter: Float?
        val radius: Float?
        val isPerfectCircle: Boolean

        if (isCircle) {
            // Cálculos para círculo/óvalo
            isPerfectCircle = pixelWidth == pixelHeight

            if (isPerfectCircle) {
                // Círculo perfecto
                diameter = (pixelWidth * currentDistance) / (calibrationData.widthFactor * calibrationData.calibrationDistance)
                radius = diameter / 2
                area = PI.toFloat() * radius * radius
                realWidth = diameter
                realHeight = diameter
            } else {
                // Óvalo
                realWidth = (pixelWidth * currentDistance) / (calibrationData.widthFactor * calibrationData.calibrationDistance)
                realHeight = (pixelHeight * currentDistance) / (calibrationData.heightFactor * calibrationData.calibrationDistance)
                area = PI.toFloat() * (realWidth / 2) * (realHeight / 2)
                diameter = null
                radius = null
            }
        } else {
            // Cálculos para rectángulo/cuadrado
            realWidth = (pixelWidth * currentDistance) / (calibrationData.widthFactor * calibrationData.calibrationDistance)
            realHeight = (pixelHeight * currentDistance) / (calibrationData.heightFactor * calibrationData.calibrationDistance)
            area = realWidth * realHeight
            diameter = null
            radius = null
            isPerfectCircle = false
        }

        // Guardar en historial
        val historyItem = HistoryItem(
            imagePath = croppedImageUri?.toString() ?: "",
            distance = distanceText,
            resolution = resolutionText,
            originalResolution = originalResolutionText,
            realWidth = realWidth,
            realHeight = realHeight,
            area = area,
            diameter = diameter,
            radius = radius,
            isCircle = isCircle,
            isPerfectCircle = isPerfectCircle,
            isCalibrated = true,
            calibrationDate = calibrationData.calibrationDate,
            widthFactor = calibrationData.widthFactor,
            heightFactor = calibrationData.heightFactor,
            timestamp = System.currentTimeMillis()
        )

        val dbHelper = HistoryDbHelper(this)
        val saved = dbHelper.addHistoryItem(historyItem) != -1L
        dbHelper.close()

        if (saved) {
            Toast.makeText(this, "Medición guardada en historial", Toast.LENGTH_SHORT).show()
        }

        // Enviar datos a Results
        Intent(this, Results::class.java).apply {
            putExtra("DISTANCE", distanceText)
            croppedImageUri?.let { putExtra("IMAGE_URI", it.toString()) }
            putExtra("RESOLUTION_TEXT", resolutionText)
            putExtra("ORIGINAL_RESOLUTION", originalResolutionText)
            putExtra("REAL_WIDTH", realWidth)
            putExtra("REAL_HEIGHT", realHeight)
            putExtra("AREA", area)
            putExtra("DIAMETER", diameter)
            putExtra("RADIUS", radius)
            putExtra("IS_CIRCLE", isCircle)
            putExtra("IS_PERFECT_CIRCLE", isPerfectCircle)
            putExtra("CALIBRATION_DATE", calibrationData.calibrationDate)
            putExtra("WIDTH_FACTOR", calibrationData.widthFactor)
            putExtra("HEIGHT_FACTOR", calibrationData.heightFactor)
            putExtra("CALIBRATION_DISTANCE", calibrationData.calibrationDistance)
            putExtra("IS_CALIBRATED", true)
            putExtra("FROM_HISTORY", true)
        }.also { startActivity(it) }
    }
}