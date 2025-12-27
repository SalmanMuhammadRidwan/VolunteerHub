package com.example.volunteerhub.ui.organization

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.volunteerhub.databinding.ActivityAddEventBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.google.firebase.Timestamp
import com.example.volunteerhub.BuildConfig
import java.io.ByteArrayOutputStream
import java.util.*

class AddEventActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEventBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var posterUri: Uri? = null
    private var pdfUri: Uri? = null
    private var calendar = Calendar.getInstance()

    // Launcher untuk pilih Gambar
    private val pickPoster = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            posterUri = uri
            binding.ivPosterPreview.visibility = View.VISIBLE
            binding.ivPosterPreview.setImageURI(uri)
        }
    }

    // Launcher untuk pilih PDF
    private val pickPdf = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pdfUri = uri
            binding.tvPdfName.text = "Dokumen PDF Terpilih"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEventBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inisialisasi Cloudinary (Gunakan kredensial Anda)
        try {
            val config = mapOf(
                "cloud_name" to BuildConfig.CLOUDINARY_CLOUD_NAME,
                "api_key" to BuildConfig.CLOUDINARY_API_KEY,
                "api_secret" to BuildConfig.CLOUDINARY_API_SECRET
            )
            MediaManager.init(this, config)
        } catch (e: Exception) { }

        binding.inputDate.setOnClickListener { showDatePicker() }

        binding.btnPickPoster.setOnClickListener { pickPoster.launch("image/*") }
        binding.btnPickPdf.setOnClickListener { pickPdf.launch("application/pdf") }

        binding.btnSaveEvent.setOnClickListener {
            uploadFilesAndSave()
        }
    }

    private fun showDatePicker() {
        DatePickerDialog(this, { _, year, month, day ->
            calendar.set(year, month, day)
            binding.inputDate.setText("$day/${month + 1}/$year")
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun uploadFilesAndSave() {
        val title = binding.inputTitle.text.toString()
        val desc = binding.inputDescription.text.toString()
        val loc = binding.inputLocation.text.toString()
        val capacity = binding.inputCapacity.text.toString().toIntOrNull()

        if (title.isEmpty() || desc.isEmpty() || loc.isEmpty() || capacity == null || posterUri == null || pdfUri == null) {
            Toast.makeText(this, "Semua field dan file wajib diisi!", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSaveEvent.isEnabled = false
        binding.btnSaveEvent.text = "Mengunggah Poster..."

        showLoading(true)

        // 1. Upload Poster ke Cloudinary (Ganti 'ml_default' dengan Upload Preset Unsigned Anda)
        MediaManager.get().upload(posterUri)
            .unsigned("hfvnvttd")
            .callback(object : UploadCallback {
                override fun onStart(requestId: String?) {}
                override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {}
                override fun onSuccess(requestId: String?, resultData: Map<*, *>) {
                    val posterUrl = resultData["secure_url"].toString()
                    uploadPdf(title, desc, loc, capacity, posterUrl)
                }
                override fun onError(requestId: String?, error: ErrorInfo?) {
                    binding.btnSaveEvent.isEnabled = true
                    binding.btnSaveEvent.text = "SIMPAN EVENT"
                    Toast.makeText(this@AddEventActivity, "Gagal Poster: ${error?.description}", Toast.LENGTH_SHORT).show()
                }
                override fun onReschedule(requestId: String?, error: ErrorInfo?) {}
            }).dispatch()
    }

    private fun uploadPdf(title: String, desc: String, loc: String, cap: Int, pUrl: String) {
        binding.btnSaveEvent.text = "Mengunggah PDF..."

        // 2. Upload PDF ke Cloudinary
        MediaManager.get().upload(pdfUri)
            .unsigned("hfvnvttd")
            .option("resource_type", "raw") // Wajib untuk file non-gambar (PDF)
            .callback(object : UploadCallback {
                override fun onStart(requestId: String?) {}
                override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {}
                override fun onSuccess(requestId: String?, resultData: Map<*, *>) {
                    val pdfUrl = resultData["secure_url"].toString()
                    saveEventToFirestore(title, desc, loc, cap, pUrl, pdfUrl)
                }
                override fun onError(requestId: String?, error: ErrorInfo?) {
                    binding.btnSaveEvent.isEnabled = true
                    binding.btnSaveEvent.text = "SIMPAN EVENT"
                    Toast.makeText(this@AddEventActivity, "Gagal PDF: ${error?.description}", Toast.LENGTH_SHORT).show()
                }
                override fun onReschedule(requestId: String?, error: ErrorInfo?) {}
            }).dispatch()
    }

    private fun saveEventToFirestore(title: String, desc: String, loc: String, cap: Int, pUrl: String, dUrl: String) {
        binding.btnSaveEvent.text = "Menyimpan Data..."

        val event = hashMapOf(
            "title" to title,
            "description" to desc,
            "capacity" to cap,
            "registered_count" to 0,
            "status" to "published",
            "organizerId" to auth.currentUser!!.uid,
            "location" to mapOf("address" to loc),
            "date_start" to Timestamp(calendar.time),
            "posterUrl" to pUrl,
            "documentUrl" to dUrl,
            "created_at" to FieldValue.serverTimestamp()
        )

        db.collection("events").add(event).addOnSuccessListener {
            Toast.makeText(this, "Event berhasil dibuat!", Toast.LENGTH_SHORT).show()
            finish()
        }.addOnFailureListener {
            binding.btnSaveEvent.isEnabled = true
            Toast.makeText(this, "Gagal simpan database: ${it.message}", Toast.LENGTH_SHORT).show()
            showLoading(false)
        }
    }

    private fun showLoading(isLoading: Boolean) {
        if (isLoading) {
            binding.progressBar.visibility = View.VISIBLE
            binding.btnSaveEvent.isEnabled = false
            binding.btnSaveEvent.text = "Sedang Mengunggah..."
        } else {
            binding.progressBar.visibility = View.GONE
            binding.btnSaveEvent.isEnabled = true
            binding.btnSaveEvent.text = "SIMPAN EVENT"
        }
    }
}