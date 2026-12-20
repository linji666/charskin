package com.chatskin.app

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.view.drawToBitmap
import java.io.File
import java.io.FileOutputStream

object Avatars {
    private fun file(dir: File, slot: String) = File(dir, "avatar_$slot.png")

    fun exists(dir: File, slot: String): Boolean = file(dir, slot).exists()

    fun load(dir: File, slot: String): ImageBitmap? {
        val f = file(dir, slot)
        if (!f.exists()) return null
        return BitmapFactory.decodeFile(f.path)?.asImageBitmap()
    }

    fun clear(dir: File, slot: String) {
        file(dir, slot).delete()
    }

    fun save(ctx: Context, dir: File, slot: String, uri: Uri) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val src = ctx.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return
            val s = minOf(src.width, src.height)
            val square = Bitmap.createBitmap(src, (src.width - s) / 2, (src.height - s) / 2, s, s)
            val out = Bitmap.createScaledBitmap(square, 256, 256, true)
            FileOutputStream(file(dir, slot)).use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } catch (_: Exception) {
        }
    }
}

object Shot {
    /** 截取窗口里的一块区域（顶部栏 + 聊天记录），保存到相册。成功返回 true。 */
    fun capture(activity: Activity, r: Rect): Boolean {
        return try {
            val full = activity.window.decorView.drawToBitmap(Bitmap.Config.ARGB_8888)
            val l = r.left.toInt().coerceIn(0, full.width - 1)
            val t = r.top.toInt().coerceIn(0, full.height - 1)
            val w = r.width.toInt().coerceAtLeast(1).coerceAtMost(full.width - l)
            val h = r.height.toInt().coerceAtLeast(1).coerceAtMost(full.height - t)
            save(activity, Bitmap.createBitmap(full, l, t, w, h))
        } catch (_: Exception) {
            false
        }
    }

    private fun save(ctx: Context, bmp: Bitmap): Boolean {
        val name = "ChatSkin_" + System.currentTimeMillis() + ".png"
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ChatSkin")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                ctx.contentResolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "ChatSkin")
                dir.mkdirs()
                FileOutputStream(File(dir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}
