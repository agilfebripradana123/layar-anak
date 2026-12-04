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
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.slider.Slider

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var startStopButton: Button
    private lateinit var thresholdSlider: Slider
    private lateinit var thresholdValue: TextView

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
        startStopButton = findViewById(R.id.startStopButton)
        thresholdSlider = findViewById(R.id.thresholdSlider)
        thresholdValue = findViewById(R.id.thresholdValue)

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
    }

    override fun onResume() {
        super.onResume()
        // Kunci kembali sesi orang tua setiap kali halaman dibuka/kembali aktif
        isParentAuthenticated = false
        refreshStatus()
    }

    private fun refreshStatus() {
        val active = PrefsManager.isServiceActive(this)
        statusText.text = when {
            active && isParentAuthenticated -> "Perlindungan Aktif (Mode Orang Tua Terbuka)"
            active -> "Perlindungan Aktif"
            else -> "Perlindungan Nonaktif"
        }
        statusText.setTextColor(
            ContextCompat.getColor(
                this,
                if (active) R.color.status_active else R.color.status_inactive
            )
        )
        startStopButton.text = if (active) "Matikan Perlindungan" else "Aktifkan Perlindungan"
    }

    private fun updateThresholdLabel(value: Float) {
        thresholdValue.text = "Batas jarak aman: ${value.toInt()}%"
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
        val proceed = {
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

        if (isParentAuthenticated) {
            proceed()
        } else {
            requestPin("Ubah PIN", onValid = {
                isParentAuthenticated = true
                refreshStatus()
                proceed()
            })
        }
    }
}
