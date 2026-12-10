package com.diengcyber.layaranak

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.hypot

class EyeGuardService : LifecycleService() {

    companion object {
        private const val CHANNEL_ID = "jaga_anak_eye_guard"
        private const val NOTIFICATION_ID = 1001
        private const val ANALYSIS_INTERVAL_MS = 1000L
        private const val CONSECUTIVE_DETECTIONS_REQUIRED = 2

        fun start(context: Context) {
            val intent = Intent(context, EyeGuardService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, EyeGuardService::class.java))
        }
    }

    private lateinit var overlayManager: WarningOverlayManager
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var faceDetector: FaceDetector
    private var cameraProvider: ProcessCameraProvider? = null

    private var lastAnalyzedTimestamp = 0L
    private var consecutiveTooCloseCount = 0

    override fun onCreate() {
        super.onCreate()
        overlayManager = WarningOverlayManager(this)
        cameraExecutor = Executors.newSingleThreadExecutor()

        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .build()
        faceDetector = FaceDetection.getClient(options)

        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        PrefsManager.setServiceActive(this, true)
        startCameraAnalysis()
    }

    private fun startCameraAnalysis() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            cameraProvider = providerFuture.get()
            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        processImageProxy(imageProxy)
                    }
                }

            try {
                cameraProvider?.unbindAll()
                cameraProvider?.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    imageAnalysis
                )
            } catch (_: Exception) {
                stopSelf()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        val now = System.currentTimeMillis()
        // Throttle: hanya proses 1 frame tiap 1000ms agar CPU dan baterai tetap hemat
        if (now - lastAnalyzedTimestamp < ANALYSIS_INTERVAL_MS) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        lastAnalyzedTimestamp = now
        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        // Lebar frame efektif mengikuti rotasi kamera
        val frameWidth = if (rotationDegrees == 90 || rotationDegrees == 270) {
            imageProxy.height
        } else {
            imageProxy.width
        }.coerceAtLeast(1)

        val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)

        faceDetector.process(inputImage)
            .addOnSuccessListener { faces ->
                evaluateFaces(faces, frameWidth)
            }
            .addOnCompleteListener {
                // Wajib tutup ImageProxy setelah selesai agar tidak terjadi memory leak / freeze
                imageProxy.close()
            }
    }

    private fun evaluateFaces(faces: List<Face>, frameWidth: Int) {
        if (faces.isEmpty()) {
            consecutiveTooCloseCount = 0
            overlayManager.hide()
            return
        }

        // Ambil wajah terbesar (paling dekat dengan layar)
        val primaryFace = faces.maxByOrNull { it.boundingBox.width() } ?: return
        val thresholdPercent = PrefsManager.getThreshold(this)

        // Hitung jarak Euclidean antara mata kiri dan mata kanan jika kedua landmark terdeteksi.
        // Jarak antarmata ~40% dari lebar wajah, jadi kita skalakan (* 2.5f) agar setara dengan
        // persentase lebar wajah terhadap lebar frame (independen terhadap resolusi kamera).
        // Jika landmark mata tidak lengkap, fallback ke rasio lebar bounding box wajah.
        val leftEye = primaryFace.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = primaryFace.getLandmark(FaceLandmark.RIGHT_EYE)?.position

        val faceSizePercent = if (leftEye != null && rightEye != null) {
            val eyeDistancePx = hypot(
                (rightEye.x - leftEye.x).toDouble(),
                (rightEye.y - leftEye.y).toDouble()
            ).toFloat()
            ((eyeDistancePx * 2.5f) / frameWidth) * 100f
        } else {
            (primaryFace.boundingBox.width().toFloat() / frameWidth) * 100f
        }

        if (faceSizePercent >= thresholdPercent) {
            consecutiveTooCloseCount++
            // Butuh minimal 2 deteksi berturut-turut untuk menghindari false alarm
            if (consecutiveTooCloseCount >= CONSECUTIVE_DETECTIONS_REQUIRED) {
                overlayManager.show()
            }
        } else {
            consecutiveTooCloseCount = 0
            overlayManager.hide()
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_title))
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        PrefsManager.setServiceActive(this, false)
        overlayManager.release()
        cameraProvider?.unbindAll()
        faceDetector.close()
        cameraExecutor.shutdown()
    }
}
