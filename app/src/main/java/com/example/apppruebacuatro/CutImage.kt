package com.example.apppruebacuatro

import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException


class CutImage : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private lateinit var rectangleOverlay: OverlayView
    private lateinit var widthSeekBar: SeekBar
    private lateinit var heightSeekBar: SeekBar
    private lateinit var widthValueText: TextView
    private lateinit var heightValueText: TextView
    private lateinit var shapeSpinner: Spinner

    private lateinit var originalBitmap: Bitmap
    private var rectWidth = 0.5f
    private var rectHeight = 0.5f
    private var rectX = 0.5f
    private var rectY = 0.5f

    private var croppedWidth = 0
    private var croppedHeight = 0
    private var isCircle = false


    private lateinit var tempImageFile: File

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.TRANSPARENT
        setContentView(R.layout.activity_cut_image)

        initViews()
        setupControls()
        loadImage()
    }

    private fun initViews() {
        imageView = findViewById(R.id.imageView)
        rectangleOverlay = findViewById(R.id.rectangleOverlay)
        widthSeekBar = findViewById(R.id.widthSeekBar)
        heightSeekBar = findViewById(R.id.heightSeekBar)
        widthValueText = findViewById(R.id.widthValueText)
        heightValueText = findViewById(R.id.heightValueText)
        shapeSpinner = findViewById(R.id.shapeSpinner)
        val imageContainer = findViewById<FrameLayout>(R.id.imageContainer)


        imageView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_MOVE -> {
                    val containerX = event.x.coerceIn(0f, imageContainer.width.toFloat())
                    val containerY = event.y.coerceIn(0f, imageContainer.height.toFloat())

                    rectX = (containerX / imageContainer.width).coerceIn(0f, 1f)
                    rectY = (containerY / imageContainer.height).coerceIn(0f, 1f)
                    updateOverlay()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupControls() {
        findViewById<com.google.android.material.button.MaterialButton>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<com.google.android.material.button.MaterialButton>(R.id.btnNext).setOnClickListener { applyCropping() }

        shapeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                isCircle = position == 1
                rectangleOverlay.isCircle = isCircle
                updateOverlay()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        widthSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                rectWidth = progress / 100f
                widthValueText.text = "${progress}%"
                updateOverlay()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        heightSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                rectHeight = progress / 100f
                heightValueText.text = "${progress}%"
                updateOverlay()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun loadImage() {
        try {
            val imageUriString = intent.getStringExtra("IMAGE_URI") ?: run {
                Toast.makeText(this, "No se proporcionó imagen", Toast.LENGTH_SHORT).show()
                finish()
                return
            }

            val uri = Uri.parse(imageUriString)
            val inputStream = contentResolver.openInputStream(uri) ?: throw IOException("No se pudo abrir el archivo")

            originalBitmap = BitmapFactory.decodeStream(inputStream)
            imageView.setImageBitmap(originalBitmap)

            tempImageFile = File.createTempFile("temp_img_", ".png", cacheDir).apply {
                inputStream.use { input ->
                    FileOutputStream(this).use { output ->
                        input.copyTo(output)
                    }
                }
            }

            imageView.post { updateOverlay() }

        } catch (e: Exception) {
            Log.e("CutImage", "Error al cargar imagen", e)
            Toast.makeText(this, "Error al cargar imagen: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun updateOverlay() {
        if (!::originalBitmap.isInitialized) return

        val imageContainer = findViewById<FrameLayout>(R.id.imageContainer)
        val containerWidth = imageContainer.width.toFloat()
        val containerHeight = imageContainer.height.toFloat()

        val rectViewWidth = (rectWidth * containerWidth).coerceAtMost(containerWidth)
        val rectViewHeight = (rectHeight * containerHeight).coerceAtMost(containerHeight)

        val maxX = containerWidth - rectViewWidth
        val maxY = containerHeight - rectViewHeight

        val viewRectLeft = (rectX * containerWidth - rectViewWidth / 2).coerceIn(0f, maxX)
        val viewRectTop = (rectY * containerHeight - rectViewHeight / 2).coerceIn(0f, maxY)

        rectangleOverlay.rectLeft = viewRectLeft
        rectangleOverlay.rectTop = viewRectTop
        rectangleOverlay.rectRight = viewRectLeft + rectViewWidth
        rectangleOverlay.rectBottom = viewRectTop + rectViewHeight

        rectangleOverlay.invalidate()
    }

    private fun applyCropping() {
        if (!::originalBitmap.isInitialized) {
            Toast.makeText(this, "Imagen no cargada", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val left = (rectX * originalBitmap.width - (rectWidth * originalBitmap.width) / 2).toInt().coerceIn(0, originalBitmap.width)
                val top = (rectY * originalBitmap.height - (rectHeight * originalBitmap.height) / 2).toInt().coerceIn(0, originalBitmap.height)
                val width = (rectWidth * originalBitmap.width).toInt().coerceIn(0, originalBitmap.width - left)
                val height = (rectHeight * originalBitmap.height).toInt().coerceIn(0, originalBitmap.height - top)

                val croppedBitmap = if (isCircle) {
                    createOvalBitmap(originalBitmap, left, top, width, height)
                } else {
                    Bitmap.createBitmap(originalBitmap, left, top, width, height)
                }

                val outputFile = File.createTempFile("cropped_", ".png", cacheDir)
                FileOutputStream(outputFile).use { out ->
                    croppedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }

                croppedWidth = width
                croppedHeight = height

                val originalResolution = "${originalBitmap.width}x${originalBitmap.height}"
                val croppedResolution = "${width}x${height}"

                val intent = Intent(this@CutImage, SecondStep::class.java).apply {
                    putExtra("IMAGE_URI", Uri.fromFile(outputFile).toString())
                    putExtra("RESOLUTION_TEXT", croppedResolution)
                    putExtra("ORIGINAL_RESOLUTION", originalResolution)
                    putExtra("IS_CIRCLE", isCircle)
                }
                startActivity(intent)

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showError("Error al recortar: ${e.message}")
                }
            }
        }
    }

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

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        Log.e("CutImage", message)
    }

    override fun onDestroy() {
        if (::tempImageFile.isInitialized) {
            tempImageFile.delete()
        }
        if (::originalBitmap.isInitialized) {
            originalBitmap.recycle()
        }
        super.onDestroy()
    }
}