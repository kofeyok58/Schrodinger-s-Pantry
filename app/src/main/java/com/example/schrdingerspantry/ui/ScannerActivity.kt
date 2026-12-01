package com.example.schrdingerspantry.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.schrdingerspantry.R
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScannerActivity : AppCompatActivity() {
    companion object {
        // Код запроса разрешения на камеру
        private const val CAMERA_PERMISSION_REQUEST_CODE = 10
    }

    private lateinit var cameraExecutor: ExecutorService
    private lateinit var viewFinder: PreviewView

    // Флаг: если true — код уже найден, новые кадры игнорируем
    private var isScanned = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scanner)

        viewFinder = findViewById(R.id.viewFinder)
        viewFinder.implementationMode = PreviewView.ImplementationMode.COMPATIBLE

        cameraExecutor = Executors.newSingleThreadExecutor()

        // Кнопка закрытия сканера
        findViewById<ImageView>(R.id.btnCloseScanner).setOnClickListener {
            finish()
        }

        // Запрос разрешения на камеру
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION_REQUEST_CODE)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Разрешение получено — запускаем камеру
                startCamera()
            } else {
                Toast.makeText(this, "Без камеры сканер не работает", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            // Настройка превью — то, что видим на экране
            val preview =
                Preview.Builder().build().also {
                    it.setSurfaceProvider(viewFinder.surfaceProvider)
                }

            // Настройка анализа изображения для распознавания штрихкодов
            val imageAnalysis =
                ImageAnalysis
                    .Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                processImageProxy(imageProxy)
            }

            // Используем заднюю камеру
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis)
            } catch (exc: Exception) {
                Log.e("Scanner", "Use case binding failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    // Разбор кадра и поиск штрихкода
    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        // 1. Если код уже найден — просто закрываем кадр, ничего не сканируем
        if (isScanned) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

            // Сканер настроен на товарные штрихкоды: EAN-13, EAN-8, UPC-A, UPC-E
            val options =
                BarcodeScannerOptions
                    .Builder()
                    .setBarcodeFormats(
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E,
                    ).build()

            val scanner = BarcodeScanning.getClient(options)

            scanner
                .process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        val rawValue = barcode.rawValue
                        if (rawValue != null && !isScanned) {
                            // 2. Ставим флаг-«замок»: остальные кадры будут проигнорированы
                            isScanned = true

                            Log.d("Scanner", "Найден код: $rawValue")

                            runOnUiThread {
                                Toast.makeText(this, "Код: $rawValue", Toast.LENGTH_SHORT).show()

                                val resultIntent = Intent()
                                resultIntent.putExtra("barcode", rawValue)
                                setResult(RESULT_OK, resultIntent)
                                finish()
                            }
                        }
                    }
                }.addOnCompleteListener {
                    // Кадр обработан — освобождаем буфер
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Освобождаем поток анализа кадров
        cameraExecutor.shutdown()
    }
}
