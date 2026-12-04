package com.mobilpro.layaranak

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var heroStatusTitle: TextView
    private lateinit var toggleDescText: TextView
    private lateinit var startStopButton: MaterialButton
    private lateinit var thresholdSlider: Slider
    private lateinit var thresholdValue: TextView
    private lateinit var distanceZoneLabel: TextView
    private lateinit var permCameraIcon: ImageView
    private lateinit var permOverlayIcon: ImageView
    private lateinit var permNotifIcon: ImageView
    private lateinit var bottomNavigation: BottomNavigationView

    private var isParentAuthenticated = false
    private var isDialogShowing = false
    private var previousThresholdValue = PrefsManager.DEFAULT_THRESHOLD.toFloat()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startEyeGuard()
        } else {
            Toast.makeText(
                this,
                "Izin kamera dibutuhkan untuk perlindungan mata",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        heroStatusTitle = findViewById(R.id.heroStatusTitle)
        toggleDescText = findViewById(R.id.toggleDescText)
        startStopButton = findViewById(R.id.startStopButton)
        thresholdSlider = findViewById(R.id.thresholdSlider)
        thresholdValue = findViewById(R.id.thresholdValue)
        distanceZoneLabel = findViewById(R.id.distanceZoneLabel)
        permCameraIcon = findViewById(R.id.permCameraIcon)
        permOverlayIcon = findViewById(R.id.permOverlayIcon)
        permNotifIcon = findViewById(R.id.permNotifIcon)
        bottomNavigation = findViewById(R.id.bottomNavigation)

        previousThresholdValue = PrefsManager.getThreshold(this).toFloat()
        thresholdSlider.value = previousThresholdValue
        updateThresholdLabel(previousThresholdValue)

        thresholdSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                updateThresholdLabel(value)
            }
        }

        thresholdSlider.addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: Slider) {
                previousThresholdValue = PrefsManager.getThreshold(this@MainActivity).toFloat()
            }

            override fun onStopTrackingTouch(slider: Slider) {
                if (PrefsManager.isServiceActive(this@MainActivity) && !isParentAuthenticated) {
                    requestPin(
                        title = "Ubah Batas Jarak",
                        onValid = {
                            isParentAuthenticated = true
                            PrefsManager.setThreshold(this@MainActivity, slider.value.toInt())
                            refreshStatus()
                        },
                        onCancel = {
                            slider.value = previousThresholdValue
                            updateThresholdLabel(previousThresholdValue)
                        }
                    )
                } else {
                    PrefsManager.setThreshold(this@MainActivity, slider.value.toInt())
                }
            }
        })

        findViewById<Button>(R.id.btnDistMinus).setOnClickListener {
            val next = (thresholdSlider.value - 5f).coerceAtLeast(20f)
            applyDistanceChange(next)
        }
        findViewById<Button>(R.id.btnDistPlus).setOnClickListener {
            val next = (thresholdSlider.value + 5f).coerceAtMost(60f)
            applyDistanceChange(next)
        }
        findViewById<Button>(R.id.preset30Button).setOnClickListener { applyDistanceChange(30f) }
        findViewById<Button>(R.id.preset35Button).setOnClickListener { applyDistanceChange(35f) }
        findViewById<Button>(R.id.preset40Button).setOnClickListener { applyDistanceChange(40f) }

        startStopButton.setOnClickListener {
            if (PrefsManager.isServiceActive(this)) {
                if (isParentAuthenticated) {
                    stopEyeGuard()
                } else {
                    requestPin("Matikan Perlindungan", onValid = {
                        isParentAuthenticated = true
                        stopEyeGuard()
                    })
                }
            } else {
                checkPermissionsAndStart()
            }
        }

        findViewById<Button>(R.id.changePinButton).setOnClickListener {
            showChangePinDialog()
        }

        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_guide -> {
                    val intent = Intent(this, OnboardingActivity::class.java)
                    intent.putExtra(OnboardingActivity.EXTRA_FORCE_SHOW, true)
                    startActivity(intent)
                    false
                }
                R.id.nav_account -> {
                    val isLoggedIn = FirebaseApp.getApps(this).isNotEmpty() &&
                        FirebaseAuth.getInstance().currentUser != null
                    if (isLoggedIn) {
                        if (isParentAuthenticated) {
                            performLogout()
                        } else {
                            requestPin("Keluar Akun", onValid = {
                                isParentAuthenticated = true
                                performLogout()
                            })
                        }
                    } else {
                        startActivity(Intent(this, LoginActivity::class.java))
                    }
                    false
                }
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Kunci kembali sesi orang tua setiap kali halaman dibuka/kembali aktif
        isParentAuthenticated = false
        refreshStatus()
    }

    private fun applyDistanceChange(newValue: Float) {
        if (PrefsManager.isServiceActive(this) && !isParentAuthenticated) {
            requestPin("Ubah Batas Jarak", onValid = {
                isParentAuthenticated = true
                thresholdSlider.value = newValue
                updateThresholdLabel(newValue)
                PrefsManager.setThreshold(this, newValue.toInt())
                refreshStatus()
            })
        } else {
            thresholdSlider.value = newValue
            updateThresholdLabel(newValue)
            PrefsManager.setThreshold(this, newValue.toInt())
        }
    }

    private fun refreshStatus() {
        val active = PrefsManager.isServiceActive(this)
        statusText.text = when {
            active && isParentAuthenticated -> "Aktif (Orang Tua)"
            active -> "Aktif"
            else -> "Nonaktif"
        }
        statusText.setTextColor(
            ContextCompat.getColor(
                this,
                if (active) R.color.status_active else R.color.status_inactive
            )
        )
        statusText.setBackgroundColor(
            ContextCompat.getColor(
                this,
                if (active) R.color.status_active_bg else R.color.status_inactive_bg
            )
        )
        heroStatusTitle.text = if (active) "Perlindungan Mata Aktif" else "Perlindungan Nonaktif"
        toggleDescText.text = if (active) {
            "Sensor jarak aktif memantau posisi mata saat ponsel digunakan."
        } else {
            "Aktifkan untuk memantau jarak mata anak secara otomatis."
        }
        startStopButton.text = if (active) "Hentikan Perlindungan" else "Aktifkan Perlindungan"
        startStopButton.setIconResource(if (active) R.drawable.ic_stop else R.drawable.ic_play)

        val camOk = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        val overlayOk = Settings.canDrawOverlays(this)
        val notifOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        permCameraIcon.setImageResource(if (camOk) R.drawable.ic_check_circle else R.drawable.ic_error_outline)
        permOverlayIcon.setImageResource(if (overlayOk) R.drawable.ic_check_circle else R.drawable.ic_error_outline)
        permNotifIcon.setImageResource(if (notifOk) R.drawable.ic_check_circle else R.drawable.ic_error_outline)

        val isLoggedIn = FirebaseApp.getApps(this).isNotEmpty() &&
            FirebaseAuth.getInstance().currentUser != null
        bottomNavigation.menu.findItem(R.id.nav_account)?.apply {
            title = if (isLoggedIn) "Keluar" else "Akun"
            setIcon(if (isLoggedIn) R.drawable.ic_logout else R.drawable.ic_account_circle)
        }
        bottomNavigation.selectedItemId = R.id.nav_home
    }

    private fun updateThresholdLabel(value: Float) {
        val pct = value.toInt()
        thresholdValue.text = "$pct%"
        distanceZoneLabel.text = when {
            pct < 30 -> "Proteksi Ekstra"
            pct <= 40 -> "Rekomendasi Ideal"
            else -> "Jarak Minimal"
        }
    }

    private fun checkPermissionsAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Izinkan tampilan di atas aplikasi lain",
                Toast.LENGTH_LONG
            ).show()
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            return
        }

        startEyeGuard()
    }

    private fun startEyeGuard() {
        EyeGuardService.start(this)
        PrefsManager.setServiceActive(this, true)
        refreshStatus()
        Toast.makeText(this, "Perlindungan mata diaktifkan", Toast.LENGTH_SHORT).show()
    }

    private fun stopEyeGuard() {
        EyeGuardService.stop(this)
        PrefsManager.setServiceActive(this, false)
        refreshStatus()
        Toast.makeText(this, "Perlindungan mata dimatikan", Toast.LENGTH_SHORT).show()
    }

    private fun requestPin(
        title: String,
        onValid: () -> Unit,
        onCancel: (() -> Unit)? = null
    ) {
        if (isDialogShowing) return
        isDialogShowing = true

        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "PIN"
        }

        var authenticated = false
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage("Masukkan PIN orang tua untuk melanjutkan")
            .setView(input)
            .setPositiveButton("OK", null)
            .setNegativeButton("Batal", null)
            .setNeutralButton("Lupa PIN?", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (input.text.toString() == PrefsManager.getPin(this)) {
                    authenticated = true
                    dialog.dismiss()
                    onValid()
                } else {
                    input.error = "PIN salah"
                }
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                dialog.dismiss()
                showForgotPinDialog()
            }
        }

        dialog.setOnDismissListener {
            isDialogShowing = false
            if (!authenticated) {
                onCancel?.invoke()
            }
        }

        dialog.show()
    }

    private fun showChangePinDialog() {
        if (isParentAuthenticated) {
            showNewPinDialog()
        } else {
            requestPin("Ubah PIN", onValid = {
                isParentAuthenticated = true
                refreshStatus()
                showNewPinDialog()
            })
        }
    }

    private fun showNewPinDialog() {
        val newPinInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "PIN baru (4-6 angka)"
        }
        AlertDialog.Builder(this)
            .setTitle("PIN Baru")
            .setView(newPinInput)
            .setPositiveButton("Simpan") { _, _ ->
                val pin = newPinInput.text.toString()
                if (pin.length in 4..6) {
                    PrefsManager.setPin(this, pin)
                    Toast.makeText(this, "PIN berhasil diubah", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "PIN harus 4-6 angka", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showForgotPinDialog() {
        if (FirebaseApp.getApps(this).isEmpty()) {
            Toast.makeText(this, "Mode Demo: Reset PIN tanpa Firebase", Toast.LENGTH_SHORT).show()
            isParentAuthenticated = true
            refreshStatus()
            showNewPinDialog()
            return
        }
        val user = FirebaseAuth.getInstance().currentUser
        val email = user?.email
        if (user == null || email.isNullOrEmpty()) {
            Toast.makeText(this, "Akun tidak ditemukan. Silakan login ulang.", Toast.LENGTH_LONG).show()
            return
        }

        val passwordInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            hint = "Password akun ($email)"
        }

        AlertDialog.Builder(this)
            .setTitle("Reset PIN Orang Tua")
            .setMessage("Masukkan password akun Firebase Anda untuk mengatur ulang PIN.")
            .setView(passwordInput)
            .setPositiveButton("Verifikasi") { _, _ ->
                val password = passwordInput.text.toString()
                if (password.isEmpty()) {
                    Toast.makeText(this, "Password tidak boleh kosong", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val credential = EmailAuthProvider.getCredential(email, password)
                user.reauthenticate(credential)
                    .addOnSuccessListener {
                        isParentAuthenticated = true
                        refreshStatus()
                        showNewPinDialog()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Password salah atau gagal verifikasi.", Toast.LENGTH_LONG).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun performLogout() {
        if (PrefsManager.isServiceActive(this)) {
            EyeGuardService.stop(this)
            PrefsManager.setServiceActive(this, false)
        }
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            FirebaseAuth.getInstance().signOut()
        }
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
