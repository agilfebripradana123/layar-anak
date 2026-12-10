package com.diengcyber.layaranak

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

class LoginActivity : AppCompatActivity() {

    private var auth: FirebaseAuth? = null
    private lateinit var emailInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var progressBar: ProgressBar
    private lateinit var loginButton: Button
    private lateinit var registerButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = if (FirebaseApp.getApps(this).isNotEmpty()) FirebaseAuth.getInstance() else null
        emailInput = findViewById(R.id.emailInput)
        passwordInput = findViewById(R.id.passwordInput)
        progressBar = findViewById(R.id.loginProgress)
        loginButton = findViewById(R.id.loginButton)
        registerButton = findViewById(R.id.registerButton)

        findViewById<Button>(R.id.aboutAppButton).setOnClickListener {
            val intent = Intent(this, OnboardingActivity::class.java)
            intent.putExtra(OnboardingActivity.EXTRA_FORCE_SHOW, true)
            startActivity(intent)
        }

        loginButton.setOnClickListener {
            val (email, password) = validateInputs() ?: return@setOnClickListener
            val firebaseAuth = auth
            if (firebaseAuth == null) {
                Toast.makeText(this, "Mode Demo: Masuk tanpa Firebase", Toast.LENGTH_SHORT).show()
                goToMain()
                return@setOnClickListener
            }
            setLoading(true)
            firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    setLoading(false)
                    if (task.isSuccessful) {
                        goToMain()
                    } else {
                        showError(mapFirebaseError(task.exception))
                    }
                }
        }

        registerButton.setOnClickListener {
            val (email, password) = validateInputs() ?: return@setOnClickListener
            val firebaseAuth = auth
            if (firebaseAuth == null) {
                Toast.makeText(this, "Mode Demo: Akun demo dibuat", Toast.LENGTH_SHORT).show()
                goToMain()
                return@setOnClickListener
            }
            setLoading(true)
            firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    setLoading(false)
                    if (task.isSuccessful) {
                        Toast.makeText(this, "Akun berhasil dibuat", Toast.LENGTH_SHORT).show()
                        goToMain()
                    } else {
                        showError(mapFirebaseError(task.exception))
                    }
                }
        }

        findViewById<Button>(R.id.forgotPasswordButton).setOnClickListener {
            showForgotPasswordDialog()
        }
    }

    private fun validateInputs(): Pair<String, String>? {
        val email = emailInput.text?.toString()?.trim().orEmpty()
        val password = passwordInput.text?.toString().orEmpty()

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.error = "Masukkan email yang valid"
            return null
        }
        if (password.length < 6) {
            passwordInput.error = "Password minimal 6 karakter"
            return null
        }
        return email to password
    }

    private fun showForgotPasswordDialog() {
        val input = EditText(this).apply {
            hint = "Email terdaftar"
            setText(emailInput.text?.toString()?.trim().orEmpty())
        }
        AlertDialog.Builder(this)
            .setTitle("Reset Password")
            .setMessage("Link reset password akan dikirim ke email Anda.")
            .setView(input)
            .setPositiveButton("Kirim") { _, _ ->
                val email = input.text.toString().trim()
                if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    showError("Masukkan email yang valid")
                    return@setPositiveButton
                }
                val firebaseAuth = auth
                if (firebaseAuth == null) {
                    showError("Mode Demo: Fitur reset password memerlukan google-services.json")
                    return@setPositiveButton
                }
                setLoading(true)
                firebaseAuth.sendPasswordResetEmail(email)
                    .addOnCompleteListener { task ->
                        setLoading(false)
                        if (task.isSuccessful) {
                            Toast.makeText(
                                this,
                                "Email reset password telah dikirim",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            showError(mapFirebaseError(task.exception))
                        }
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun setLoading(loading: Boolean) {
        progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        loginButton.isEnabled = !loading
        registerButton.isEnabled = !loading
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun mapFirebaseError(exception: Exception?): String = when (exception) {
        is FirebaseAuthInvalidUserException -> "Akun dengan email ini tidak ditemukan."
        is FirebaseAuthInvalidCredentialsException -> "Email atau password salah."
        is FirebaseAuthUserCollisionException -> "Email ini sudah terdaftar. Silakan masuk."
        is FirebaseAuthWeakPasswordException -> "Password terlalu lemah (minimal 6 karakter)."
        else -> exception?.localizedMessage ?: "Terjadi kesalahan. Periksa koneksi internet Anda."
    }
}
