package com.example.apppruebacuatro

import android.Manifest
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
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max
import kotlin.math.min

class Results : AppCompatActivity() {

    private lateinit var resultImageView: ImageView
    private lateinit var dataTextView: TextView
    private lateinit var sizeTextView: TextView
    private lateinit var exportButton: Button
    private lateinit var backButton: LinearLayout
    private lateinit var exportProgressBar: ProgressBar
    private var pdfFile: File? = null
    private var imageBitmap: Bitmap? = null

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) exportToPdf()
        else showToast("Permiso denegado para exportar PDF")
    }

    private val manageStorageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            Environment.isExternalStorageManager()) {
            exportToPdf()
        } else {
            showToast("Se requieren permisos de almacenamiento")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.TRANSPARENT
        setContentView(R.layout.activity_results)

        initViews()
        loadImage()
        displayMeasurementData()
        setupButtons()
    }

    private fun initViews() {
        resultImageView = findViewById(R.id.resultImageView)
        dataTextView = findViewById(R.id.dataTextView)
        sizeTextView = findViewById(R.id.sizeTextView)
        exportButton = findViewById(R.id.exportButton)
        backButton = findViewById(R.id.backButton)
        exportProgressBar = findViewById(R.id.exportProgressBar)
    }

    private fun loadImage() {
        intent.getStringExtra("IMAGE_URI")?.let { uriString ->
            try {
                val uri = Uri.parse(uriString)
                contentResolver.openInputStream(uri)?.use { stream ->
                    imageBitmap = BitmapFactory.decodeStream(stream)
                    resultImageView.setImageBitmap(imageBitmap)
                }
            } catch (e: Exception) {
                Log.e("Results", "Error loading image", e)
                showToast("Error al cargar imagen")
            }
        }
    }

    private fun displayMeasurementData() {
        val distance = intent.getStringExtra("DISTANCE") ?: "?"
        val isCircle = intent.getBooleanExtra("IS_CIRCLE", false)
        val isPerfectCircle = intent.getBooleanExtra("IS_PERFECT_CIRCLE", false)

        val stringBuilder = StringBuilder()
        stringBuilder.append("Tamaño real calculado:\n")

        if (isCircle) {
            if (isPerfectCircle) {
                // Círculo perfecto
                val diameter = intent.getFloatExtra("DIAMETER", 0f)
                val radius = intent.getFloatExtra("RADIUS", 0f)
                val area = intent.getFloatExtra("AREA", 0f)

                stringBuilder.append("Diámetro: ${"%.2f".format(diameter)} cm\n")
                stringBuilder.append("Radio: ${"%.2f".format(radius)} cm\n")
                stringBuilder.append("Área: ${"%.2f".format(area)} cm²\n")
            } else {
                // Óvalo
                val width = intent.getFloatExtra("REAL_WIDTH", 0f)
                val height = intent.getFloatExtra("REAL_HEIGHT", 0f)
                val area = intent.getFloatExtra("AREA", 0f)
                val majorRadius = max(width, height) / 2
                val minorRadius = min(width, height) / 2

                stringBuilder.append("Eje mayor: ${"%.2f".format(max(width, height))} cm\n")
                stringBuilder.append("Eje menor: ${"%.2f".format(min(width, height))} cm\n")
                stringBuilder.append("Radio mayor: ${"%.2f".format(majorRadius)} cm\n")
                stringBuilder.append("Radio menor: ${"%.2f".format(minorRadius)} cm\n")
                stringBuilder.append("Área: ${"%.2f".format(area)} cm²\n")
            }
        } else {
            // Rectángulo o cuadrado
            val width = intent.getFloatExtra("REAL_WIDTH", 0f)
            val height = intent.getFloatExtra("REAL_HEIGHT", 0f)
            val area = width * height

            stringBuilder.append("Ancho: ${"%.2f".format(width)} cm\n")
            stringBuilder.append("Alto: ${"%.2f".format(height)} cm\n")
            stringBuilder.append("Área: ${"%.2f".format(area)} cm²\n")
        }

        dataTextView.text = "Distancia medida: $distance cm"
        sizeTextView.text = stringBuilder.toString()
    }

    private fun setupButtons() {
        backButton.setOnClickListener {
            navigateToMain()
        }

        exportButton.setOnClickListener {
            checkPermissionsAndExport()
        }
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        })
        finish()
    }

    private fun checkPermissionsAndExport() {
        if (hasStoragePermission()) {
            exportToPdf()
        } else {
            requestStoragePermission()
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
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    private fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun exportToPdf() {
        showExportControls(false)

        try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // Tamaño A4
            val page = document.startPage(pageInfo)

            drawPdfContent(page.canvas)
            document.finishPage(page)

            pdfFile = createPdfFile()
            pdfFile?.let { file ->
                FileOutputStream(file).use { outputStream ->
                    document.writeTo(outputStream)
                    document.close()

                    // Notificar al sistema del nuevo archivo
                    sendBroadcast(
                        Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE).apply {
                            data = Uri.fromFile(file)
                        }
                    )

                    showToast("PDF guardado en SnapSize")
                    sharePdf(file)
                }
            }
        } catch (e: Exception) {
            Log.e("PDF_EXPORT", "Error al generar PDF", e)
            showToast("Error al generar PDF: ${e.message}")
        } finally {
            showExportControls(true)
        }
    }

    private fun drawPdfContent(canvas: Canvas) {
        // Paint normal
        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        // Paint en negritas
        val boldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Márgenes y posiciones
        val margin = 50f
        var yPos = margin
        val pageWidth = 595f
        val maxImageWidth = pageWidth - (2 * margin)

        // Título en negritas
        canvas.drawText("Informe de Medición", margin, yPos, boldPaint.apply { textSize = 18f })
        yPos += 30f

        // Imagen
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

        // Título de sección en negritas
        canvas.drawText("Datos de Medición:", margin, yPos, boldPaint.apply { textSize = 16f })
        yPos += 25f

        // Texto restante con paint normal
        val distance = intent.getStringExtra("DISTANCE") ?: "?"
        val isCircle = intent.getBooleanExtra("IS_CIRCLE", false)
        val isPerfectCircle = intent.getBooleanExtra("IS_PERFECT_CIRCLE", false)

        canvas.drawText("Distancia medida: $distance cm", margin, yPos, paint)
        yPos += 20f

        if (isCircle) {
            if (isPerfectCircle) {
                val diameter = intent.getFloatExtra("DIAMETER", 0f)
                val radius = intent.getFloatExtra("RADIUS", 0f)
                val area = intent.getFloatExtra("AREA", 0f)

                canvas.drawText("Diámetro: ${"%.2f".format(diameter)} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Radio: ${"%.2f".format(radius)} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Área: ${"%.2f".format(area)} cm²", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Forma: Círculo", margin, yPos, paint)
            } else {
                val width = intent.getFloatExtra("REAL_WIDTH", 0f)
                val height = intent.getFloatExtra("REAL_HEIGHT", 0f)
                val area = intent.getFloatExtra("AREA", 0f)

                canvas.drawText("Eje mayor: ${"%.2f".format(max(width, height))} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Eje menor: ${"%.2f".format(min(width, height))} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Radio mayor: ${"%.2f".format(max(width, height)/2)} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Radio menor: ${"%.2f".format(min(width, height)/2)} cm", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Área: ${"%.2f".format(area)} cm²", margin, yPos, paint)
                yPos += 20f
                canvas.drawText("Forma: Óvalo", margin, yPos, paint)
            }
        } else {
            val width = intent.getFloatExtra("REAL_WIDTH", 0f)
            val height = intent.getFloatExtra("REAL_HEIGHT", 0f)
            val area = width * height

            canvas.drawText("Ancho: ${"%.2f".format(width)} cm", margin, yPos, paint)
            yPos += 20f
            canvas.drawText("Alto: ${"%.2f".format(height)} cm", margin, yPos, paint)
            yPos += 20f
            canvas.drawText("Área: ${"%.2f".format(area)} cm²", margin, yPos, paint)
            yPos += 20f
            if (width == height) {
                canvas.drawText("Forma: Cuadrado", margin, yPos, paint)
            } else {
                canvas.drawText("Forma: Rectángulo", margin, yPos, paint)
            }
        }

        // Pie de página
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

    private fun showExportControls(show: Boolean) {
        runOnUiThread {
            if (show) {
                exportProgressBar.visibility = View.GONE
                exportButton.visibility = View.VISIBLE
                backButton.visibility = View.VISIBLE
            } else {
                exportProgressBar.visibility = View.VISIBLE
                exportButton.visibility = View.GONE
                backButton.visibility = View.GONE
            }
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        imageBitmap?.recycle()
        super.onDestroy()
    }
}