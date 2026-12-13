package com.example.agroclima.data.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.agroclima.data.work.PhotoFileStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PhotoPreparerTest {
    @Test
    fun prepareOrientsResizesCompressesAndRemovesExifLocation() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File.createTempFile("photo-source-", ".jpg", context.cacheDir)
        val bitmap = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888)
        source.outputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
        }
        bitmap.recycle()
        ExifInterface(source).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "49/1,30/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "123/1,30/1,0/1")
            saveAttributes()
        }

        val prepared = PhotoPreparer(context).prepare(Uri.fromFile(source))
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(prepared.absolutePath, bounds)
            assertEquals(1600, bounds.outHeight)
            assertTrue(maxOf(bounds.outWidth, bounds.outHeight) <= 1600)
            assertTrue(prepared.length() <= 5L * 1024 * 1024)
            val jpegHeader = prepared.inputStream().use { it.read() to it.read() }
            assertEquals(0xFF, jpegHeader.first and 0xFF)
            assertEquals(0xD8, jpegHeader.second and 0xFF)
            ExifInterface(prepared).run {
                assertEquals(
                    ExifInterface.ORIENTATION_UNDEFINED,
                    getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)
                )
                assertNull(getAttribute(ExifInterface.TAG_GPS_LATITUDE))
                assertNull(getAttribute(ExifInterface.TAG_GPS_LONGITUDE))
            }
        } finally {
            PhotoFileStore.delete(prepared.absolutePath)
            source.delete()
        }
    }
}
