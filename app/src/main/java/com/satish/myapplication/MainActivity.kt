package com.satish.myapplication

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanIntentResult
import com.journeyapps.barcodescanner.ScanOptions

class MainActivity : AppCompatActivity() {

    private lateinit var btnGenerate: Button
    private lateinit var btnScan: Button
    private lateinit var tvScanResult: TextView
    private lateinit var btnCopyResult: ImageView

    // Register the launcher for the QR scanner
    private val barcodeLauncher = registerForActivityResult(ScanContract()) { result: ScanIntentResult ->
        if (result.contents == null) {
            Toast.makeText(this, "Cancelled", Toast.LENGTH_LONG).show()
        } else {
            tvScanResult.text = result.contents
            tvScanResult.setTypeface(null, Typeface.NORMAL)
            btnCopyResult.visibility = View.VISIBLE
            Toast.makeText(this, "Scanned: ${result.contents}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize views
        btnGenerate = findViewById(R.id.btnGenerate)
        btnScan = findViewById(R.id.btnScan)
        tvScanResult = findViewById(R.id.tvScanResult)
        btnCopyResult = findViewById(R.id.btnCopyResult)

        // Set up Navigate to Generate screen button
        btnGenerate.setOnClickListener {
            val intent = Intent(this, GenerateQrActivity::class.java)
            startActivity(intent)
        }

        // Set up Scan button
        btnScan.setOnClickListener {
            startScanning()
        }

        // Set up Copy button
        btnCopyResult.setOnClickListener {
            val resultText = tvScanResult.text.toString()
            if (resultText.isNotEmpty() && resultText != "Scan result will appear here") {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Scanned Result", resultText)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "Scanned text copied to clipboard", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startScanning() {
        val options = ScanOptions()
        options.setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES) // Supports all barcodes + QR
        options.setPrompt("") // Handled by our custom layout
        options.setCameraId(0) // Use standard device camera
        options.setBeepEnabled(true)
        options.setBarcodeImageEnabled(true)
        options.setOrientationLocked(true) // Lock orientation to keep scanner in portrait mode
        options.setCaptureActivity(CustomScannerActivity::class.java) // Launch our custom scanner
        barcodeLauncher.launch(options)
    }
}