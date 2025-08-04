package com.example.apppruebacuatro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.util.Size
import android.view.View
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.example.apppruebacuatro.databinding.ActivityCameraCalibrationFactorBinding
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class Camera_Calibration_Factor : AppCompatActivity() {

    private sealed class FlashState {
        object Off : FlashState()
        object Auto : FlashState()
        object On : FlashState()
        object Torch : FlashState()
    }

    private var flashState: FlashState = FlashState.Off
    private lateinit var binding: ActivityCameraCalibrationFactorBinding
    private lateinit var cameraExecutor: ExecutorService
    private var camera: androidx.camera.core.Camera? = null
    private var imageCapture: ImageCapture? = null

    private var flashMode = ImageCapture.FLASH_MODE_OFF
    private var widthRatio = 0.7f
    private var heightRatio = 0.9f

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "Se requiere permiso de cámara", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraCalibrationFactorBinding.inflate(layoutInflater)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.TRANSPARENT
        setContentView(binding.root)

        cameraExecutor = Executors.newSingleThreadExecutor()

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        setupControls()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder()
                    .setTargetResolution(Size(1080, 1080))
                    .build()
                    .also {
                        it.setSurfaceProvider(binding.cameraPreview.surfaceProvider)
                    }

                imageCapture = ImageCapture.Builder()
                    .setTargetResolution(Size(1080, 1080))
                    .setFlashMode(flashMode)
                    .build()

                val cameraSelector = CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                    .build()

                cameraProvider.unbindAll()

                camera = cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageCapture
                )

                applyFlashState()

                binding.widthSeekBar.progress = 70
                binding.heightSeekBar.progress = 90
                binding.widthValueText.text = "70%"
                binding.heightValueText.text = "90%"

                updateCropOverlay()

            } catch(exc: Exception) {
                Log.e(TAG, "Error al iniciar la cámara", exc)
                Toast.makeText(this, "Error al iniciar la cámara", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun setupControls() {
        binding.widthSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                widthRatio = progress / 100f
                binding.widthValueText.text = "$progress%"
                updateCropOverlay()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.heightSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                heightRatio = progress / 100f
                binding.heightValueText.text = "$progress%"
                updateCropOverlay()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.btnFlash.setOnClickListener { toggleFlash() }
        binding.btnCapture.setOnClickListener { takePhoto() }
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

    private fun updateCropOverlay() {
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
                canvas.drawRect(
                    RectF(left.toFloat(), top.toFloat(),
                        (left + cropWidth).toFloat(), (top + cropHeight).toFloat()),
                    this
                )
            }

            Paint().apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 4f
                canvas.drawRect(
                    RectF(left.toFloat(), top.toFloat(),
                        (left + cropWidth).toFloat(), (top + cropHeight).toFloat()),
                    this
                )
            }

            overlay.setImageBitmap(overlayBitmap)
        }
    }

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return

        imageCapture.takePicture(
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(imageProxy: ImageProxy) {
                    super.onCaptureSuccess(imageProxy)
                    try {
                        val squareBitmap = imageProxy.toBitmap()

                        val croppedBitmap = applyCrop(squareBitmap)

                        processBothImages(squareBitmap, croppedBitmap)
                    } finally {
                        imageProxy.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Error al capturar imagen: ${exception.message}", exception)
                    Toast.makeText(
                        this@Camera_Calibration_Factor,
                        "Error al capturar imagen",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun ImageProxy.toBitmap(): Bitmap {
        val buffer = planes[0].buffer
        buffer.rewind()
        val bytes = ByteArray(buffer.capacity())
        buffer.get(bytes)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun processBothImages(squareBitmap: Bitmap, croppedBitmap: Bitmap) {
        try {
            // Guardar la imagen cuadrada
            val squareFile = File.createTempFile("square_", ".png", cacheDir).apply {
                FileOutputStream(this).use { out ->
                    squareBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }

            // Guardar la imagen recortada
            val croppedFile = File.createTempFile("cropped_", ".png", cacheDir).apply {
                FileOutputStream(this).use { out ->
                    croppedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }

            // Pasar ambas imágenes y sus resoluciones
            Intent(this, Image_Preview_Calibration::class.java).apply {
                putExtra("SQUARE_IMAGE_URI", Uri.fromFile(squareFile).toString())
                putExtra("CROPPED_IMAGE_URI", Uri.fromFile(croppedFile).toString())
                putExtra("SQUARE_RESOLUTION", "${squareBitmap.width}x${squareBitmap.height}")
                putExtra("CROPPED_RESOLUTION", "${croppedBitmap.width}x${croppedBitmap.height}")
                startActivity(this)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error al procesar imágenes", e)
            Toast.makeText(this, "Error al procesar imágenes", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyCrop(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        val cropWidth = (width * widthRatio).toInt()
        val cropHeight = (height * heightRatio).toInt()

        val left = (width - cropWidth) / 2
        val top = (height - cropHeight) / 2

        return Bitmap.createBitmap(
            bitmap,
            left.coerceIn(0, width),
            top.coerceIn(0, height),
            cropWidth.coerceIn(0, width - left),
            cropHeight.coerceIn(0, height - top)
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    companion object {
        private const val TAG = "CameraCalibration"
    }
}