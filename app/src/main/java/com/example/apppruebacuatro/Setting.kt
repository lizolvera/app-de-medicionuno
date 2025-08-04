package com.example.apppruebacuatro

import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class Setting : AppCompatActivity() {
    private lateinit var btnCalibration: LinearLayout
    private lateinit var switchGrid: SwitchCompat
    private lateinit var sharedPreferences: SharedPreferences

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
        setContentView(R.layout.activity_setting)

        // Configuración de la barra de estado transparente
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.statusBarColor = Color.TRANSPARENT

        sharedPreferences = getSharedPreferences("AppPrefs", MODE_PRIVATE)

        initViews()
        setupButtonListeners()
        setupSwitchListener()
        loadSwitchState()
    }

    private fun initViews() {
        btnCalibration = findViewById(R.id.calibration_option)
        switchGrid = findViewById(R.id.switchGrid)
    }

    private fun setupButtonListeners() {
        btnCalibration.setOnClickListener(this::eventollamarconfig)

        // Listener para el tutorial
        findViewById<LinearLayout>(R.id.tutorial_option)?.setOnClickListener {
            showTutorialDialog()
        }
    }

    private fun setupSwitchListener() {
        switchGrid.setOnCheckedChangeListener { _, isChecked ->
            // Guardar el estado del switch
            sharedPreferences.edit().putBoolean("grid_enabled", isChecked).apply()

            // Enviar broadcast para actualizar la cámara (si está activa)
            sendGridStateBroadcast(isChecked)
        }
    }

    private fun loadSwitchState() {
        val isGridEnabled = sharedPreferences.getBoolean("grid_enabled", true)
        switchGrid.isChecked = isGridEnabled
    }

    fun eventollamarconfig(v: View) {
        startActivity(Intent(this, Camera_Calibration_Factor::class.java))
    }

    private fun sendGridStateBroadcast(isEnabled: Boolean) {
        val intent = Intent("GRID_STATE_CHANGED")
        intent.putExtra("grid_enabled", isEnabled)
        sendBroadcast(intent)
    }

    private fun showTutorialDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_tutorial, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        val tutorialImage = dialogView.findViewById<ImageView>(R.id.tutorialImage)
        val tutorialText = dialogView.findViewById<TextView>(R.id.tutorialText)
        val btnPrevious = dialogView.findViewById<Button>(R.id.btnPrevious)
        val btnNext = dialogView.findViewById<Button>(R.id.btnNext)
        val btnSkip = dialogView.findViewById<Button>(R.id.btnSkip)

        updateTutorialStep(currentTutorialStep, tutorialImage, tutorialText, btnPrevious, btnNext)

        btnNext.setOnClickListener {
            if (currentTutorialStep < tutorialSteps.size - 1) {
                currentTutorialStep++
                updateTutorialStep(currentTutorialStep, tutorialImage, tutorialText, btnPrevious, btnNext)
            } else {
                dialog.dismiss()
            }
        }

        btnPrevious.setOnClickListener {
            if (currentTutorialStep > 0) {
                currentTutorialStep--
                updateTutorialStep(currentTutorialStep, tutorialImage, tutorialText, btnPrevious, btnNext)
            }
        }

        btnSkip.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateTutorialStep(
        step: Int,
        imageView: ImageView,
        textView: TextView,
        btnPrevious: Button,
        btnNext: Button
    ) {
        val currentStep = tutorialSteps[step]
        imageView.setImageResource(currentStep.imageRes)
        textView.text = currentStep.text

        btnPrevious.visibility = if (step > 0) View.VISIBLE else View.GONE
        btnNext.text = if (step == tutorialSteps.size - 1) "Cerrar" else "Siguiente"
    }

    data class TutorialStep(val imageRes: Int, val text: String)
}