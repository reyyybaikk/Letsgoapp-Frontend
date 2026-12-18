package com.example.letsgoapp.presentation.screens.transaction.photo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.location.Location
import android.media.ExifInterface
import androidx.core.content.ContextCompat
import com.example.letsgoapp.BuildConfig
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class PhotoEvidenceProcessor(context: Context) {
    private val appContext = context.applicationContext
    private val osmClient = sharedOsmClient(appContext)

    fun hasEmbeddedLocation(sourceBytes: ByteArray): Boolean {
        val location = readExif(sourceBytes).location ?: return false
        return location.latitude.isFinite() && location.longitude.isFinite() &&
            location.latitude in -90.0..90.0 && location.longitude in -180.0..180.0
    }

    suspend fun currentLocation(): Location = getCurrentLocation()

    suspend fun process(
        sourceBytes: ByteArray,
        capturedAt: ZonedDateTime? = null,
        locationAtCapture: Location? = null
    ): ByteArray {
        if (sourceBytes.isEmpty() || sourceBytes.size > MAX_SOURCE_BYTES) {
            throw IllegalArgumentException("Foto tidak valid atau berukuran lebih dari 25 MB.")
        }

        val sourceExif = withContext(Dispatchers.IO) { readExif(sourceBytes) }
        val exifLocation = sourceExif.location?.takeIf(::isValidLocation)
        val photoLocation = exifLocation ?: locationAtCapture ?: getCurrentLocation()
        val stampTime = sourceExif.capturedAt ?: capturedAt ?: ZonedDateTime.now()
        val timeSource = when {
            sourceExif.capturedAt != null -> "Waktu foto"
            capturedAt != null -> "Waktu kamera"
            else -> "Waktu unggah"
        }
        val locationSource = when {
            exifLocation != null -> "Lokasi foto"
            locationAtCapture != null -> "Lokasi saat foto"
            else -> "Lokasi saat unggah"
        }
        val locationLabel = reverseGeocode(photoLocation.latitude, photoLocation.longitude)
        val map = loadOsmMap(photoLocation.latitude, photoLocation.longitude)

        return withContext(Dispatchers.IO) {
            stampImage(
                sourceBytes,
                sourceExif.orientation,
                stampTime,
                timeSource,
                photoLocation,
                locationSource,
                locationLabel,
                map
            )
        }
    }

    private suspend fun getCurrentLocation(): Location {
        val hasFineLocation = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarseLocation = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFineLocation && !hasCoarseLocation) {
            throw SecurityException("Izin lokasi diperlukan untuk memberi koordinat pada foto.")
        }

        val cancellationToken = CancellationTokenSource()
        return try {
            withTimeout(LOCATION_TIMEOUT_MS) {
                suspendCancellableCoroutine { continuation ->
                    continuation.invokeOnCancellation { cancellationToken.cancel() }
                    LocationServices.getFusedLocationProviderClient(appContext)
                        .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationToken.token)
                        .addOnSuccessListener { location ->
                            if (location == null) {
                                continuation.resumeWithException(
                                    IOException("Lokasi GPS belum tersedia. Coba lagi di area dengan sinyal GPS.")
                                )
                            } else {
                                continuation.resume(location)
                            }
                        }
                        .addOnFailureListener(continuation::resumeWithException)
                }
            }
        } catch (_: TimeoutCancellationException) {
            throw IOException("Lokasi GPS belum tersedia setelah 20 detik. Coba lagi.")
        } finally {
            cancellationToken.cancel()
        }
    }

    private suspend fun reverseGeocode(latitude: Double, longitude: Double): String {
        val cacheKey = String.format(Locale.US, "%.4f,%.4f", latitude, longitude)
        locationLabelCache[cacheKey]?.let { return it }
        return geocodeMutex.withLock {
            locationLabelCache[cacheKey]?.let { return@withLock it }
            val now = System.currentTimeMillis()
            val waitMs = MIN_GEOCODE_INTERVAL_MS - (now - lastGeocodeRequestAt)
            if (waitMs > 0) delay(waitMs)
            lastGeocodeRequestAt = System.currentTimeMillis()

            withContext(Dispatchers.IO) {
                val url = HttpUrl.Builder()
                    .scheme("https")
                    .host("nominatim.openstreetmap.org")
                    .addPathSegment("reverse")
                    .addQueryParameter("format", "jsonv2")
                    .addQueryParameter("lat", latitude.toString())
                    .addQueryParameter("lon", longitude.toString())
                    .addQueryParameter("zoom", "16")
                    .build()
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", osmUserAgent())
                    .build()
                osmClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("OpenStreetMap belum dapat menemukan alamat lokasi.")
                    }
                    val json = response.body?.string()
                        ?: throw IOException("Data lokasi dari OpenStreetMap kosong.")
                    val label = JSONObject(json).optString("display_name")
                        .takeIf(String::isNotBlank)
                        ?: "Lokasi ${coordinateText(latitude)}, ${coordinateText(longitude)}"
                    locationLabelCache[cacheKey] = label
                    label
                }
            }
        }
    }

    private suspend fun loadOsmMap(latitude: Double, longitude: Double): Bitmap =
        withContext(Dispatchers.IO) {
            val width = MAP_WIDTH
            val height = MAP_HEIGHT
            val zoom = MAP_ZOOM
            val tileCount = 1 shl zoom
            val worldSize = TILE_SIZE * tileCount.toDouble()
            val clampedLatitude = latitude.coerceIn(-MAX_MERCATOR_LAT, MAX_MERCATOR_LAT)
            val latitudeRadians = Math.toRadians(clampedLatitude)
            val centerWorldX = ((longitude + 180.0) / 360.0) * worldSize
            val centerWorldY = (
                0.5 - ln((1.0 + sin(latitudeRadians)) / (1.0 - sin(latitudeRadians))) / (4.0 * PI)
                ) * worldSize
            val originX = centerWorldX - width / 2.0
            val originY = centerWorldY - height / 2.0
            val firstTileX = floor(originX / TILE_SIZE).toInt()
            val lastTileX = floor((originX + width - 1) / TILE_SIZE).toInt()
            val firstTileY = floor(originY / TILE_SIZE).toInt()
            val lastTileY = floor((originY + height - 1) / TILE_SIZE).toInt()
            val map = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(map)
            canvas.drawColor(Color.rgb(226, 232, 224))

            var complete = false
            try {
                for (tileY in firstTileY..lastTileY) {
                    if (tileY !in 0 until tileCount) continue
                    for (tileX in firstTileX..lastTileX) {
                        val wrappedTileX = ((tileX % tileCount) + tileCount) % tileCount
                        val tile = fetchTile(zoom, wrappedTileX, tileY)
                        try {
                            val left = (tileX * TILE_SIZE - originX).toFloat()
                            val top = (tileY * TILE_SIZE - originY).toFloat()
                            canvas.drawBitmap(tile, left, top, null)
                        } finally {
                            tile.recycle()
                        }
                    }
                }

                val markerX = (centerWorldX - originX).toFloat()
                val markerY = (centerWorldY - originY).toFloat()
                drawMapMarker(canvas, markerX, markerY)
                drawMapAttribution(canvas, width, height)
                complete = true
                map
            } finally {
                if (!complete) map.recycle()
            }
        }

    private fun fetchTile(zoom: Int, x: Int, y: Int): Bitmap {
        val request = Request.Builder()
            .url("https://tile.openstreetmap.org/$zoom/$x/$y.png")
            .header("User-Agent", osmUserAgent())
            .build()
        osmClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Peta OpenStreetMap belum dapat dimuat.")
            }
            val bytes = response.body?.bytes()
                ?: throw IOException("Tile peta OpenStreetMap kosong.")
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IOException("Tile peta OpenStreetMap tidak dapat dibaca.")
        }
    }

    private fun stampImage(
        sourceBytes: ByteArray,
        orientation: Int,
        stampTime: ZonedDateTime,
        timeSource: String,
        location: Location,
        locationSource: String,
        locationLabel: String,
        map: Bitmap
    ): ByteArray {
        return try {
            val source = decodeOrientedBitmap(sourceBytes, orientation)
            try {
                val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
                try {
                    val canvas = Canvas(output)
                    canvas.drawBitmap(source, 0f, 0f, null)
                    drawPhotoStamp(
                        canvas,
                        output.width,
                        output.height,
                        stampTime,
                        timeSource,
                        location,
                        locationSource,
                        locationLabel,
                        map
                    )

                    val outputFile = File.createTempFile("stamped-evidence-", ".jpg", appContext.cacheDir)
                    try {
                        FileOutputStream(outputFile).use { stream ->
                            var quality = 92
                            do {
                                stream.channel.position(0)
                                stream.channel.truncate(0)
                                if (!output.compress(Bitmap.CompressFormat.JPEG, quality, stream)) {
                                    throw IOException("Foto bertimestamp tidak dapat dibuat.")
                                }
                                stream.flush()
                                if (outputFile.length() <= MAX_UPLOAD_BYTES) break
                                quality -= 5
                            } while (quality >= MIN_JPEG_QUALITY)
                        }
                        if (outputFile.length() > MAX_UPLOAD_BYTES) {
                            throw IOException("Hasil foto masih lebih dari 10 MB. Gunakan foto dengan resolusi lebih rendah.")
                        }

                        val exif = ExifInterface(outputFile.absolutePath)
                        exif.setAttribute(ExifInterface.TAG_DATETIME, exifDate(stampTime))
                        exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, exifDate(stampTime))
                        exif.setAttribute(
                            ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
                            stampTime.offset.id.let { if (it == "Z") "+00:00" else it }
                        )
                        exif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                        exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE, exifCoordinate(location.latitude))
                        exif.setAttribute(
                            ExifInterface.TAG_GPS_LATITUDE_REF,
                            if (location.latitude >= 0) "N" else "S"
                        )
                        exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, exifCoordinate(location.longitude))
                        exif.setAttribute(
                            ExifInterface.TAG_GPS_LONGITUDE_REF,
                            if (location.longitude >= 0) "E" else "W"
                        )
                        exif.saveAttributes()
                        if (outputFile.length() > MAX_UPLOAD_BYTES) {
                            throw IOException("Foto bertimestamp melebihi batas ukuran unggah 10 MB.")
                        }
                        outputFile.readBytes()
                    } finally {
                        outputFile.delete()
                    }
                } finally {
                    output.recycle()
                }
            } finally {
                source.recycle()
            }
        } finally {
            map.recycle()
        }
    }

    private fun decodeOrientedBitmap(bytes: ByteArray, orientation: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("Berkas bukan gambar yang dapat dibaca.")
        }
        var sampleSize = 1
        while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > MAX_IMAGE_EDGE) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw IllegalArgumentException("Foto tidak dapat dibaca.")
        val transform = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> transform.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> transform.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> transform.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> transform.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                transform.preScale(-1f, 1f)
                transform.postRotate(90f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                transform.preScale(-1f, 1f)
                transform.postRotate(270f)
            }
            else -> return bitmap
        }
        val oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
        if (oriented !== bitmap) bitmap.recycle()
        return oriented
    }

    private fun drawPhotoStamp(
        canvas: Canvas,
        width: Int,
        height: Int,
        stampTime: ZonedDateTime,
        timeSource: String,
        location: Location,
        locationSource: String,
        locationLabel: String,
        map: Bitmap
    ) {
        val margin = max(width * 0.018f, 12f)
        val contentPadding = (width * 0.018f).coerceIn(10f, 24f)
        val timeText = stampTime.format(STAMP_TIME_FORMAT)
        val coordinateLine = "${coordinateText(location.latitude)}, ${coordinateText(location.longitude)}"
        val sourceLine = "$timeSource  •  $locationSource"
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (width * 0.025f).coerceIn(20f, 34f)
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 226, 232)
            textSize = (width * 0.015f).coerceIn(15f, 22f)
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        }
        val addressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 247, 250)
            textSize = (width * 0.016f).coerceIn(16f, 23f)
        }
        val textBlockHeight = timePaint.textSize * 1.5f +
            addressPaint.textSize * 2.45f +
            detailPaint.textSize * 2.75f
        val bandHeight = (textBlockHeight + contentPadding * 2).coerceAtMost(height * 0.46f)
        val bandWidthLimit = width - margin * 2
        val mapWidth = min(textBlockHeight * 1.5f, bandWidthLimit * 0.28f)
        val textWidth = max(
            max(timePaint.measureText(timeText), detailPaint.measureText(coordinateLine)),
            max(
                detailPaint.measureText(sourceLine),
                min(addressPaint.measureText(locationLabel), width * 0.34f)
            )
        )
        val bandWidth = min(
            mapWidth + textWidth + contentPadding * 3,
            bandWidthLimit
        )
        val bandLeft = margin
        val bandTop = height - bandHeight - margin
        val band = RectF(bandLeft, bandTop, bandLeft + bandWidth, height - margin)
        val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(238, 8, 20, 34)
        }
        val cornerRadius = max(width * 0.018f, 14f)
        canvas.drawRoundRect(band, cornerRadius, cornerRadius, backgroundPaint)

        val mapHeight = mapWidth / 2f
        val mapTop = band.centerY() - mapHeight / 2f
        val mapRect = RectF(
            band.left + contentPadding,
            mapTop,
            band.left + contentPadding + mapWidth,
            mapTop + mapHeight
        )
        val mapRadius = max(width * 0.012f, 10f)
        val mapPath = android.graphics.Path().apply {
            addRoundRect(mapRect, mapRadius, mapRadius, android.graphics.Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(mapPath)
        canvas.drawBitmap(map, null, mapRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()

        val textLeft = mapRect.right + contentPadding
        val availableWidth = band.right - textLeft - contentPadding
        var textY = band.centerY() - textBlockHeight / 2f + timePaint.textSize
        canvas.drawText(timeText, textLeft, textY, timePaint)
        textY += timePaint.textSize * 1.25f
        drawWrappedText(canvas, locationLabel, textLeft, textY, availableWidth, addressPaint, 2)
        textY += addressPaint.textSize * 2.45f
        canvas.drawText(coordinateLine, textLeft, textY, detailPaint)
        textY += detailPaint.textSize * 1.3f
        canvas.drawText(sourceLine, textLeft, textY, detailPaint)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        firstBaseline: Float,
        maxWidth: Float,
        paint: Paint,
        maxLines: Int
    ) {
        var remaining = text
        var baseline = firstBaseline
        repeat(maxLines) {
            if (remaining.isBlank()) return
            val count = paint.breakText(remaining, true, maxWidth, null)
            if (count <= 0) return
            val line = remaining.take(count).trim()
            val suffix = if (count < remaining.length && it == maxLines - 1) "…" else ""
            canvas.drawText(line + suffix, x, baseline, paint)
            remaining = remaining.drop(count).trimStart()
            baseline += paint.textSize * 1.3f
        }
    }

    private fun drawMapMarker(canvas: Canvas, x: Float, y: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pin = android.graphics.Path().apply {
            moveTo(x, y + 20f)
            cubicTo(x - 3f, y + 12f, x - 13f, y + 3f, x - 13f, y - 5f)
            cubicTo(x - 13f, y - 22f, x + 13f, y - 22f, x + 13f, y - 5f)
            cubicTo(x + 13f, y + 3f, x + 3f, y + 12f, x, y + 20f)
            close()
        }
        paint.color = Color.WHITE
        canvas.drawPath(pin, paint)
        canvas.save()
        canvas.translate(0f, -2f)
        paint.color = Color.rgb(220, 38, 38)
        canvas.drawPath(pin, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(x, y - 7f, 4f, paint)
        canvas.restore()
    }

    private fun drawMapAttribution(canvas: Canvas, width: Int, height: Int) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (width * 0.038f).coerceIn(15f, 20f)
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        }
        val attribution = "© OpenStreetMap contributors"
        val horizontalPadding = textPaint.textSize * 0.55f
        val verticalPadding = textPaint.textSize * 0.3f
        val textWidth = textPaint.measureText(attribution)
        val attributionRect = RectF(
            width - textWidth - horizontalPadding * 2,
            height - textPaint.textSize - verticalPadding * 2,
            width.toFloat(),
            height.toFloat()
        )
        canvas.drawRect(
            attributionRect,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(210, 8, 20, 34) }
        )
        canvas.drawText(
            attribution,
            attributionRect.left + horizontalPadding,
            attributionRect.bottom - verticalPadding,
            textPaint
        )
    }

    private fun readExif(bytes: ByteArray): SourceExif {
        val exif = ExifInterface(ByteArrayInputStream(bytes))
        val coordinates = FloatArray(2)
        val location = if (exif.getLatLong(coordinates)) {
            Location("photo-exif").apply {
                latitude = coordinates[0].toDouble()
                longitude = coordinates[1].toDouble()
            }
        } else null
        val dateString = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
        val offsetString = exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL)
        val capturedAt = dateString?.let { parseExifDate(it, offsetString) }
        return SourceExif(
            location = location,
            capturedAt = capturedAt,
            orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        )
    }

    private fun parseExifDate(value: String, offset: String?): ZonedDateTime? = try {
        val localDateTime = LocalDateTime.parse(value, EXIF_TIME_FORMAT)
        offset?.let { ZoneOffset.of(it) }?.let(localDateTime::atOffset)?.toZonedDateTime()
            ?: localDateTime.atZone(ZoneId.systemDefault())
    } catch (_: DateTimeParseException) {
        null
    } catch (_: java.time.DateTimeException) {
        null
    }

    private fun exifDate(value: ZonedDateTime): String =
        value.format(DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US))

    private fun exifCoordinate(value: Double): String {
        val absolute = abs(value)
        val degrees = absolute.toInt()
        val minutesValue = (absolute - degrees) * 60
        val minutes = minutesValue.toInt()
        val seconds = ((minutesValue - minutes) * 60 * 1_000_000).toLong()
        return "$degrees/1,$minutes/1,$seconds/1000000"
    }

    private fun osmUserAgent(): String =
        "LetsGoApp/${BuildConfig.VERSION_NAME} (Android; ${BuildConfig.APPLICATION_ID})"

    private fun isValidLocation(location: Location): Boolean =
        location.latitude.isFinite() && location.longitude.isFinite() &&
            location.latitude in -90.0..90.0 && location.longitude in -180.0..180.0

    private fun sharedOsmClient(context: Context): OkHttpClient = synchronized(PhotoEvidenceProcessor::class.java) {
        osmClientInstance ?: OkHttpClient.Builder()
            .cache(Cache(File(context.cacheDir, "osm-photo-map-cache"), 24L * 1024L * 1024L))
            .build()
            .also { osmClientInstance = it }
    }

    private data class SourceExif(
        val location: Location?,
        val capturedAt: ZonedDateTime?,
        val orientation: Int
    )

    companion object {
        private const val MAX_SOURCE_BYTES = 25 * 1024 * 1024
        private const val MAX_UPLOAD_BYTES = 10 * 1024 * 1024
        private const val MAX_IMAGE_EDGE = 2200
        private const val MIN_JPEG_QUALITY = 62
        private const val MAP_WIDTH = 480
        private const val MAP_HEIGHT = 240
        private const val MAP_ZOOM = 16
        private const val TILE_SIZE = 256
        private const val MIN_GEOCODE_INTERVAL_MS = 1_100L
        private const val LOCATION_TIMEOUT_MS = 20_000L
        private const val MAX_MERCATOR_LAT = 85.05112878
        private val EXIF_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US)
        private val STAMP_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss z", Locale.forLanguageTag("id-ID"))
        private val geocodeMutex = Mutex()
        private val locationLabelCache = ConcurrentHashMap<String, String>()
        private var lastGeocodeRequestAt = 0L
        @Volatile private var osmClientInstance: OkHttpClient? = null

        private fun coordinateText(value: Double): String = String.format(Locale.US, "%.6f", value)
    }
}
