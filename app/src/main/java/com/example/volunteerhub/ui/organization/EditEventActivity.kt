package com.example.volunteerhub.ui.organization

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.example.volunteerhub.BuildConfig
import com.example.volunteerhub.databinding.ActivityEditEventBinding
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class EditEventActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditEventBinding
    private val db = FirebaseFirestore.getInstance()

    private var eventId: String = ""
    private var calendar = Calendar.getInstance()

    private var oldPosterUrl: String = ""
    private var oldPdfUrl: String = ""

    private var newPosterUri: Uri? = null
    private var newPdfUri: Uri? = null

    private val pickPoster = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            newPosterUri = it
            binding.ivEditPosterPreview.setImageURI(it)
        }
    }

    private val pickPdf = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            newPdfUri = it
            binding.tvEditPdfName.text = "PDF Baru Terpilih"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditEventBinding.inflate(layoutInflater)
        setContentView(binding.root)

        try {
            val config = mapOf(
                "cloud_name" to BuildConfig.CLOUDINARY_CLOUD_NAME,
                "api_key" to BuildConfig.CLOUDINARY_API_KEY,
                "api_secret" to BuildConfig.CLOUDINARY_API_SECRET
            )
            MediaManager.init(this, config)
        } catch (e: Exception) { }

        eventId = intent.getStringExtra("eventId") ?: ""
        loadEventData()

        binding.inputDate.setOnClickListener { showDatePicker() }
        binding.btnChangePoster.setOnClickListener { pickPoster.launch("image/*") }
        binding.btnChangePdf.setOnClickListener { pickPdf.launch("application/pdf") }
        binding.btnUpdateEvent.setOnClickListener { startUpdateFlow() }
    }

    private fun loadEventData() {
        db.collection("events").document(eventId).get()
            .addOnSuccessListener { doc ->
                if (doc != null) {
                    binding.inputTitle.setText(doc.getString("title"))
                    binding.inputDescription.setText(doc.getString("description"))
                    val locationMap = doc.get("location") as? Map<*, *>
                    binding.inputLocation.setText(locationMap?.get("address") as? String ?: "")

                    doc.getTimestamp("date_start")?.let {
                        calendar.time = it.toDate()
                        binding.inputDate.setText("${calendar.get(Calendar.DAY_OF_MONTH)}/${calendar.get(Calendar.MONTH) + 1}/${calendar.get(Calendar.YEAR)}")
                    }

                    oldPosterUrl = doc.getString("posterUrl") ?: ""
                    oldPdfUrl = doc.getString("documentUrl") ?: ""

                    if (oldPosterUrl.isNotEmpty()) {
                        Glide.with(this).load(oldPosterUrl).into(binding.ivEditPosterPreview)
                    }
                }
            }
    }

    private fun showDatePicker() {
        DatePickerDialog(this, { _, y, m, d ->
            calendar.set(y, m, d)
            binding.inputDate.setText("$d/${m + 1}/$y")
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun startUpdateFlow() {
        val title = binding.inputTitle.text.toString()
        val desc = binding.inputDescription.text.toString()
        val loc = binding.inputLocation.text.toString()

        if (title.isEmpty() || desc.isEmpty() || loc.isEmpty()) {
            Toast.makeText(this, "Semua field teks wajib diisi", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)

        if (newPosterUri != null) {
            uploadAndOverwrite(newPosterUri!!, false, oldPosterUrl) { uploadedPosterUrl ->
                checkPdfBeforeFinalSave(title, desc, loc, uploadedPosterUrl)
            }
        } else {
            checkPdfBeforeFinalSave(title, desc, loc, oldPosterUrl)
        }
    }

    private fun checkPdfBeforeFinalSave(title: String, desc: String, loc: String, posterUrl: String) {
        if (newPdfUri != null) {
            uploadAndOverwrite(newPdfUri!!, true, oldPdfUrl) { uploadedPdfUrl ->
                finalUpdateFirestore(title, desc, loc, posterUrl, uploadedPdfUrl)
            }
        } else {
            finalUpdateFirestore(title, desc, loc, posterUrl, oldPdfUrl)
        }
    }

    // Fungsi untuk mendapatkan Public ID agar bisa melakukan overwrite
    private fun getPublicIdFromUrl(url: String): String? {
        if (url.isEmpty()) return null
        return url.substringAfterLast("/").substringBeforeLast(".")
    }

    private fun uploadAndOverwrite(uri: Uri, isPdf: Boolean, oldUrl: String, onSuccess: (String) -> Unit) {
        // Gunakan Public ID lama jika ada, jika tidak buat ID baru yang unik
        val publicId = getPublicIdFromUrl(oldUrl) ?: "file_${System.currentTimeMillis()}"

        val options = mutableMapOf<String, Any>(
            "public_id" to publicId,
            "overwrite" to true, // Mengizinkan penimpaan file
            "invalidate" to true // Membersihkan cache browser/CDN
        )

        if (isPdf) {
            options["resource_type"] = "raw"
            // Memastikan file di server tetap memiliki ekstensi .pdf
            if (!publicId.endsWith(".pdf")) {
                options["public_id"] = "$publicId.pdf"
            }
        }

        MediaManager.get().upload(uri)
            .unsigned("hfvnvttd")
            .options(options)
            .callback(object : UploadCallback {
                override fun onSuccess(requestId: String?, resultData: Map<*, *>) {
                    onSuccess(resultData["secure_url"].toString())
                }
                override fun onError(requestId: String?, error: ErrorInfo?) {
                    runOnUiThread {
                        setLoading(false)
                        Toast.makeText(this@EditEventActivity, "Gagal upload: ${error?.description}", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onStart(requestId: String?) {}
                override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {}
                override fun onReschedule(requestId: String?, error: ErrorInfo?) {}
            }).dispatch()
    }

    private fun finalUpdateFirestore(title: String, desc: String, loc: String, pUrl: String, dUrl: String) {
        val updateData = hashMapOf(
            "title" to title,
            "description" to desc,
            "location" to mapOf("address" to loc),
            "date_start" to Timestamp(calendar.time),
            "posterUrl" to pUrl,
            "documentUrl" to dUrl
        )

        db.collection("events").document(eventId).update(updateData as Map<String, Any>)
            .addOnSuccessListener {
                Toast.makeText(this, "Event Berhasil Diperbarui", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                setLoading(false)
                Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.editProgressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnUpdateEvent.isEnabled = !isLoading
        binding.btnUpdateEvent.text = if (isLoading) "Memproses..." else "PERBARUI EVENT"
    }
}