package com.oblatum.iconpack.ui.community

import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import com.oblatum.iconpack.R
import dev.jahir.frames.extensions.context.openLink
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal sealed class SaveQrResult {
    data object SavedToGallery : SaveQrResult()
    data class ReadyToShare(val uri: Uri) : SaveQrResult()
    data object Failed : SaveQrResult()
}

internal object OblatumDonateActions {
    private const val WECHAT_PACKAGE = "com.tencent.mm"
    private const val WECHAT_LAUNCHER_UI = "com.tencent.mm.ui.LauncherUI"
    private const val ALIPAY_PACKAGE = "com.eg.android.AlipayGphone"
    private const val ALIPAY_SCAN_URI = "alipays://platformapi/startapp?saId=10000007"

    /**
     * Renders the QR drawable onto an opaque pure-white quiet-zone bitmap and saves it to
     * `Pictures/Oblatum/` (zero permission on API 29+). On API 24–28 (where legacy storage
     * permissions are intentionally stripped), writes into app cache and exposes a FileProvider
     * URI so the caller can invoke the system share/save sheet cleanly.
     */
    suspend fun saveQrDrawable(
        context: Context,
        @DrawableRes qrResId: Int,
        channel: DonateChannel,
    ): SaveQrResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val bitmap = renderOpaqueWhiteQrBitmap(appContext, qrResId) ?: return@withContext SaveQrResult.Failed
        val suffix = if (channel == DonateChannel.WECHAT) "wechat" else "alipay"
        val fileName = "oblatum_donate_${suffix}.png"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveViaMediaStore(appContext, bitmap, fileName)
            } else {
                saveToShareCache(appContext, bitmap, fileName)
            }
        } catch (_: Throwable) {
            SaveQrResult.Failed
        } finally {
            bitmap.recycle()
        }
    }

    private fun renderOpaqueWhiteQrBitmap(context: Context, @DrawableRes resId: Int): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, resId) ?: return null
        val srcW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 720
        val srcH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 720
        val maxDim = 1080
        val scale = minOf(1f, maxDim.toFloat() / maxOf(srcW, srcH).toFloat())
        val outW = (srcW * scale).toInt().coerceAtLeast(320)
        val outH = (srcH * scale).toInt().coerceAtLeast(320)
        val pad = (minOf(outW, outH) * 0.04f).toInt().coerceAtLeast(16)
        val canvasBitmap = createBitmap(outW + pad * 2, outH + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        canvas.drawColor(Color.WHITE)
        drawable.setBounds(pad, pad, pad + outW, pad + outH)
        drawable.draw(canvas)
        return canvasBitmap
    }

    private fun saveViaMediaStore(context: Context, bitmap: Bitmap, fileName: String): SaveQrResult {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Oblatum")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return SaveQrResult.Failed
        var written = false
        try {
            resolver.openOutputStream(uri)?.use { stream ->
                written = bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            if (!written) {
                resolver.delete(uri, null, null)
                return SaveQrResult.Failed
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            }
            return SaveQrResult.SavedToGallery
        } catch (_: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            return SaveQrResult.Failed
        }
    }

    private fun saveToShareCache(context: Context, bitmap: Bitmap, fileName: String): SaveQrResult {
        val dir = File(context.cacheDir, "donate_qr").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                return SaveQrResult.Failed
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileProvider", file)
        return SaveQrResult.ReadyToShare(uri)
    }

    fun launchShareImage(context: Context, uri: Uri) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(shareIntent, context.getString(R.string.home_donate_share_chooser)),
            )
        }
    }

    fun handleSaveFeedback(context: Context, result: SaveQrResult) {
        when (result) {
            SaveQrResult.SavedToGallery -> {
                Toast.makeText(context, R.string.home_donate_saved_toast, Toast.LENGTH_LONG).show()
            }
            is SaveQrResult.ReadyToShare -> {
                launchShareImage(context, result.uri)
            }
            SaveQrResult.Failed -> {
                Toast.makeText(context, R.string.home_donate_save_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Launches WeChat scanner (falling back to WeChat main launcher). Returns true if launched.
     */
    fun launchWeChatScanner(context: Context): Boolean {
        val scanIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(WECHAT_PACKAGE, WECHAT_LAUNCHER_UI)
            putExtra("LauncherUI.From.Scaner.Shortcut", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (runCatching { context.startActivity(scanIntent) }.isSuccess) {
            return true
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(WECHAT_PACKAGE)
        if (launchIntent != null && runCatching { context.startActivity(launchIntent) }.isSuccess) {
            return true
        }
        return false
    }

    /**
     * Launches Alipay directly to a payment link (when configured) or to Alipay scanner.
     * Returns true if launched.
     */
    fun launchAlipay(context: Context, directUrl: String = ""): Boolean {
        val trimmed = directUrl.trim()
        if (trimmed.isNotEmpty()) {
            val encoded = Uri.encode(trimmed)
            val directIntent = Intent(
                Intent.ACTION_VIEW,
                "$ALIPAY_SCAN_URI&qrcode=$encoded".toUri(),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(directIntent) }.isSuccess) {
                return true
            }
            return runCatching { context.openLink(trimmed) }.isSuccess
        }
        val scanIntent = Intent(Intent.ACTION_VIEW, ALIPAY_SCAN_URI.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(scanIntent) }.isSuccess) {
            return true
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(ALIPAY_PACKAGE)
        if (launchIntent != null && runCatching { context.startActivity(launchIntent) }.isSuccess) {
            return true
        }
        return false
    }
}
