package com.satish.myapplication

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import java.io.File
import java.io.FileOutputStream

class GenerateQrActivity : AppCompatActivity() {

    private lateinit var etInput: EditText
    private lateinit var btnGenerate: Button
    private lateinit var ivQrCode: ImageView
    private lateinit var llPlaceholder: LinearLayout
    private lateinit var btnBack: ImageView
    private lateinit var llActions: LinearLayout
    private lateinit var btnDownload: Button
    private lateinit var btnShare: Button

    private var generatedBitmap: Bitmap? = null

    // Register permission launcher for legacy storage permission
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            saveGeneratedQr()
        } else {
            Toast.makeText(this, "Storage permission is required to save the image", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_generate_qr)

        // Initialize views
        etInput = findViewById(R.id.etInput)
        btnGenerate = findViewById(R.id.btnGenerate)
        ivQrCode = findViewById(R.id.ivQrCode)
        llPlaceholder = findViewById(R.id.llPlaceholder)
        btnBack = findViewById(R.id.btnBack)
        llActions = findViewById(R.id.llActions)
        btnDownload = findViewById(R.id.btnDownload)
        btnShare = findViewById(R.id.btnShare)

        // Set up Back navigation
        btnBack.setOnClickListener {
            finish()
        }

        // Set up Generate button
        btnGenerate.setOnClickListener {
            val text = etInput.text.toString().trim()
            if (text.isNotEmpty()) {
                generateQrCode(text)
            } else {
                Toast.makeText(this, "Please enter some text", Toast.LENGTH_SHORT).show()
            }
        }

        // Set up Download button
        btnDownload.setOnClickListener {
            saveGeneratedQr()
        }

        // Set up Share button
        btnShare.setOnClickListener {
            generatedBitmap?.let { bitmap ->
                shareQrCode(bitmap)
            }
        }
    }

    private fun generateQrCode(text: String) {
        try {
            val barcodeEncoder = BarcodeEncoder()
            val bitmap: Bitmap = barcodeEncoder.encodeBitmap(text, BarcodeFormat.QR_CODE, 500, 500)
            generatedBitmap = bitmap
            
            // Swap placeholder with generated QR code
            llPlaceholder.visibility = View.GONE
            ivQrCode.visibility = View.VISIBLE
            ivQrCode.setImageBitmap(bitmap)

            // Show actions container
            llActions.visibility = View.VISIBLE
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error generating QR code", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveGeneratedQr() {
        val bitmap = generatedBitmap ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveBitmapToGallery(bitmap)
        } else {
            val writePermission = Manifest.permission.WRITE_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(this, writePermission) == PackageManager.PERMISSION_GRANTED) {
                saveBitmapToGallery(bitmap)
            } else {
                requestPermissionLauncher.launch(writePermission)
            }
        }
    }

    private fun saveBitmapToGallery(bitmap: Bitmap) {
        try {
            val fileName = "QRCode_${System.currentTimeMillis()}"
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/QRToolkit")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

            if (uri != null) {
                val outputStream = resolver.openOutputStream(uri)
                if (outputStream != null) {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                    outputStream.close()
                    
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        contentValues.clear()
                        contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, contentValues, null, null)
                    }
                    
                    Toast.makeText(this, "QR Code saved to Gallery successfully", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Failed to save QR Code", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Failed to save QR Code", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error saving QR Code: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareQrCode(bitmap: Bitmap) {
        try {
            val cachePath = File(cacheDir, "shared_images")
            cachePath.mkdirs()
            val stream = FileOutputStream("$cachePath/qr_code.png")
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            val imageFile = File(cachePath, "qr_code.png")
            val contentUri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                imageFile
            )

            if (contentUri != null) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "Share QR Code"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error sharing QR code: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
