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
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.ep2.model.PokemonFavorito
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class FavoritesActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var main: ConstraintLayout
    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var auth: FirebaseAuth
    private lateinit var credentialManager: CredentialManager
    private lateinit var gridFavoritos: GridLayout
    private lateinit var tvTituloFavoritos: TextView
    private lateinit var tvEstadoFavoritos: TextView
    private lateinit var dbHelper: DatabaseHelper

    private lateinit var sensorManager: SensorManager
    private var sensorLuz: Sensor? = null
    private var esModoOscuro = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_favorites)

        main = findViewById(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        sensorLuz = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        bottomNavigation = findViewById(R.id.bottomNavigation)
        auth = FirebaseAuth.getInstance()
        credentialManager = CredentialManager.create(this)

        gridFavoritos = findViewById(R.id.gridFavoritos)
        tvTituloFavoritos = findViewById(R.id.tvTituloFavoritos)
        tvEstadoFavoritos = findViewById(R.id.tvEstadoFavoritos)
        dbHelper = DatabaseHelper(this)

        menuNavegacion()
        consultarFavoritos()
        aplicarTema()
    }

    override fun onResume() {
        super.onResume()
        bottomNavigation.selectedItemId = R.id.nav_favoritos
        consultarFavoritos()
        sensorLuz?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    private fun menuNavegacion() {
        bottomNavigation.selectedItemId = R.id.nav_favoritos

        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> {
                    finish()
                    true
                }

                R.id.nav_favoritos -> {
                    true
                }

                R.id.nav_salir -> {
                    cerrarSesionGoogle()
                    true
                }

                else -> false
            }
        }
    }

    private fun cerrarSesionGoogle() {
        auth.signOut()

        lifecycleScope.launch {
            try {
                credentialManager.clearCredentialState(
                    ClearCredentialStateRequest()
                )
            } catch (e: Exception) {
                Toast.makeText(this@FavoritesActivity, "Error al cerrar sesión", Toast.LENGTH_SHORT).show()
            }

            val intent = Intent(this@FavoritesActivity, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }

    private fun mostrarPokemonesFavoritos(favoritos: List<PokemonFavorito>) {
        for (pokemon in favoritos) {
            val vistaPokemon = layoutInflater.inflate(
                R.layout.item_favoritos,
                gridFavoritos,
                false
            )

            val imgAlbum = vistaPokemon.findViewById<ImageView>(R.id.imgFavorito)

            Glide.with(this)
                .load(pokemon.imagenPokemon)
                .centerCrop()
                .into(imgAlbum)

            vistaPokemon.setOnClickListener {
                val intent = Intent(this, DetailsActivity::class.java)

                intent.putExtra("ID_POKEMON", pokemon.idPokemon.toString())
                intent.putExtra("NOMBRE_POKEMON", pokemon.nombrePokemon)
                intent.putExtra("ALTURA_POKEMON", pokemon.alturaPokemon)
                intent.putExtra("PESO_POKEMON", pokemon.pesoPokemon)
                intent.putExtra("IMG_POKEMON", pokemon.imagenPokemon)

                startActivity(intent)
            }

            aplicarTemaATarjeta(vistaPokemon)
            gridFavoritos.addView(vistaPokemon)
        }
    }

    private fun consultarFavoritos() {
        val favoritos = dbHelper.obtenerPokemonesFavoritos()

        gridFavoritos.removeAllViews()

        if (favoritos.isEmpty()) {
            tvEstadoFavoritos.visibility = View.VISIBLE
            tvEstadoFavoritos.text = "No tienes ningun pokemon en Favoritos"
        } else {
            tvEstadoFavoritos.visibility = View.GONE
            mostrarPokemonesFavoritos(favoritos)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            val luz = event.values[0]
            val nuevoModoOscuro = luz < 35

            if (nuevoModoOscuro != esModoOscuro) {
                esModoOscuro = nuevoModoOscuro
                aplicarTema()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun aplicarTema() {
        if (esModoOscuro) {
            main.background?.mutate()?.setColorFilter(
                Color.parseColor("#4A6B58"),
                PorterDuff.Mode.MULTIPLY
            )

            tvTituloFavoritos.setTextColor(Color.WHITE)
            tvEstadoFavoritos.setTextColor(Color.LTGRAY)

            bottomNavigation.setBackgroundColor(Color.parseColor("#8B1A1A"))
            bottomNavigation.itemIconTintList = ColorStateList.valueOf(Color.WHITE)
            bottomNavigation.itemActiveIndicatorColor = ColorStateList.valueOf(Color.parseColor("#33FFFFFF"))
        } else {
            main.background?.mutate()?.clearColorFilter()
            tvTituloFavoritos.setTextColor(Color.BLACK)
            tvEstadoFavoritos.setTextColor(Color.BLACK)

            bottomNavigation.setBackgroundColor(ContextCompat.getColor(this, R.color.redPokemon))
            bottomNavigation.itemIconTintList = ColorStateList.valueOf(Color.BLACK)
            bottomNavigation.itemActiveIndicatorColor = null
        }

        for (i in 0 until gridFavoritos.childCount) {
            aplicarTemaATarjeta(gridFavoritos.getChildAt(i))
        }
    }

    private fun aplicarTemaATarjeta(vistaPokemon: View) {
        val card = vistaPokemon as? CardView
        if (esModoOscuro) {
            card?.setCardBackgroundColor(Color.parseColor("#1E1E1E"))
        } else {
            card?.setCardBackgroundColor(Color.WHITE)
        }
    }
}