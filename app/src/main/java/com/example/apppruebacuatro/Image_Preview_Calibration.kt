package com.example.apppruebacuatro

import android.content.Context
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.util.SizeF
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

class Image_Preview_Calibration : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private lateinit var resolutionText: TextView
    private lateinit var instructionsText: TextView
    private lateinit var distanceNoteText: TextView
    private lateinit var resultText: TextView
    private lateinit var squareBitmap: Bitmap
    private lateinit var croppedBitmap: Bitmap
    private lateinit var squareImageFile: File
    private lateinit var croppedImageFile: File
    private lateinit var cameraManager: CameraManager
    private lateinit var sharedPreferences: SharedPreferences

    private lateinit var sizeContainer: LinearLayout
    private lateinit var widthInputLayout: TextInputLayout
    private lateinit var heightInputLayout: TextInputLayout
    private lateinit var widthInput: TextInputEditText
    private lateinit var heightInput: TextInputEditText
    private lateinit var distanceInput: TextInputEditText
    private lateinit var distanceInputLayout: TextInputLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.TRANSPARENT
        setContentView(R.layout.activity_image_preview_calibration)

        sharedPreferences = getSharedPreferences("CalibrationPrefs", Context.MODE_PRIVATE)
        cameraManager = getSystemService(CAMERA_SERVICE) as CameraManager
        initViews()
        setupResultTextView()
        setupButtons()
        loadImages()
        checkExistingCalibration()
    }

    private fun checkExistingCalibration() {
        if (CalibrationManager.hasCalibration(this)) {
            showCustomToast("La Calibración ya existe", R.drawable.ic_custom_icon)
        }
    }

    private fun showCustomToast(message: String, iconResId: Int) {
        val inflater = LayoutInflater.from(this)
        val layout = inflater.inflate(R.layout.custom_toast, findViewById(R.id.custom_toast_container))

        layout.findViewById<TextView>(R.id.text).text = message
        layout.findViewById<ImageView>(R.id.icon).setImageResource(iconResId)

        val toast = Toast(this)
        toast.duration = Toast.LENGTH_LONG
        toast.setGravity(Gravity.CENTER, 0, 0)
        toast.view = layout
        toast.show()
    }

    private fun initViews() {
        resolutionText = findViewById(R.id.resolutionText)
        imageView = findViewById(R.id.imageView)
        instructionsText = findViewById(R.id.instructionsText)
        distanceNoteText = findViewById(R.id.distanceNoteText)
        distanceInput = findViewById(R.id.distanceInput)
        distanceInputLayout = findViewById(R.id.distanceInputLayout)
        sizeContainer = findViewById(R.id.sizeContainer)
        widthInputLayout = findViewById(R.id.widthInputLayout)
        heightInputLayout = findViewById(R.id.heightInputLayout)
        widthInput = findViewById(R.id.widthInput)
        heightInput = findViewById(R.id.heightInput)
    }

    private fun setupResultTextView() {
        resultText = TextView(this).apply {
            id = View.generateViewId()
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black))
            layoutParams = ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.WRAP_CONTENT,
                ConstraintLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topToBottom = R.id.sizeContainer
                startToStart = ConstraintLayout.LayoutParams.PARENT_ID
                endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                topMargin = 16
            }
        }
        (findViewById<ConstraintLayout>(R.id.container)).addView(resultText)
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnNext).setOnClickListener {
            calculateAndShowCalibration()
        }
    }

    private fun loadImages() {
        try {
            val squareUriString = intent.getStringExtra("SQUARE_IMAGE_URI") ?: run {
                showToast("No se proporcionó imagen cuadrada")
                finish()
                return
            }
            loadImage(squareUriString, true)

            val croppedUriString = intent.getStringExtra("CROPPED_IMAGE_URI") ?: run {
                showToast("No se proporcionó imagen recortada")
                finish()
                return
            }
            loadImage(croppedUriString, false)

            resolutionText.text = "Resolución cuadrada: ${squareBitmap.width}×${squareBitmap.height} px\n" +
                    "Resolución recorte: ${croppedBitmap.width}×${croppedBitmap.height} px"

        } catch (e: Exception) {
            Log.e("ImagePreviewCalib", "Error loading images", e)
            showToast("Error al cargar imágenes: ${e.message}")
            finish()
        }
    }

    private fun loadImage(uriString: String, isSquare: Boolean) {
        val uri = Uri.parse(uriString)
        contentResolver.openInputStream(uri)?.use { inputStream ->
            val tempFile = File.createTempFile(
                if (isSquare) "temp_square_" else "temp_cropped_",
                ".png",
                cacheDir
            ).apply {
                FileOutputStream(this).use { output ->
                    inputStream.copyTo(output)
                }
            }

            val bitmap = BitmapFactory.decodeFile(tempFile.absolutePath)

            if (isSquare) {
                squareImageFile = tempFile
                squareBitmap = bitmap
            } else {
                croppedImageFile = tempFile
                croppedBitmap = bitmap
                imageView.setImageBitmap(bitmap)
                setupDimensionInputs(bitmap.width, bitmap.height)
            }
        } ?: throw IOException("No se pudo abrir la imagen")
    }

    private fun setupDimensionInputs(width: Int, height: Int) {
        sizeContainer.visibility = View.VISIBLE
        widthInputLayout.visibility = View.VISIBLE
        instructionsText.visibility = View.VISIBLE

        if (width == height) {
            heightInputLayout.visibility = View.GONE
            instructionsText.text = "Ingrese el tamaño real del objeto (ej. 10 cm)"
        } else {
            heightInputLayout.visibility = View.VISIBLE
            instructionsText.text = "Ingrese las dimensiones reales del objeto (ej. 21×29.7 cm)"
        }
    }

    private fun calculateAndShowCalibration() {
        if (!::croppedBitmap.isInitialized || !::squareBitmap.isInitialized) {
            showToast("Imágenes no cargadas correctamente")
            return
        }

        val distance = distanceInput.text.toString().toFloatOrNull() ?: run {
            distanceInputLayout.error = "Ingrese una distancia válida (cm)"
            distanceInputLayout.boxStrokeColor = Color.BLACK
            distanceInputLayout.setHintTextColor(ColorStateList.valueOf(Color.BLACK))
            distanceInput.setTextColor(Color.BLACK)
            return
        }
        distanceInputLayout.error = null

        val realWidth = widthInput.text.toString().toFloatOrNull() ?: run {
            widthInputLayout.error = "Ingrese un ancho válido (cm)"
            widthInputLayout.boxStrokeColor = Color.BLACK
            widthInputLayout.setHintTextColor(ColorStateList.valueOf(Color.BLACK))
            widthInput.setTextColor(Color.BLACK)
            return
        }
        widthInputLayout.error = null

        val realHeight = if (croppedBitmap.width != croppedBitmap.height) {
            heightInput.text.toString().toFloatOrNull() ?: run {
                heightInputLayout.error = "Ingrese un alto válido (cm)"
                heightInputLayout.boxStrokeColor = Color.BLACK
                heightInputLayout.setHintTextColor(ColorStateList.valueOf(Color.BLACK))
                heightInput.setTextColor(Color.BLACK)
                return
            }
        } else {
            realWidth
        }
        heightInputLayout.error = null
        heightInputLayout.error = null

        try {
            val cameraId = cameraManager.cameraIdList[0]
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)

            val focalLength = characteristics.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)!![0]
            val sensorSize = characteristics.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)!!
            val sensorResolution = characteristics.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)!!

            val projectedWidthMm = (realWidth * focalLength) / distance
            val projectedHeightMm = (realHeight * focalLength) / distance

            val mmToPxWidth = sensorResolution.width / sensorSize.width
            val mmToPxHeight = sensorResolution.height / sensorSize.height

            val projectedWidthPx = projectedWidthMm * mmToPxWidth
            val projectedHeightPx = projectedHeightMm * mmToPxHeight

            val widthFactor = croppedBitmap.width / realWidth
            val heightFactor = croppedBitmap.height / realHeight

            val currentDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())

            val calibrationData = CalibrationData(
                widthFactor = widthFactor,
                heightFactor = heightFactor,
                calibrationDate = currentDate,
                calibrationDistance = distance,
                focalLength = focalLength,
                sensorWidth = sensorSize.width,
                sensorHeight = sensorSize.height
            )

            CalibrationManager.saveCalibration(this, calibrationData)

            showCustomToast("Calibrado", R.drawable.ic_custom_icon)

            showCalibrationResults(
                distance = distance,
                realWidth = realWidth,
                realHeight = realHeight,
                focalLength = focalLength,
                sensorSize = sensorSize,
                sensorResolution = sensorResolution,
                projectedWidthPx = projectedWidthPx,
                projectedHeightPx = projectedHeightPx,
                widthFactor = widthFactor,
                heightFactor = heightFactor
            )

        } catch (e: Exception) {
            Log.e("Calibration", "Error en cálculo", e)
            showToast("Error al calcular: ${e.localizedMessage}\n¿Tienes permisos de cámara?")
        }
    }

    private fun showCalibrationResults(
        distance: Float,
        realWidth: Float,
        realHeight: Float,
        focalLength: Float,
        sensorSize: SizeF,
        sensorResolution: android.util.Size,
        projectedWidthPx: Float,
        projectedHeightPx: Float,
        widthFactor: Float,
        heightFactor: Float
    ) {
        val resultMessage = """
        ====== CALIBRACIÓN PRECISA ======
        
        Factores calculados:
        • Horizontal: ${"%.4f".format(widthFactor)} px/cm
        • Vertical:   ${"%.4f".format(heightFactor)} px/cm
        • Diferencia: ${"%.2f%%".format(abs(widthFactor - heightFactor) / ((widthFactor + heightFactor)/2) * 100)}
        
        Parámetros físicos:
        • Distancia focal: ${"%.2f".format(focalLength)} mm
        • Tamaño sensor: ${"%.2f".format(sensorSize.width)} × ${"%.2f".format(sensorSize.height)} mm
        • Resolución sensor: ${sensorResolution.width} × ${sensorResolution.height} px
        • Distancia de calibración: ${"%.1f".format(distance)} cm
        
        Proyección en sensor:
        • Ancho: ${"%.2f".format(projectedWidthPx)} px (${"%.2f".format(projectedWidthPx/sensorResolution.width*100)}% del sensor)
        • Alto:  ${"%.2f".format(projectedHeightPx)} px (${"%.2f".format(projectedHeightPx/sensorResolution.height*100)}% del sensor)
        
        Fórmulas aplicadas:
        1. Tamaño proyectado (mm) = (Tamaño real × Distancia focal) / Distancia
        2. Conversión a píxeles = Tamaño proyectado × (Resolución sensor / Tamaño sensor)
        3. Factor = Píxeles imagen / Tamaño real
        
        =================================
    """.trimIndent()

        //resultText.text = resultMessage
        Log.d("Calibration", resultMessage)
        resultText.visibility = View.VISIBLE
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        if (::squareImageFile.isInitialized) squareImageFile.delete()
        if (::croppedImageFile.isInitialized) croppedImageFile.delete()
        super.onDestroy()
    }
}