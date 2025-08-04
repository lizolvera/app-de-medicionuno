package com.example.apppruebacuatro

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.apppruebacuatro.databinding.ActivityResultCameraLiveBinding
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class ResultCameraLive : AppCompatActivity() {

    private lateinit var binding: ActivityResultCameraLiveBinding
    private var pdfFile: File? = null
    private var imageBitmap: Bitmap? = null
    private var isCircle = false
    private var isPerfectCircle = false

    private val manageStorageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            Environment.isExternalStorageManager()) {
            exportToPdf()
        } else {
            Toast.makeText(this, "Se requieren permisos de almacenamiento", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResultCameraLiveBinding.inflate(layoutInflater)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.TRANSPARENT
        setContentView(binding.root)

        isCircle = intent.getBooleanExtra("IS_CIRCLE", false)
        isPerfectCircle = isCircle && intent.getFloatExtra("WIDTH_CM", 0f) == intent.getFloatExtra("HEIGHT_CM", 0f)

        setupUI()
        loadDataFromIntent()
    }

    private fun setupUI() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.exportButton.setOnClickListener {
            if (hasStoragePermission()) {
                exportToPdf()
            } else {
                requestStoragePermission()
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadDataFromIntent() {
        intent?.let {
            val imageUri = it.getStringExtra("IMAGE_URI")?.let { uri -> Uri.parse(uri) }
            val widthCm = it.getFloatExtra("WIDTH_CM", 0f)
            val heightCm = it.getFloatExtra("HEIGHT_CM", 0f)
            val distanceCm = it.getFloatExtra("DISTANCE_CM", 0f)
            val area = it.getDoubleExtra("AREA", 0.0)

            imageUri?.let { uri ->
                try {
                    contentResolver.openInputStream(uri)?.use { stream ->
                        imageBitmap = BitmapFactory.decodeStream(stream)
                        binding.resultImageView.setImageBitmap(imageBitmap)
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Error al cargar imagen", Toast.LENGTH_SHORT).show()
                }
            }

            binding.dataTextView.text = "Distancia medida: ${"%.2f".format(distanceCm)} cm"

            val resultText = buildString {
                append("Tamaño real calculado:\n")

                if (isCircle) {
                    if (isPerfectCircle) {
                        val diameter = widthCm
                        val radius = diameter / 2
                        append("Diámetro: ${"%.2f".format(diameter)} cm\n")
                        append("Radio: ${"%.2f".format(radius)} cm\n")
                        append("Área: ${"%.2f".format(area)} cm²\n")
                    } else {
                        val majorAxis = max(widthCm, heightCm)
                        val minorAxis = min(widthCm, heightCm)
                        append("Eje mayor: ${"%.2f".format(majorAxis)} cm\n")
                        append("Eje menor: ${"%.2f".format(minorAxis)} cm\n")
                        append("Radio mayor: ${"%.2f".format(majorAxis / 2)} cm\n")
                        append("Radio menor: ${"%.2f".format(minorAxis / 2)} cm\n")
                        append("Área: ${"%.2f".format(area)} cm²\n")
                    }
                } else {
                    append("Ancho: ${"%.2f".format(widthCm)} cm\n")
                    append("Alto: ${"%.2f".format(heightCm)} cm\n")
                    append("Área: ${"%.2f".format(area)} cm²\n")
                }
            }

            binding.sizeTextView.text = resultText
        }
    }

    private fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                manageStorageLauncher.launch(intent)
            } catch (e: Exception) {
                val intent = Intent().apply {
                    action = Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                }
                manageStorageLauncher.launch(intent)
            }
        } else {
            Toast.makeText(this, "Se requieren permisos de almacenamiento", Toast.LENGTH_SHORT).show()
        }
    }

    private fun exportToPdf() {
        binding.exportProgressBar.visibility = View.VISIBLE
        binding.exportButton.isEnabled = false

        try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)

            drawPdfContent(page.canvas)
            document.finishPage(page)

            pdfFile = createPdfFile()
            pdfFile?.let { file ->
                FileOutputStream(file).use { outputStream ->
                    document.writeTo(outputStream)

                    // Notificar al sistema del nuevo archivo
                    sendBroadcast(
                        Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE).apply {
                            data = Uri.fromFile(file)
                        }
                    )

                    Toast.makeText(this, "PDF guardado en SnapSize", Toast.LENGTH_SHORT).show()
                    sharePdf(file)
                }
            }

            document.close()
        } catch (e: Exception) {
            Toast.makeText(this, "Error al generar PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            binding.exportProgressBar.visibility = View.GONE
            binding.exportButton.isEnabled = true
        }
    }

    private fun drawPdfContent(canvas: Canvas) {
        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val boldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Configuración de márgenes y dimensiones
        val margin = 50f
        var yPos = margin
        val pageWidth = 595f
        val maxImageWidth = pageWidth - (2 * margin)

        // Título (en la parte superior)
        canvas.drawText("Informe de Medición", margin, yPos, boldPaint.apply {
            textSize = 16f
        })
        yPos += 30f

        // Imagen (debajo del título)
        imageBitmap?.let { bitmap ->
            val scaleFactor = minOf(
                maxImageWidth / bitmap.width,
                (842 - yPos - 250) / bitmap.height
            )

            val scaledWidth = bitmap.width * scaleFactor
            val scaledHeight = bitmap.height * scaleFactor
            val xPos = (pageWidth - scaledWidth) / 2

            canvas.drawBitmap(
                Bitmap.createScaledBitmap(bitmap, scaledWidth.toInt(), scaledHeight.toInt(), true),
                xPos,
                yPos,
                null
            )
            yPos += scaledHeight + 20f
        }

        // Datos de medición (debajo de la imagen)
        val widthCm = intent.getFloatExtra("WIDTH_CM", 0f)
        val heightCm = intent.getFloatExtra("HEIGHT_CM", 0f)
        val distanceCm = intent.getFloatExtra("DISTANCE_CM", 0f)
        val area = intent.getDoubleExtra("AREA", 0.0)

        canvas.drawText("Datos de Medición:", margin, yPos, boldPaint.apply { textSize = 14f })
        yPos += 25f
        canvas.drawText("Distancia al objeto: ${"%.2f".format(distanceCm)} cm", margin, yPos, paint)
        yPos += 20f

        if (isCircle) {
            if (isPerfectCircle) {
                val diameter = widthCm
                val radius = diameter / 2

                canvas.drawText("Diámetro: ${"%.2f".format(diameter)} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Radio: ${"%.2f".format(radius)} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Área: ${"%.2f".format(area)} cm²", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Forma: Círculo", margin, yPos, paint)
            } else {
                val majorAxis = max(widthCm, heightCm)
                val minorAxis = min(widthCm, heightCm)

                canvas.drawText("Eje mayor: ${"%.2f".format(majorAxis)} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Eje menor: ${"%.2f".format(minorAxis)} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Radio mayor: ${"%.2f".format(majorAxis / 2)} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Radio menor: ${"%.2f".format(minorAxis / 2)} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Área: ${"%.2f".format(area)} cm²", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Forma: Óvalo", margin, yPos, paint)
            }
        } else {
            canvas.drawText("Ancho: ${"%.2f".format(widthCm)} cm", margin, yPos, paint)
            yPos += 20f
            canvas.drawText("Alto: ${"%.2f".format(heightCm)} cm", margin, yPos, paint)
            yPos += 20f
            canvas.drawText("Área: ${"%.2f".format(area)} cm²", margin, yPos, paint)
            yPos += 20f
            canvas.drawText("Forma: ${if (widthCm == heightCm) "Cuadrado" else "Rectángulo"}", margin, yPos, paint)
        }

        // Pie de página (al final)
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        canvas.drawText("Generado el ${dateFormat.format(Date())}", margin, 800f, paint.apply {
            textSize = 10f
            color = Color.GRAY
        })
    }

    private fun createPdfFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val snapSizeDir = File(Environment.getExternalStorageDirectory(), "SnapSize").apply {
            if (!exists()) mkdirs()
        }
        return File(snapSizeDir, "Medicion_$timeStamp.pdf")
    }

    private fun sharePdf(pdfFile: File) {
        val uri = FileProvider.getUriForFile(
            this,
            "${packageName}.provider",
            pdfFile
        )

        Intent().apply {
            action = Intent.ACTION_SEND
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }.also { intent ->
            startActivity(Intent.createChooser(intent, "Compartir informe PDF"))
        }
    }

    override fun onDestroy() {
        imageBitmap?.recycle()
        super.onDestroy()
    }
}