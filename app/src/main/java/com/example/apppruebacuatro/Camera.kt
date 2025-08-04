package com.example.apppruebacuatro

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.widget.SeekBar
import android.os.Bundle
import android.util.Log
import android.util.Size
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.example.apppruebacuatro.databinding.ActivityCameraBinding
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.widget.ImageView
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner


class Camera : AppCompatActivity() {

    private sealed class FlashState {
        object Off : FlashState()
        object Auto : FlashState()
        object On : FlashState()
        object Torch : FlashState()
    }
    private var flashState: FlashState = FlashState.Off

    private lateinit var binding: ActivityCameraBinding
    private lateinit var cameraExecutor: ExecutorService

    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var isRecording = false
    private var flashMode = ImageCapture.FLASH_MODE_OFF
    private var latestCapturedImage: Bitmap? = null
    private lateinit var previewDialog: Dialog
    private lateinit var dialogImageView: ImageView
    private lateinit var btnSave: Button
    private lateinit var btnDelete: Button
    private var isMeasuring = false
    private var isGridEnabled = true
    private var widthRatio = 0.7f
    private var heightRatio = 0.9f
    private var isInVideoMode = false
    private var isCircle = false


    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.all { it.value }
        if (allGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "Permisos no concedidos", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraBinding.inflate(layoutInflater)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.TRANSPARENT
        setContentView(binding.root)

        val sharedPreferences = getSharedPreferences("AppPrefs", MODE_PRIVATE)
        isGridEnabled = sharedPreferences.getBoolean("grid_enabled", true)

        registerReceiver(gridStateReceiver, IntentFilter("GRID_STATE_CHANGED"))

        cameraExecutor = Executors.newSingleThreadExecutor()

        val startInVideoMode = intent.getStringExtra("MODE") == "VIDEO"
        if (startInVideoMode) {
            isRecording = true
            updateButtonAppearance()
        }

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(REQUIRED_PERMISSIONS)
        }

        setupControls()

    }

    private val gridStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "GRID_STATE_CHANGED") {
                isGridEnabled = intent.getBooleanExtra("grid_enabled", true)
                updateGridVisibility()
            }
        }
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val previewResolution = Size(1080, 1080)

            val imageAnalysis = ImageAnalysis.Builder()
                .setTargetResolution(Size(1080, 1080))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy ->
                        if (isMeasuring) analyzeFrame(imageProxy)
                        else imageProxy.close()
                    }
                }

            val preview = Preview.Builder()
                .setTargetResolution(previewResolution)
                .build()
                .also {
                    it.setSurfaceProvider(binding.cameraPreview.surfaceProvider)
                }

            imageCapture = ImageCapture.Builder()
                .setTargetResolution(previewResolution)
                .setFlashMode(flashMode)
                .build()

            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture,
                    imageAnalysis
                )

                applyFlashState()

                updateGridVisibility()
            } catch(exc: Exception) {
                Log.e(TAG, "Use case binding failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun updateGridVisibility() {
        runOnUiThread {
            binding.cameraPreview.overlay.clear()

            if (isGridEnabled) {
                // Crear y configurar la vista de cuadrícula
                val gridView = GridView(this).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    setWillNotDraw(false)
                }


                binding.cameraPreview.post {
                    gridView.layout(0, 0, binding.cameraPreview.width, binding.cameraPreview.height)
                    gridView.invalidate()
                }

                binding.cameraPreview.overlay.add(gridView)
            }
        }
    }

    private inner class GridView(context: Context) : View(context) {
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val paint = Paint().apply {
                color = Color.WHITE
                strokeWidth = 5f
                style = Paint.Style.STROKE
                alpha = 150
            }

            val width = width.toFloat()
            val height = height.toFloat()

            // Dibujar líneas verticales
            for (i in 1..2) {
                val x = width * i / 3
                canvas.drawLine(x, 0f, x, height, paint)
            }

            // Dibujar líneas horizontales
            for (i in 1..2) {
                val y = height * i / 3
                canvas.drawLine(0f, y, width, y, paint)
            }
        }
    }

    private fun setupControls() {
        // Botón de flash
        binding.btnFlash.setOnClickListener {
            toggleFlash()
        }

        // Botón de captura (foto/video)
        binding.btnCapture.setOnClickListener {
            if (isRecording) {
                // Modo video: capturar frame y enviar datos
                captureVideoFrameAndSendData()
            } else {
                // Modo foto: tomar foto normal
                takePhoto()
            }
        }

        // Botón para cambiar modo (foto/video)
        binding.btnToggle.setOnClickListener {
            isRecording = !isRecording
            updateButtonAppearance()
        }

        binding.btnMeasure.setOnClickListener {
            if (isRecording) { // Solo permitir medición en modo video
                isMeasuring = !isMeasuring
                binding.btnMeasure.setImageResource(
                    if (isMeasuring) R.drawable.ic_measure_on else R.drawable.ic_measure_off
                )
                binding.tvRealSize.visibility = if (isMeasuring) View.VISIBLE else View.GONE
            }
        }

        updateButtonAppearance()
        setupCropControls()
    }

    private fun toggleFlash() {
        flashState = when (flashState) {
            FlashState.Off -> {
                binding.btnFlash.setImageResource(R.drawable.ic_flash_auto)
                FlashState.Auto
            }
            FlashState.Auto -> {
                binding.btnFlash.setImageResource(R.drawable.ic_flash_on)
                FlashState.On
            }
            FlashState.On -> {
                binding.btnFlash.setImageResource(R.drawable.ele)
                FlashState.Torch
            }
            FlashState.Torch -> {
                binding.btnFlash.setImageResource(R.drawable.ic_flash_off)
                FlashState.Off
            }
        }

        applyFlashState()
    }

    private fun applyFlashState() {
        when (flashState) {
            FlashState.Off -> {
                imageCapture?.flashMode = ImageCapture.FLASH_MODE_OFF
                camera?.cameraControl?.enableTorch(false)
            }
            FlashState.Auto -> {
                imageCapture?.flashMode = ImageCapture.FLASH_MODE_AUTO
                camera?.cameraControl?.enableTorch(false)
            }
            FlashState.On -> {
                imageCapture?.flashMode = ImageCapture.FLASH_MODE_ON
                camera?.cameraControl?.enableTorch(false)
            }
            FlashState.Torch -> {
                imageCapture?.flashMode = ImageCapture.FLASH_MODE_OFF
                camera?.cameraControl?.enableTorch(true)
            }
        }
    }

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return

        val imageCaptureListener = object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(imageProxy: ImageProxy) {
                super.onCaptureSuccess(imageProxy)

                val bitmap = imageProxy.toBitmap()
                latestCapturedImage = bitmap
                imageProxy.close()

                runOnUiThread {
                    showImagePreviewDialog(bitmap)
                }
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e(TAG, "Photo capture failed: ${exception.message}", exception)
            }
        }

        imageCapture.takePicture(
            ContextCompat.getMainExecutor(this),
            imageCaptureListener
        )
    }

    private fun updateButtonAppearance() {
        if (isRecording) {
            // Modo video (grabación)
            binding.btnToggle.setImageResource(R.drawable.lente)
            binding.btnCapture.setImageResource(R.drawable.clik)
            binding.tvDistancePlaceholder.visibility = View.VISIBLE
            binding.btnMeasure.visibility = View.VISIBLE

            // Mostrar controles de recorte solo en modo video
            binding.cropControls.visibility = View.VISIBLE
            isInVideoMode = true
            updateCropOverlay()
        } else {
            // Modo foto
            binding.btnToggle.setImageResource(R.drawable.cameralive2)
            binding.btnCapture.setImageResource(R.drawable.clik)
            binding.tvDistancePlaceholder.visibility = View.GONE
            binding.btnMeasure.visibility = View.GONE
            binding.tvRealSize.visibility = View.GONE

            // Ocultar controles de recorte cuando no está en modo video
            binding.cropControls.visibility = View.GONE
            isInVideoMode = false
            binding.cropOverlay.setImageDrawable(null)
        }
    }

    private fun setupCropControls() {

        val shapeSpinner: Spinner = binding.shapeSpinner
        ArrayAdapter.createFromResource(
            this,
            R.array.shape_options,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            shapeSpinner.adapter = adapter
        }

        shapeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                isCircle = position == 1 // posición 1 es "Círculo"
                updateCropOverlay()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.widthSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                widthRatio = progress / 100f
                binding.widthValueText.text = "$progress%"
                updateCropOverlay()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        binding.heightSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                heightRatio = progress / 100f
                binding.heightValueText.text = "$progress%"
                updateCropOverlay()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
    }

    private fun updateCropOverlay() {
        if (!isInVideoMode) return

        binding.cropOverlay.post {
            val overlay = binding.cropOverlay
            val size = overlay.width.coerceAtMost(overlay.height)

            if (size == 0) return@post

            val overlayBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(overlayBitmap)

            val cropWidth = (size * widthRatio).toInt()
            val cropHeight = (size * heightRatio).toInt()

            val left = (size - cropWidth) / 2
            val top = (size - cropHeight) / 2

            canvas.drawColor(Color.parseColor("#80000000"))

            Paint().apply {
                color = Color.TRANSPARENT
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)

                if (isCircle) {
                    // Dibujar óvalo transparente para el círculo
                    canvas.drawOval(
                        RectF(left.toFloat(), top.toFloat(),
                            (left + cropWidth).toFloat(), (top + cropHeight).toFloat()),
                        this
                    )
                } else {
                    // Dibujar rectángulo transparente
                    canvas.drawRect(
                        RectF(left.toFloat(), top.toFloat(),
                            (left + cropWidth).toFloat(), (top + cropHeight).toFloat()),
                        this
                    )
                }
            }

            Paint().apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 4f

                if (isCircle) {
                    // Dibujar borde del círculo
                    canvas.drawOval(
                        RectF(left.toFloat(), top.toFloat(),
                            (left + cropWidth).toFloat(), (top + cropHeight).toFloat()),
                        this
                    )
                } else {
                    // Dibujar borde del rectángulo
                    canvas.drawRect(
                        RectF(left.toFloat(), top.toFloat(),
                            (left + cropWidth).toFloat(), (top + cropHeight).toFloat()),
                        this
                    )
                }
            }

            overlay.setImageBitmap(overlayBitmap)
        }
    }

    private fun showImagePreviewDialog(bitmap: Bitmap) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_image_preview, null)

        previewDialog = Dialog(this).apply {
            setContentView(dialogView)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setCancelable(false)
            show()
        }

        dialogImageView = dialogView.findViewById(R.id.dialog_image_view)
        btnSave = dialogView.findViewById(R.id.btn_save)
        btnDelete = dialogView.findViewById(R.id.btn_delete)

        dialogImageView.setImageBitmap(bitmap)

        btnSave.setOnClickListener {
            saveImageToGallery(bitmap)
            previewDialog.dismiss()
        }

        btnDelete.setOnClickListener {
            latestCapturedImage = null
            previewDialog.dismiss()
        }
    }

    private fun saveImageToGallery(bitmap: Bitmap) {
        try {
            val tempFile = File(cacheDir, "temp_${System.currentTimeMillis()}.png").apply {
                FileOutputStream(this).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw IOException("Failed to compress bitmap")
                    }
                }
            }

            val resolution = "${bitmap.width}x${bitmap.height}"

            previewDialog.dismiss()

            val intent = Intent(this, CutImage::class.java).apply {
                putExtra("IMAGE_URI", Uri.fromFile(tempFile).toString())
                putExtra("IMAGE_RESOLUTION", resolution)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)

        } catch (e: Exception) {
            Log.e(TAG, "Error al guardar imagen temporal", e)
            Toast.makeText(this, "Error al procesar imagen", Toast.LENGTH_SHORT).show()
        }
    }

    private fun ImageProxy.toBitmap(): Bitmap {
        val buffer = planes[0].buffer
        buffer.rewind()
        val bytes = ByteArray(buffer.capacity())
        buffer.get(bytes)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(gridStateReceiver)
        cameraExecutor.shutdown()
        binding.cropOverlay.setImageDrawable(null)
    }

    companion object {
        private const val TAG = "CameraXApp"
        private val REQUIRED_PERMISSIONS = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        ).apply {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }

    @SuppressLint("UnsafeOptInUsageError")
    private fun analyzeFrame(imageProxy: ImageProxy) {
        try {
            // Obtener parámetros básicos
            val distanceText = binding.tvDistancePlaceholder.text.toString()
            val distanceCm = distanceText.toFloatOrNull() ?: 0f
            val originalWidth = imageProxy.width.toFloat()
            val originalHeight = imageProxy.height.toFloat()

            // Calcular dimensiones de recorte (en píxeles)
            val cropWidthPx = originalWidth * widthRatio
            val cropHeightPx = originalHeight * heightRatio

            // Obtener factores de calibración
            val calibration = CalibrationManager.getCalibration(this)
            if (calibration == null) {
                binding.tvRealSize.text = "Calibre primero el dispositivo"
                return
            }

            // Calcular medidas reales
            val realWidthCm = (cropWidthPx * distanceCm) / (calibration.widthFactor * calibration.calibrationDistance)
            val realHeightCm = (cropHeightPx * distanceCm) / (calibration.heightFactor * calibration.calibrationDistance)

            // Determinar si es un círculo perfecto (ancho = alto)
            val isPerfectCircle = isCircle && (cropWidthPx == cropHeightPx)

            // Mostrar resultados según la forma seleccionada
            runOnUiThread {
                if (isCircle) {
                    if (isPerfectCircle) {
                        // Círculo perfecto - mostrar diámetro, radio y área
                        val diameter = realWidthCm // Para círculo perfecto, ancho = diámetro
                        val radius = diameter / 2
                        val area = Math.PI * radius * radius

                        binding.tvRealSize.text = """
                        Diámetro: %.2f cm
                        Radio: %.2f cm
                        Área: %.2f cm²
                    """.format(diameter, radius, area)
                    } else {
                        // Óvalo - mostrar ejes, radios y área
                        val majorAxis = maxOf(realWidthCm, realHeightCm)
                        val minorAxis = minOf(realWidthCm, realHeightCm)
                        val majorRadius = majorAxis / 2
                        val minorRadius = minorAxis / 2
                        val area = Math.PI * majorRadius * minorRadius

                        binding.tvRealSize.text = """
                        Eje mayor: %.2f cm
                        Eje menor: %.2f cm
                        Radio mayor: %.2f cm
                        Radio menor: %.2f cm
                        Área: %.2f cm²
                    """.format(majorAxis, minorAxis, majorRadius, minorRadius, area)
                    }
                } else {
                    // Rectángulo/Cuadrado - mostrar ancho, alto y área
                    val area = realWidthCm * realHeightCm
                    binding.tvRealSize.text = """
                    Ancho: %.2f cm
                    Alto: %.2f cm
                    Área: %.2f cm²
                """.format(realWidthCm, realHeightCm, area)
                }
            }

            // Logs de diagnóstico
            Log.d(TAG, """
        ┌─── CÁLCULO UNIFICADO ───
        │ Original: ${originalWidth.toInt()}x${originalHeight.toInt()}px
        │ Recorte: ${cropWidthPx.toInt()}x${cropHeightPx.toInt()}px
        │ Distancia: $distanceCm cm
        │ Factores: ${calibration.widthFactor} (ancho), ${calibration.heightFactor} (alto)
        │ Calibrado a: ${calibration.calibrationDistance} cm
        │ Resultado: ${"%.2f".format(realWidthCm)} cm x ${"%.2f".format(realHeightCm)} cm
        └─────────────────────────
        """.trimIndent())

        } catch (e: Exception) {
            Log.e(TAG, "Error en análisis: ${e.message}")
        } finally {
            imageProxy.close()
        }
    }




    @SuppressLint("UnsafeOptInUsageError")
    private fun captureVideoFrameAndSendData() {
        val imageCapture = imageCapture ?: return

        imageCapture.takePicture(
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(imageProxy: ImageProxy) {
                    try {
                        // Obtener datos básicos
                        val distanceText = binding.tvDistancePlaceholder.text.toString()
                        val distanceCm = distanceText.toFloatOrNull() ?: 0f
                        val originalWidth = imageProxy.width.toFloat()
                        val originalHeight = imageProxy.height.toFloat()

                        // Calcular recorte según los controles deslizantes
                        val cropWidthPx = (originalWidth * widthRatio).toInt()
                        val cropHeightPx = (originalHeight * heightRatio).toInt()
                        val left = (originalWidth - cropWidthPx) / 2
                        val top = (originalHeight - cropHeightPx) / 2

                        // Convertir a Bitmap y recortar
                        val bitmap = imageProxy.toBitmap()
                        val croppedBitmap = if (isCircle) {
                            createOvalBitmap(bitmap, left.toInt(), top.toInt(), cropWidthPx, cropHeightPx)
                        } else {
                            Bitmap.createBitmap(
                                bitmap,
                                left.toInt(),
                                top.toInt(),
                                cropWidthPx,
                                cropHeightPx
                            )
                        }

                        // Calcular medidas reales
                        val calibration = CalibrationManager.getCalibration(this@Camera)
                        if (calibration == null) {
                            Toast.makeText(this@Camera, "Debe calibrar primero el dispositivo", Toast.LENGTH_SHORT).show()
                            return
                        }

                        val realWidthCm = (cropWidthPx * distanceCm) / (calibration.widthFactor * calibration.calibrationDistance)
                        val realHeightCm = (cropHeightPx * distanceCm) / (calibration.heightFactor * calibration.calibrationDistance)

                        // Calcular todas las métricas posibles
                        val isPerfectCircle = isCircle && (cropWidthPx == cropHeightPx)
                        val area = if (isCircle) {
                            if (isPerfectCircle) {
                                val radius = realWidthCm / 2
                                Math.PI * radius * radius
                            } else {
                                val majorRadius = maxOf(realWidthCm, realHeightCm) / 2
                                val minorRadius = minOf(realWidthCm, realHeightCm) / 2
                                Math.PI * majorRadius * minorRadius
                            }
                        } else {
                            realWidthCm * realHeightCm.toDouble()
                        }

                        val diameter = if (isPerfectCircle) realWidthCm else null
                        val radius = if (isPerfectCircle) realWidthCm / 2 else null
                        val majorAxis = if (isCircle && !isPerfectCircle) maxOf(realWidthCm, realHeightCm) else null
                        val minorAxis = if (isCircle && !isPerfectCircle) minOf(realWidthCm, realHeightCm) else null
                        val majorRadius = if (isCircle && !isPerfectCircle) majorAxis?.div(2) else null
                        val minorRadius = if (isCircle && !isPerfectCircle) minorAxis?.div(2) else null

                        // Guardar imagen temporal como PNG
                        val tempFile = File(cacheDir, "temp_video_frame_${System.currentTimeMillis()}.png").apply {
                            FileOutputStream(this).use { out ->
                                croppedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                            }
                        }

                        // Enviar a la actividad de resultados
                        Intent(this@Camera, ResultCameraLive::class.java).apply {
                            putExtra("IMAGE_URI", Uri.fromFile(tempFile).toString())
                            putExtra("WIDTH_CM", realWidthCm)
                            putExtra("HEIGHT_CM", realHeightCm)
                            putExtra("DISTANCE_CM", distanceCm)
                            putExtra("RESOLUTION", "${cropWidthPx}x${cropHeightPx}")
                            putExtra("AREA", area)
                            putExtra("DIAMETER", diameter)
                            putExtra("RADIUS", radius)
                            putExtra("MAJOR_AXIS", majorAxis)
                            putExtra("MINOR_AXIS", minorAxis)
                            putExtra("MAJOR_RADIUS", majorRadius)
                            putExtra("MINOR_RADIUS", minorRadius)
                            putExtra("IS_CIRCLE", isCircle)
                            putExtra("IS_PERFECT_CIRCLE", isPerfectCircle)
                            putExtra("FROM_VIDEO", true)
                        }.also { startActivity(it) }

                    } catch (e: Exception) {
                        Log.e(TAG, "Error al procesar frame de video", e)
                    } finally {
                        imageProxy.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Error al capturar frame de video", exception)
                }
            }
        )
    }

    // Función auxiliar para crear bitmap ovalado
    private fun createOvalBitmap(source: Bitmap, x: Int, y: Int, width: Int, height: Int): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint().apply { isAntiAlias = true }
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())

        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawOval(rect, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

        val sourceRect = Rect(x, y, x + width, y + height)
        canvas.drawBitmap(source, sourceRect, rect, paint)

        return output
    }
}