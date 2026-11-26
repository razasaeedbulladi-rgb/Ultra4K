
package com.ultra4k.converter

import android.os.Bundle
import android.net.Uri
import android.content.ContentValues
import android.provider.MediaStore
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.media3.common.MediaItem
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Presentation
import androidx.media3.transformer.Transformer
import java.io.File
import java.io.FileInputStream

class MainActivity : ComponentActivity() {

    private var selectedUri: Uri? = null
    private lateinit var status: TextView
    private lateinit var resolution: Spinner
    private lateinit var convertButton: Button

    private val videoPicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                selectedUri = uri
                status.text = "Video selected successfully"
                convertButton.isEnabled = true
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        val heading = TextView(this).apply {
            text = "Ultra4K"
            textSize = 30f
        }

        status = TextView(this).apply {
            text = "Select a video to begin"
            textSize = 16f
        }

        val selectButton = Button(this).apply {
            text = "Select Video"
            setOnClickListener { videoPicker.launch("video/*") }
        }

        resolution = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("1080p", "1440p", "4K UHD")
            )
        }

        convertButton = Button(this).apply {
            text = "Convert & Save"
            isEnabled = false
            setOnClickListener { convertVideo() }
        }

        layout.addView(heading)
        layout.addView(status)
        layout.addView(selectButton)
        layout.addView(resolution)
        layout.addView(convertButton)

        setContentView(layout)
    }

    private fun convertVideo() {
        val uri = selectedUri ?: return

        val height = when (resolution.selectedItemPosition) {
            0 -> 1080
            1 -> 1440
            else -> 2160
        }

        status.text = "Converting video..."
        convertButton.isEnabled = false

        val outputFile = File(cacheDir, "Ultra4K_${System.currentTimeMillis()}.mp4")

        val presentation = Presentation.createForHeight(
            height,
            Presentation.LAYOUT_FIT
        )

        val editedItem = EditedMediaItem.Builder(MediaItem.fromUri(uri))
            .setEffects(Effects(emptyList(), listOf(presentation)))
            .build()

        val transformer = Transformer.Builder(this)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(
                    composition: androidx.media3.transformer.Composition,
                    exportResult: ExportResult
                ) {
                    try {
                        saveVideo(outputFile)
                        status.text = "Video saved successfully!"
                    } catch (e: Exception) {
                        status.text = "Save failed: ${e.message}"
                    }
                    convertButton.isEnabled = true
                }

                override fun onError(
                    composition: androidx.media3.transformer.Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    status.text = "Conversion failed: ${exportException.message}"
                    convertButton.isEnabled = true
                }
            })
            .build()

        transformer.start(editedItem, outputFile.absolutePath)
    }

    private fun saveVideo(file: File) {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Ultra4K")
        }

        val uri = contentResolver.insert(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: throw Exception("Could not create video")

        contentResolver.openOutputStream(uri)?.use { output ->
            FileInputStream(file).use { input -> input.copyTo(output) }
        } ?: throw Exception("Could not save video")
    }
}
