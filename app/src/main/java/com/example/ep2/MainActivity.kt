package com.example.ep2

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PorterDuff
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.view.animation.Animation
import android.view.animation.RotateAnimation
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabsIntent
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var sensorLuz: Sensor? = null

    companion object {
        private const val CANAL_ID = "canal_general"
        private const val NOTIFICACION_ID = 1
        private const val CODIGO_PERMISO = 100
        private const val CLIENT_ID_X = "ZndMWGpqcjAxekthMGRTZkhyS1U6MTpjaQ"
        private const val REDIRECT_URI_X = "pokeapp://callback"
    }

    private lateinit var main: ConstraintLayout
    private lateinit var etCorreo: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnIngresar: Button
    private lateinit var cardLogin: CardView
    private lateinit var tvCrearCuenta: TextView
    private lateinit var tvCorreo: TextView
    private lateinit var tvPassword: TextView
    private lateinit var tvPokedex: TextView
    private lateinit var tvTitulo: TextView
    private lateinit var dbHelper: DatabaseHelper

    private lateinit var auth: FirebaseAuth
    private lateinit var credentialManager: CredentialManager
    private lateinit var btnGoogle: ImageButton
    private lateinit var btnTwitter: ImageButton
    private var codeVerifierX: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        sensorLuz = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        if (sensorLuz == null) {
            Toast.makeText(this, "No tienes sensor de luz", Toast.LENGTH_SHORT).show()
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

        cardLogin = findViewById(R.id.cardLogin)
        tvCrearCuenta = findViewById(R.id.tvCrearCuenta)
        tvCorreo = findViewById(R.id.tvCorreo)
        tvPassword = findViewById(R.id.tvPassword)
        tvTitulo = findViewById(R.id.tvTitulo)
        tvPokedex = findViewById(R.id.tvPokedex)
        etCorreo = findViewById(R.id.etCorreo)
        etPassword = findViewById(R.id.etPassword)
        btnIngresar = findViewById(R.id.btnIngresar)
        main = findViewById(R.id.main)

        dbHelper = DatabaseHelper(this)

        btnGoogle = findViewById(R.id.btnGoogle)
        btnTwitter = findViewById(R.id.btnTwitter)
        auth = FirebaseAuth.getInstance()
        credentialManager = CredentialManager.create(this)

        btnIngresar.setOnClickListener {
            iniciarSesion()
        }

        btnGoogle.setOnClickListener {
            iniciarSesionGoogle()
        }

        btnTwitter.setOnClickListener {
            iniciarSesionTwitter()
        }

        tvCrearCuenta.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }

        crearCanalNoti()
        procesarIntentX(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        procesarIntentX(intent)
    }

    private fun iniciarSesion() {
        val correo = etCorreo.text.toString().trim()
        val pass = etPassword.text.toString().trim()

        if (correo.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
            return
        }

        val resultado = dbHelper.iniciarSesion(correo, pass)

        if (resultado) {
            Toast.makeText(this, "Bienvenido (˶ˆᗜˆ˵)", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, HomeActivity::class.java)
            startActivity(intent)
            finish()
        } else {
            Toast.makeText(this, "Credenciales incorrectas", Toast.LENGTH_SHORT).show()
        }
    }

    private fun autenticarFirebase(idToken: String) {
        val credencialFirebase = GoogleAuthProvider.getCredential(idToken, null)

        auth.signInWithCredential(credencialFirebase).addOnCompleteListener(this) { inicio ->
            if (inicio.isSuccessful) {
                val usuario = auth.currentUser
                Toast.makeText(this, "Bienvenidos ${usuario?.displayName}", Toast.LENGTH_SHORT).show()
                mostrarNoti("Inicio de sesión con Google")
                val intent = Intent(this, HomeActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "Error Firebase: ${inicio.exception?.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun procesarCredencial(credential: Credential) {
        if (credential is CustomCredential && credential.type ==
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            try {
                val credencialGoogle = GoogleIdTokenCredential.createFrom(credential.data)
                autenticarFirebase(credencialGoogle.idToken)
            } catch (e: GoogleIdTokenParsingException) {
                Toast.makeText(this, "Credencial invalida", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun iniciarSesionGoogle() {
        val inicioGoogle = GetSignInWithGoogleOption.Builder(
            getString(R.string.default_web_client_id)
        ).build()

        val solicitud = GetCredentialRequest.Builder()
            .addCredentialOption(inicioGoogle)
            .build()

        lifecycleScope.launch {
            try {
                val resultado = credentialManager.getCredential(
                    context = this@MainActivity,
                    request = solicitud
                )
                procesarCredencial(resultado.credential)
            } catch (e: GetCredentialException) {
                Toast.makeText(this@MainActivity, "Error Google: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun iniciarSesionTwitter() {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        codeVerifierX = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

        val digest = MessageDigest.getInstance("SHA-256").digest(codeVerifierX.toByteArray(Charsets.US_ASCII))
        val codeChallenge = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

        val authUri = Uri.parse("https://x.com/i/oauth2/authorize").buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", CLIENT_ID_X)
            .appendQueryParameter("redirect_uri", REDIRECT_URI_X)
            .appendQueryParameter("scope", "tweet.read users.read offline.access")
            .appendQueryParameter("state", "estado_seguro_123")
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .build()

        CustomTabsIntent.Builder().build().launchUrl(this, authUri)
    }

    private fun procesarIntentX(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "pokeapp" && uri.host == "callback") {
            val code = uri.getQueryParameter("code")
            if (code != null) {
                intercambiarCodigoPorToken(code)
            } else {
                Toast.makeText(this, "Autorización de X cancelada", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun intercambiarCodigoPorToken(code: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val url = URL("https://api.x.com/2/oauth2/token")
                val body = "code=${URLEncoder.encode(code, "UTF-8")}" +
                        "&grant_type=authorization_code" +
                        "&client_id=${URLEncoder.encode(CLIENT_ID_X, "UTF-8")}" +
                        "&redirect_uri=${URLEncoder.encode(REDIRECT_URI_X, "UTF-8")}" +
                        "&code_verifier=${URLEncoder.encode(codeVerifierX, "UTF-8")}"

                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    doOutput = true
                    outputStream.write(body.toByteArray(Charsets.UTF_8))
                }

                val responseText = conn.inputStream.bufferedReader().readText()
                val accessToken = JSONObject(responseText).getString("access_token")

                val userConn = (URL("https://api.x.com/2/users/me").openConnection() as HttpURLConnection).apply {
                    setRequestProperty("Authorization", "Bearer $accessToken")
                }
                val userJson = JSONObject(userConn.inputStream.bufferedReader().readText()).getJSONObject("data")
                val nombreX = userJson.getString("name")

                withContext(Dispatchers.Main) {
                    auth.signInAnonymously()
                        .addOnSuccessListener {
                            Toast.makeText(this@MainActivity, "Bienvenido $nombreX", Toast.LENGTH_SHORT).show()
                            mostrarNoti("Inicio de sesión con X")
                            startActivity(Intent(this@MainActivity, HomeActivity::class.java))
                            finish()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this@MainActivity, "Error Firebase: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Error X: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val usuarioActual = auth.currentUser
        if (usuarioActual != null) {
            val intent = Intent(this, HomeActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    private fun crearCanalNoti() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID,
                "Notificaciones generales",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            canal.description = "Canal de envío de notificaciones sobre la BD"
            val adminNotificaciones = getSystemService(NotificationManager::class.java)
            adminNotificaciones.createNotificationChannel(canal)
        }
    }

    private fun mostrarNoti(mensaje: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                CODIGO_PERMISO
            )
            Toast.makeText(this, "Autoriza el envio de notificaciones", Toast.LENGTH_SHORT).show()
            return
        }

        val notificacion = NotificationCompat.Builder(this, CANAL_ID)
            .setSmallIcon(R.drawable.pokefav)
            .setContentTitle("Pokedex")
            .setContentText(mensaje)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat
            .from(this)
            .notify(NOTIFICACION_ID, notificacion)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            val luz = event.values[0]

            if (luz < 35) {
                main.setBackgroundColor(Color.parseColor("#121212"))
                tvPokedex.setTextColor(Color.WHITE)
                tvTitulo.setTextColor(Color.WHITE)
                tvCrearCuenta.setTextColor(Color.WHITE)
                cardLogin.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1E1E1E"))
                tvCorreo.setTextColor(Color.parseColor("#E53935"))
                tvPassword.setTextColor(Color.parseColor("#E53935"))

                etCorreo.background?.mutate()?.setColorFilter(Color.parseColor("#2C2C2C"), PorterDuff.Mode.SRC_IN)
                etCorreo.setTextColor(Color.WHITE)
                etCorreo.setHintTextColor(Color.parseColor("#888888"))

                etPassword.background?.mutate()?.setColorFilter(Color.parseColor("#2C2C2C"), PorterDuff.Mode.SRC_IN)
                etPassword.setTextColor(Color.WHITE)
                etPassword.setHintTextColor(Color.parseColor("#888888"))

                btnIngresar.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#A61C3C"))
            } else {
                main.setBackgroundColor(Color.WHITE)
                tvPokedex.setTextColor(Color.BLACK)
                tvTitulo.setTextColor(Color.BLACK)
                tvCrearCuenta.setTextColor(Color.BLACK)
                cardLogin.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FF0000"))
                tvCorreo.setTextColor(Color.BLACK)
                tvPassword.setTextColor(Color.BLACK)

                etCorreo.background?.mutate()?.clearColorFilter()
                etCorreo.setTextColor(Color.parseColor("#333333"))
                etCorreo.setHintTextColor(Color.parseColor("#A0A0A0"))

                etPassword.background?.mutate()?.clearColorFilter()
                etPassword.setTextColor(Color.parseColor("#333333"))
                etPassword.setHintTextColor(Color.parseColor("#A0A0A0"))

                btnIngresar.backgroundTintList = null
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }

    override fun onResume() {
        super.onResume()
        sensorLuz?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }
}