package com.diengcyber.layaranak

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var headerStatusPill: LinearLayout
    private lateinit var headerStatusDot: View
    private lateinit var statusText: TextView
    private lateinit var toggleDescText: TextView
    private lateinit var protectionSwitch: MaterialSwitch
    private lateinit var distanceValueText: TextView
    private lateinit var distanceZoneLabel: TextView
    private lateinit var preset30Button: MaterialButton
    private lateinit var preset35Button: MaterialButton
    private lateinit var preset40Button: MaterialButton
    private lateinit var bottomNavigation: BottomNavigationView

    private var isParentAuthenticated = false
    private var isDialogShowing = false
    private var isUpdatingSwitch = false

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
            refreshStatus()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        headerStatusPill = findViewById(R.id.headerStatusPill)
        headerStatusDot = findViewById(R.id.headerStatusDot)
        statusText = findViewById(R.id.statusText)
        toggleDescText = findViewById(R.id.toggleDescText)
        protectionSwitch = findViewById(R.id.protectionSwitch)
        distanceValueText = findViewById(R.id.distanceValueText)
        distanceZoneLabel = findViewById(R.id.distanceZoneLabel)
        preset30Button = findViewById(R.id.preset30Button)
        preset35Button = findViewById(R.id.preset35Button)
        preset40Button = findViewById(R.id.preset40Button)
        bottomNavigation = findViewById(R.id.bottomNavigation)

        updateDistanceUI(PrefsManager.getDistanceCm(this))

        findViewById<MaterialButton>(R.id.btnDistMinus).setOnClickListener {
            val current = PrefsManager.getDistanceCm(this)
            if (current > 25) applyDistanceChange(current - 1)
        }
        findViewById<MaterialButton>(R.id.btnDistPlus).setOnClickListener {
            val current = PrefsManager.getDistanceCm(this)
            if (current < 50) applyDistanceChange(current + 1)
        }
        preset30Button.setOnClickListener { applyDistanceChange(30) }
        preset35Button.setOnClickListener { applyDistanceChange(35) }
        preset40Button.setOnClickListener { applyDistanceChange(40) }

        protectionSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitch) return@setOnCheckedChangeListener
            if (isChecked) {
                checkPermissionsAndStart()
            } else {
                if (isParentAuthenticated) {
                    stopEyeGuard()
                } else {
                    // Kembalikan switch ke ON sementara menunggu verifikasi PIN
                    isUpdatingSwitch = true
                    protectionSwitch.isChecked = true
                    isUpdatingSwitch = false
                    requestPin("Matikan Perlindungan", onValid = {
                        isParentAuthenticated = true
                        stopEyeGuard()
                    })
                }
            }
        }

        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_pin -> {
                    showChangePinDialog()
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

    private fun applyDistanceChange(newCm: Int) {
        if (PrefsManager.isServiceActive(this) && !isParentAuthenticated) {
            requestPin("Ubah Batas Jarak", onValid = {
                isParentAuthenticated = true
                PrefsManager.setDistanceCm(this, newCm)
                updateDistanceUI(newCm)
                refreshStatus()
            })
        } else {
            PrefsManager.setDistanceCm(this, newCm)
            updateDistanceUI(newCm)
        }
    }

    private fun updateDistanceUI(distanceCm: Int) {
        distanceValueText.text = distanceCm.toString()
        distanceZoneLabel.text = when {
            distanceCm < 30 -> "Jarak Minimal"
            distanceCm <= 38 -> "Rekomendasi Ideal"
            else -> "Proteksi Ekstra"
        }
        stylePresetChip(preset30Button, distanceCm == 30)
        stylePresetChip(preset35Button, distanceCm == 35)
        stylePresetChip(preset40Button, distanceCm == 40)
    }

    private fun stylePresetChip(button: MaterialButton, selected: Boolean) {
        val primary = ContextCompat.getColor(this, R.color.light_primary)
        val surfaceLow = ContextCompat.getColor(this, R.color.light_surface_container_low)
        val surfaceLowest = ContextCompat.getColor(this, R.color.light_surface_container_lowest)
        val onSurface = ContextCompat.getColor(this, R.color.light_on_surface)
        val outline = ContextCompat.getColor(this, R.color.light_outline_variant)

        button.backgroundTintList = ColorStateList.valueOf(if (selected) surfaceLow else surfaceLowest)
        button.strokeColor = ColorStateList.valueOf(if (selected) primary else outline)
        button.setTextColor(if (selected) primary else onSurface)
    }

    private fun refreshStatus() {
        val active = PrefsManager.isServiceActive(this)
        isUpdatingSwitch = true
        protectionSwitch.isChecked = active
        isUpdatingSwitch = false

        headerStatusPill.setBackgroundResource(
            if (active) R.drawable.bg_pill_active else R.drawable.bg_pill_inactive
        )
        headerStatusDot.setBackgroundResource(
            if (active) R.drawable.bg_dot_green else R.drawable.bg_dot_gray
        )
        statusText.text = if (active) "Aktif" else "Nonaktif"
        statusText.setTextColor(
            ContextCompat.getColor(
                this,
                if (active) R.color.light_on_secondary_container else R.color.light_on_surface_variant
            )
        )
        toggleDescText.text = if (active) {
            "Sensor jarak aktif memantau posisi mata saat ponsel digunakan."
        } else {
            "Proteksi dijeda sementara. Aktifkan kembali untuk melindungi mata anak."
        }

        val isLoggedIn = FirebaseApp.getApps(this).isNotEmpty() &&
            FirebaseAuth.getInstance().currentUser != null
        bottomNavigation.menu.findItem(R.id.nav_account)?.apply {
            title = if (isLoggedIn) "Keluar" else "Akun"
            setIcon(if (isLoggedIn) R.drawable.ic_logout else R.drawable.ic_account_circle)
        }
        bottomNavigation.selectedItemId = R.id.nav_home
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
            refreshStatus()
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
