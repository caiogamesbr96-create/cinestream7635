package com.example

import android.app.ActivityManager
import android.app.Application
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.ui.util.detectIsAndroidTv
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class CineStreamApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        val activityManager = getSystemService(ACTIVITY_SERVICE) as? ActivityManager
        val isLowRamOrTv = (activityManager?.isLowRamDevice == true) || detectIsAndroidTv(this)

        val imageDispatcher = Dispatcher().apply {
            maxRequests = if (isLowRamOrTv) 14 else 32
            maxRequestsPerHost = if (isLowRamOrTv) 5 else 12
        }
        val imageHttpClient = OkHttpClient.Builder()
            .dispatcher(imageDispatcher)
            .connectionPool(ConnectionPool(if (isLowRamOrTv) 4 else 8, 5, TimeUnit.MINUTES))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(imageHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (isLowRamOrTv) 0.14 else 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_poster_cache"))
                    .maxSizeBytes(if (isLowRamOrTv) 40L * 1024L * 1024L else 80L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .allowHardware(true)
            .allowRgb565(true)
            .apply {
                if (isLowRamOrTv) {
                    bitmapConfig(Bitmap.Config.RGB_565)
                }
            }
            .crossfade(false)
            .build()
    }
}
