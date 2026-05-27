package com.satish.myapplication

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.journeyapps.barcodescanner.CaptureManager
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import java.io.InputStream

class CustomScannerActivity : AppCompatActivity(), DecoratedBarcodeView.TorchListener {

    private lateinit var capture: CaptureManager
    private lateinit var barcodeScannerView: DecoratedBarcodeView
    private lateinit var btnFlashlight: LinearLayout
    private lateinit var ivFlash: ImageView
    private lateinit var tvFlash: TextView
    private lateinit var btnGallery: LinearLayout
    private lateinit var btnBack: ImageView

    private var isTorchOn = false

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scanImageUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_custom_scanner)

        barcodeScannerView = findViewById(R.id.zxing_barcode_scanner)
        btnFlashlight = findViewById(R.id.btnFlashlight)
        ivFlash = findViewById(R.id.ivFlash)
        tvFlash = findViewById(R.id.tvFlash)
        btnGallery = findViewById(R.id.btnGallery)
        btnBack = findViewById(R.id.btnBack)

        // Initialize capture manager
        capture = CaptureManager(this, barcodeScannerView)
        capture.initializeFromIntent(intent, savedInstanceState)
        capture.decode()

        // Flashlight settings
        barcodeScannerView.setTorchListener(this)
        if (!hasFlash()) {
            btnFlashlight.visibility = View.GONE
        } else {
            btnFlashlight.setOnClickListener {
                toggleFlashlight()
            }
        }

        // Gallery picker settings
        btnGallery.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Back action using modern onBackPressedDispatcher
        btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun hasFlash(): Boolean {
        return packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
    }

    private fun toggleFlashlight() {
        if (isTorchOn) {
            barcodeScannerView.setTorchOff()
        } else {
            barcodeScannerView.setTorchOn()
        }
    }

    override fun onTorchOn() {
        isTorchOn = true
        ivFlash.setImageResource(R.drawable.ic_flash_on)
        tvFlash.text = "Flash On"
    }

    override fun onTorchOff() {
        isTorchOn = false
        ivFlash.setImageResource(R.drawable.ic_flash_off)
        tvFlash.text = "Flash Off"
    }

    private fun scanImageUri(uri: Uri) {
        try {
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap != null) {
                val result = decodeBitmap(bitmap)
                if (result != null) {
                    val resultIntent = Intent()
                    resultIntent.putExtra("SCAN_RESULT", result)
                    resultIntent.putExtra("SCAN_RESULT_FORMAT", "QR_CODE")
                    setResult(Activity.RESULT_OK, resultIntent)
                    finish()
                } else {
                    Toast.makeText(this, "No valid barcode or QR code found in this image.", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error scanning image: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun decodeBitmap(bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        return try {
            val reader = MultiFormatReader()
            val result = reader.decode(binaryBitmap)
            result.text
        } catch (e: Exception) {
            null
        }
    }

    override fun onResume() {
        super.onResume()
        capture.onResume()
    }

    override fun onPause() {
        super.onPause()
        capture.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        capture.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        capture.onSaveInstanceState(outState)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        capture.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }
}
