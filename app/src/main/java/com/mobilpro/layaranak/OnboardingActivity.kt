package com.mobilpro.layaranak

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.viewpager2.widget.ViewPager2
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

class OnboardingActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_FORCE_SHOW = "extra_force_show"
    }

    private lateinit var viewPager: ViewPager2
    private lateinit var dotsLayout: LinearLayout
    private lateinit var nextButton: Button
    private lateinit var skipButton: Button

    private val slides = listOf(
        OnboardingSlide(
            iconRes = android.R.drawable.ic_menu_view,
            title = "Lindungi Mata Si Kecil",
            description = "Layar Anak membantu menjaga jarak pandang aman saat anak menonton video atau bermain game di ponsel."
        ),
        OnboardingSlide(
            iconRes = android.R.drawable.ic_dialog_alert,
            title = "Peringatan Otomatis Tanpa Marah",
            description = "Saat wajah terlalu dekat ke layar, layar otomatis tertutup pesan ramah hingga posisi ponsel dijauhkan."
        ),
        OnboardingSlide(
            iconRes = android.R.drawable.ic_lock_lock,
            title = "Privasi Terjaga & Kendali Penuh",
            description = "Deteksi kamera diproses langsung di ponsel tanpa merekam atau menyimpan video, serta dikunci dengan PIN Orang Tua."
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val forceShow = intent.getBooleanExtra(EXTRA_FORCE_SHOW, false)
        if (!forceShow) {
            val isLoggedIn = FirebaseApp.getApps(this).isNotEmpty() &&
                FirebaseAuth.getInstance().currentUser != null
            if (isLoggedIn) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
                return
            }
            if (PrefsManager.isOnboardingCompleted(this)) {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                return
            }
        }

        setContentView(R.layout.activity_onboarding)

        viewPager = findViewById(R.id.onboardingViewPager)
        dotsLayout = findViewById(R.id.dotsIndicator)
        nextButton = findViewById(R.id.nextButton)
        skipButton = findViewById(R.id.skipButton)

        viewPager.adapter = OnboardingAdapter(slides)
        setupDots(0)

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                setupDots(position)
                val isLast = position == slides.lastIndex
                nextButton.text = if (isLast) "Mulai Sekarang" else "Lanjut"
                skipButton.visibility = if (isLast) View.INVISIBLE else View.VISIBLE
            }
        })

        skipButton.setOnClickListener { completeOnboarding(forceShow) }
        nextButton.setOnClickListener {
            if (viewPager.currentItem < slides.lastIndex) {
                viewPager.currentItem += 1
            } else {
                completeOnboarding(forceShow)
            }
        }
    }

    private fun setupDots(activeIndex: Int) {
        dotsLayout.removeAllViews()
        for (i in slides.indices) {
            val dot = TextView(this).apply {
                text = "●"
                textSize = 14f
                setPadding(8, 0, 8, 0)
                setTextColor(
                    ContextCompat.getColor(
                        this@OnboardingActivity,
                        if (i == activeIndex) R.color.status_active else android.R.color.darker_gray
                    )
                )
            }
            dotsLayout.addView(dot)
        }
    }

    private fun completeOnboarding(forceShow: Boolean) {
        PrefsManager.setOnboardingCompleted(this, true)
        if (!forceShow) {
            startActivity(Intent(this, LoginActivity::class.java))
        }
        finish()
    }
}
