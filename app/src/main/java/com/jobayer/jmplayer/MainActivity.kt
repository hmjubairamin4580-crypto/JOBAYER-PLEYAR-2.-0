package com.jobayer.jmplayer

import androidx.activity.ComponentActivity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.graphics.Typeface
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private val bg = Color.rgb(9, 14, 27)
    private val panel = Color.rgb(20, 30, 49)
    private val cyan = Color.rgb(20, 211, 226)
    private val pink = Color.rgb(239, 77, 166)
    private var selectedUri: Uri? = null
    private var selectedName = "No media selected"
    private var isVideo = false
    private lateinit var mediaTitleView: TextView

    private val picker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            selectedUri = uri
            isVideo = contentResolver.getType(uri)?.startsWith("video/") == true
            selectedName = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected media"
            mediaTitleView.text = selectedName
            startPlayer(uri, isVideo)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 28, 20, 24)
            setBackgroundColor(bg)
        }
        val title = TextView(this).apply {
            text = "ᴊᴏʙꫝʏᴇʀ ᴩʟᴇʏᴀʀ"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(pink)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 10, 0, 26)
        }
        root.addView(title)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(panel)
        }
        val label = TextView(this).apply {
            text = selectedName
            textSize = 17f
            setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 18)
        }
        mediaTitleView = label
        card.addView(label)
        card.addView(makeButton("🎬  SELECT VIDEO", cyan) {
            picker.launch(arrayOf("video/*"))
        })
        card.addView(makeButton("♫  SELECT AUDIO", pink) {
            picker.launch(arrayOf("audio/*"))
        })
        card.addView(makeButton("▶  PLAY / RESUME", cyan) {
            selectedUri?.let { startPlayer(it, isVideo) }
                ?: toast("আগে ভিডিও বা অডিও নির্বাচন করো")
        })
        card.addView(makeButton("Ⅱ  PAUSE", pink) {
            sendServiceAction(FloatingPlayerService.ACTION_PAUSE)
        })
        card.addView(makeButton("▣  FLOATING PANEL চালু", cyan) {
            openFloating()
        })
        card.addView(makeButton("⬇  SAVE / EXPORT ORIGINAL FILE", pink) {
            selectedUri?.let { savePicker.launch(selectedName) }
                ?: toast("আগে একটি ফাইল নির্বাচন করো")
        })
        root.addView(card)
        val note = TextView(this).apply {
            text = "Floating panel-এর জন্য Android Settings থেকে 'Display over other apps' অনুমতি দিতে হবে।"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(4, 18, 4, 8)
        }
        root.addView(note)
        setContentView(root)
    }

    private val savePicker = registerForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { destination ->
        val source = selectedUri
        if (destination != null && source != null) {
            try {
                contentResolver.openInputStream(source).use { input ->
                    contentResolver.openOutputStream(destination).use { output ->
                        requireNotNull(input).copyTo(requireNotNull(output))
                    }
                }
                toast("ফাইল Save হয়েছে")
            } catch (e: Exception) {
                toast("Save করা যায়নি: ${e.message}")
            }
        }
    }

    private fun startPlayer(uri: Uri, video: Boolean) {
        val intent = Intent(this, FloatingPlayerService::class.java).apply {
            action = FloatingPlayerService.ACTION_PLAY
            putExtra(FloatingPlayerService.EXTRA_URI, uri.toString())
            putExtra(FloatingPlayerService.EXTRA_VIDEO, video)
            putExtra(FloatingPlayerService.EXTRA_NAME, selectedName)
        }
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent)
        else startService(intent)
        toast("মিডিয়া প্লেয়ার চালু হয়েছে")
    }

    private fun openFloating() {
        if (selectedUri == null) {
            toast("আগে ভিডিও বা অডিও নির্বাচন করো")
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            AlertDialog.Builder(this)
                .setTitle("Floating permission")
                .setMessage("JM Pleyar-কে অন্য অ্যাপের উপর দেখানোর অনুমতি দিতে Settings-এ Allow display over other apps চালু করো।")
                .setPositiveButton("Settings") { _, _ ->
                    startActivity(Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    ))
                }
                .setNegativeButton("Cancel", null)
                .show()
            return
        }
        val intent = Intent(this, FloatingPlayerService::class.java).apply {
            action = FloatingPlayerService.ACTION_SHOW
        }
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent)
        else startService(intent)
    }

    private fun sendServiceAction(action: String) {
        startService(Intent(this, FloatingPlayerService::class.java).setAction(action))
    }

    private fun makeButton(text: String, color: Int, action: () -> Unit): Button {
        return Button(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            setBackgroundColor(color)
            isAllCaps = false
            setOnClickListener { action() }
            val p = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            p.setMargins(0, 7, 0, 7)
            layoutParams = p
        }
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
