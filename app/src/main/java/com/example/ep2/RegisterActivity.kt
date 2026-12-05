package com.example.ep2

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PorterDuff
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.animation.Animation
import android.view.animation.RotateAnimation
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class RegisterActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var main: ConstraintLayout
    private lateinit var tvTitulo: TextView
    private lateinit var cardLogin: CardView
    private lateinit var layoutContenido: LinearLayout
    private lateinit var etNombre: EditText
    private lateinit var etCorreo: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnRegistrar: Button
    private lateinit var tvIniciarSesion: TextView
    private lateinit var dbHelper: DatabaseHelper

    private lateinit var sensorManager: SensorManager
    private var sensorLuz: Sensor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)

        main = findViewById(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        sensorLuz = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        tvTitulo = findViewById(R.id.tvTitulo)
        cardLogin = findViewById(R.id.cardLogin)
        layoutContenido = findViewById(R.id.layoutContenido)
        etNombre = findViewById(R.id.etNombre)
        etCorreo = findViewById(R.id.etCorreo)
        etPassword = findViewById(R.id.etPass)
        btnRegistrar = findViewById(R.id.btnRegistrar)
        tvIniciarSesion = findViewById(R.id.tvIniciarSesion)

        tvIniciarSesion.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }

        val imgPokebola = findViewById<ImageView>(R.id.imgFondo)

        val animacion = RotateAnimation(
            -15f,
            15f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 1.0f
        ).apply {
            duration = 600
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
        }

        imgPokebola.startAnimation(animacion)

        dbHelper = DatabaseHelper(this)

        btnRegistrar.setOnClickListener {
            registrarUsuario()
        }
    }

    private fun registrarUsuario() {
        val nombre = etNombre.text.toString().trim()
        val correo = etCorreo.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (nombre.isEmpty() || correo.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
            return
        }

        val registro = dbHelper.registrarUsuario(nombre, correo, password)

        if (registro) {
            Toast.makeText(this, "Registro exitoso", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            Toast.makeText(this, "Error al registrar :(", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            val luz = event.values[0]

            if (luz < 35) {
                main.setBackgroundColor(Color.parseColor("#121212"))
                tvTitulo.setTextColor(Color.WHITE)
                tvIniciarSesion.setTextColor(Color.WHITE)
                cardLogin.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1E1E1E"))

                actualizarEtiquetasFormulario(Color.parseColor("#E53935"))

                configurarCampoOscuro(etNombre)
                configurarCampoOscuro(etCorreo)
                configurarCampoOscuro(etPassword)

                btnRegistrar.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#A61C3C"))
            } else {
                main.setBackgroundColor(Color.WHITE)
                tvTitulo.setTextColor(Color.BLACK)
                tvIniciarSesion.setTextColor(Color.BLACK)
                cardLogin.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FF0000"))

                actualizarEtiquetasFormulario(Color.BLACK)

                configurarCampoClaro(etNombre)
                configurarCampoClaro(etCorreo)
                configurarCampoClaro(etPassword)

                btnRegistrar.backgroundTintList = null
            }
        }
    }

    private fun actualizarEtiquetasFormulario(color: Int) {
        for (i in 0 until layoutContenido.childCount) {
            val vista = layoutContenido.getChildAt(i)
            if (vista is TextView && vista !is EditText) {
                vista.setTextColor(color)
            }
        }
    }

    private fun configurarCampoOscuro(campo: EditText) {
        campo.background?.mutate()?.setColorFilter(Color.parseColor("#2C2C2C"), PorterDuff.Mode.SRC_IN)
        campo.setTextColor(Color.WHITE)
        campo.setHintTextColor(Color.parseColor("#888888"))
    }

    private fun configurarCampoClaro(campo: EditText) {
        campo.background?.mutate()?.clearColorFilter()
        campo.setTextColor(Color.parseColor("#333333"))
        campo.setHintTextColor(Color.parseColor("#A0A0A0"))
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onResume() {
        super.onResume()
        sensorLuz?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }
}