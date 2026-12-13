package com.myokooo.ceirinstaller

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050505"))
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }
        root.addView(TextView(this).apply {
            text = "CEIR All in One"
            textSize = 24f
            setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        root.addView(card("1. CEIR Scanner", "Install နှိပ်ပြီး ခွင့်ပြုပါ", "Install") {
            installAsset("scanner.apk")
        })
        root.addView(card("2. Kiwi Browser", "Install နှိပ်ပြီး ခွင့်ပြုပါ", "Install") {
            installAsset("kiwi.apk")
        })
        root.addView(card(
            "3. Extension",
            "Kiwi ပွင့်လာမယ် → ⋮ → Extensions → + (from .zip/.crx/.user.js) ဒီနေရာကိုနှိပ်၍ ext ထည့်ပါ → ceir-extension.zip ရွေး",
            "Kiwi ဖွင့်ပြီး ထည့်မယ်"
        ) { openExtension() })

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun card(title: String, desc: String, btnText: String, onClick: () -> Unit): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#111111"))
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }
        c.addView(TextView(this).apply {
            text = title; textSize = 17f; setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        c.addView(TextView(this).apply {
            text = desc; textSize = 13f; setTextColor(Color.parseColor("#AAAAAA"))
            setPadding(0, dp(6), 0, dp(10))
        })
        c.addView(Button(this).apply {
            text = btnText
            setBackgroundColor(Color.parseColor("#F5C400"))
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            setOnClickListener { onClick() }
        })
        return c
    }

    private fun extractAsset(name: String): File {
        val out = File(cacheDir, name)
        if (!out.exists() || out.length() == 0L) {
            assets.open(name).use { input ->
                out.outputStream().use { input.copyTo(it, 1024 * 1024) }
            }
        }
        return out
    }

    private fun installAsset(name: String) {
        toast("စောင့်ပါ...")
        Thread {
            try {
                val file = extractAsset(name)
                val uri = FileProvider.getUriForFile(
                    this, "com.myokooo.ceirinstaller.fileprovider", file
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runOnUiThread { startActivity(intent) }
            } catch (e: Exception) {
                runOnUiThread { toast("Error: ${e.message}") }
            }
        }.start()
    }

    private fun openExtension() {
        toast("စောင့်ပါ...")
        Thread {
            try {
                val saved = saveZipToDownloads()
                runOnUiThread {
                    toast("ceir-extension.zip → $saved")
                    openKiwiExtensions()
                }
            } catch (e: Exception) {
                runOnUiThread { toast("Error: ${e.message}") }
            }
        }.start()
    }

    private fun saveZipToDownloads(): String {
        val name = "ceir-extension.zip"
        if (Build.VERSION.SDK_INT >= 29) {
            // Remove previous copy so re-tap doesn't create "ceir-extension (1).zip"
            contentResolver.delete(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                "${MediaStore.MediaColumns.DISPLAY_NAME}=?", arrayOf(name)
            )
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
            ) ?: throw IllegalStateException("Downloads insert failed")
            contentResolver.openOutputStream(uri)?.use { out ->
                assets.open(name).use { it.copyTo(out, 1024 * 1024) }
            } ?: throw IllegalStateException("Downloads open failed")
            return "Download folder"
        }
        @Suppress("DEPRECATION")
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        dir.mkdirs()
        val out = File(dir, name)
        assets.open(name).use { input ->
            out.outputStream().use { input.copyTo(it, 1024 * 1024) }
        }
        return out.absolutePath
    }

    private fun openKiwiExtensions() {
        for (url in listOf("chrome://extensions", "kiwi://extensions")) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    setPackage("com.kiwibrowser.browser")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                return
            } catch (e: Exception) { /* try next */ }
        }
        try {
            val launch = packageManager.getLaunchIntentForPackage("com.kiwibrowser.browser")
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launch)
                toast("Kiwi → ⋮ → Extensions → + (from .zip/.crx/.user.js) ဒီနေရာကိုနှိပ်၍ ext ထည့်ပါ")
            } else {
                toast("Kiwi Browser အရင် install လုပ်ပါ")
            }
        } catch (e: Exception) {
            toast("Kiwi Browser အရင် install လုပ်ပါ")
        }
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
