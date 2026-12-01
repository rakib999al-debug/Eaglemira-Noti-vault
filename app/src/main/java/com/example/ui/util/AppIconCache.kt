package com.example.ui.util

import android.content.Context
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Collections

object AppIconCache {
    private const val MAX_CACHED_ICONS = 128

    private val cache = LruCache<String, ImageBitmap>(MAX_CACHED_ICONS)
    private val missingPackages: MutableSet<String> =
        Collections.synchronizedSet(HashSet())

    fun get(packageName: String): ImageBitmap? = synchronized(cache) {
        cache.get(packageName)
    }

    fun isKnownMissing(packageName: String): Boolean = missingPackages.contains(packageName)

    suspend fun getOrLoad(context: Context, packageName: String): ImageBitmap? {
        get(packageName)?.let { return it }
        if (isKnownMissing(packageName)) return null

        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawable.toBitmap(width = 96, height = 96).asImageBitmap()
            }.getOrNull()
        }

        if (loaded != null) {
            synchronized(cache) {
                cache.put(packageName, loaded)
            }
        } else {
            if (missingPackages.size > 256) {
                missingPackages.clear()
            }
            missingPackages.add(packageName)
        }
        return loaded
    }
}
