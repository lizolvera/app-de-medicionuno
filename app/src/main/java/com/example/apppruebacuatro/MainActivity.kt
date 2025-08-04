package com.example.apppruebacuatro

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.apppruebacuatro.Setting.TutorialStep

class MainActivity : AppCompatActivity() {

    private lateinit var pythonMessageTextView: TextView
    private lateinit var btnCamera: ImageButton
    private lateinit var btnCameraLive: ImageButton
    private lateinit var btnSettings: ImageButton
    private lateinit var btnRecord: ImageButton

    private lateinit var tutorialManager: TutorialManager
    private var currentTutorialStep = 0
    private val tutorialSteps = listOf(
        TutorialStep(R.drawable.tbi, "Este es un pequeño tutorial donde aprenderás a usar la aplicación"),
        TutorialStep(R.drawable.tuno, "Este es el menú principal de la aplicación"),
        TutorialStep(R.drawable.tcc, ""),
        TutorialStep(R.drawable.tcua, "Aquí podrás:\n- Activar el switch para agregar una cuadrícula en la cámara\n- Calibrar la aplicación\n- Volver a ver este tutorial cuando lo necesites"),
        TutorialStep(R.drawable.sde, "En la opción de calibración podrás:\n- Elegir el objeto de referencia\n- Ajustar sus dimensiones con las barras de alto y ancho"),
        TutorialStep(R.drawable.ise, "Proceso de calibración:\n1. Ingresa la distancia a la que tomaste la foto\n2. Ajusta sus dimensiones (puedes recortar rectangular o cuadrada)\n3. El recorte cuadrado da mejores resultados para objetos redondos y cuadrados\n4. Presiona 'Calibrar' para finalizar"),
        TutorialStep(R.drawable.tctr, ""),
        TutorialStep(R.drawable.aaa, "Con la calibración lista:\n1. Ingresa la distancia al objeto (parte superior) y obtener los resultados\n2. Presiona el botón al lado para exportar los resultados\n3. Ajusta las dimensiones con las barras de alto y ancho"),
        TutorialStep(R.drawable.tff, ""),
        TutorialStep(R.drawable.fto, "Con la calibración lista:\nPuedes tomar una foto del objeto que deseas medir"),
        TutorialStep(R.drawable.ffc, "Opciones para la foto:\n- Usar la foto capturada\n- Eliminarla para volver a tomar otra"),
        TutorialStep(R.drawable.fmc, "Al usar la foto:\n- Puedes mover el recorte para centrar el objeto\n- Ajustar sus dimensiones con las barras"),
        TutorialStep(R.drawable.fpmc, "Proceso final:\n1. Ingresa la distancia a la que tomaste la foto\n2. Presiona 'Continuar' para ver resultados\n3. Exporta los datos si lo deseas"),
        TutorialStep(R.drawable.th, ""),
        TutorialStep(R.drawable.thm, "En esta sección podrás:\n- Ver resultados anteriores (solo de Foto Fija)\n- Consultar tu historial de mediciones"),
        TutorialStep(R.drawable.resul, ""),
        TutorialStep(R.drawable.tft, "Pantalla de resultados a la que accedes desde:\n- Cámara en tiempo real\n- Foto fija\n- Historial")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        tutorialManager = TutorialManager(this)

        initViews()
        setupButtonListeners()
        setupWindowInsets()

        if (tutorialManager.shouldShowTutorial()) {
            showTutorialDialog()
        }
    }

    private fun initViews() {
        pythonMessageTextView = findViewById(R.id.pythonMessage)
        btnCamera = findViewById(R.id.btnCamera)
        btnCameraLive = findViewById(R.id.btnCameraLive)
        btnSettings = findViewById(R.id.btnSettings)
        btnRecord = findViewById(R.id.btnRecord)
    }

    private fun setupButtonListeners() {
        btnCamera.setOnClickListener(this::eventollamarcamara)
        btnCameraLive.setOnClickListener(this::eventollamarcamaralive)
        btnSettings.setOnClickListener(this::eventollamarconfiguracion)
        btnRecord.setOnClickListener(this::eventollamarhistorial)
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun showTutorialDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_tutorial, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        val tutorialImage = dialogView.findViewById<ImageView>(R.id.tutorialImage)
        val tutorialText = dialogView.findViewById<TextView>(R.id.tutorialText)
        val btnPrevious = dialogView.findViewById<Button>(R.id.btnPrevious)
        val btnNext = dialogView.findViewById<Button>(R.id.btnNext)
        val btnSkip = dialogView.findViewById<Button>(R.id.btnSkip)

        updateTutorialStep(tutorialImage, tutorialText, btnPrevious, btnNext)

        btnNext.setOnClickListener {
            if (currentTutorialStep < tutorialSteps.size - 1) {
                currentTutorialStep++
                updateTutorialStep(tutorialImage, tutorialText, btnPrevious, btnNext)
            } else {
                tutorialManager.markTutorialAsShown()
                dialog.dismiss()
            }
        }

        btnPrevious.setOnClickListener {
            if (currentTutorialStep > 0) {
                currentTutorialStep--
                updateTutorialStep(tutorialImage, tutorialText, btnPrevious, btnNext)
            }
        }

        btnSkip.setOnClickListener {
            tutorialManager.markTutorialAsShown()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateTutorialStep(
        imageView: ImageView,
        textView: TextView,
        btnPrevious: Button,
        btnNext: Button
    ) {
        val currentStep = tutorialSteps[currentTutorialStep]
        imageView.setImageResource(currentStep.imageRes)
        textView.text = currentStep.text

        btnPrevious.visibility = if (currentTutorialStep > 0) View.VISIBLE else View.GONE
        btnNext.text = if (currentTutorialStep == tutorialSteps.size - 1) "Cerrar" else "Siguiente"
    }

    fun eventollamarcamara(v: View) {
        startActivity(Intent(this, Camera::class.java))
    }

    fun eventollamarcamaralive(v: View) {
        Intent(this, Camera::class.java).apply {
            putExtra("MODE", "VIDEO")
            startActivity(this)
        }
    }

    fun eventollamarconfiguracion(v: View) {
        startActivity(Intent(this, Setting::class.java))
    }

    fun eventollamarhistorial(v: View) {
        startActivity(Intent(this, Record::class.java))
    }

    // Clase de datos para los pasos del tutorial
    data class TutorialStep(val imageRes: Int, val text: String)
}