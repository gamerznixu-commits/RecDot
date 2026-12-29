package com.example.glyph

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.example.data.BlinkStyle
import com.example.data.GlyphRuntimeStatus
import com.example.data.RecDotSettings
import com.example.data.SegmentMode
import java.lang.reflect.Proxy

/**
 * Hardware bridge to Nothing's Glyph Developer Kit (`com.nothing.ketchum.*`).
 *
 * Uses safe reflection so the project compiles cleanly even when the proprietary
 * Glyph SDK AAR is absent in preview/CI environments, while invoking the real
 * `GlyphManager`, `GlyphFrame.Builder`, and `Common.is24111()` APIs verbatim
 * on Nothing Phone (3a) hardware when the AAR is bundled.
 *
 * Hard invariant: ONLY Zone B (B1–B5 or single dot B1/B3) is ever addressed.
 * Zones A and C are never included in any constructed frame.
 */
class GlyphController(private val context: Context) {

    private var glyphManagerInstance: Any? = null
    private var isSessionOpen: Boolean = false
    private var isSdkPresent: Boolean = false
    private var isPhone3a: Boolean = false
    private var runtimeStatus: GlyphRuntimeStatus = GlyphRuntimeStatus.PREVIEW_FALLBACK

    private var commonClass: Class<*>? = null
    private var glyphClass: Class<*>? = null
    private var glyphManagerClass: Class<*>? = null
    private var glyphCallbackClass: Class<*>? = null
    private var glyphFrameClass: Class<*>? = null

    private var code24111BIndices: List<Int> = emptyList()
    private var device24111Token: String = DEVICE_CODE_PHONE_3A

    var onStatusChanged: ((GlyphRuntimeStatus, Boolean, Boolean) -> Unit)? = null

    init {
        probeSdk()
    }

    val sdkPresent: Boolean get() = isSdkPresent
    val isPhone3a24111: Boolean get() = isPhone3a
    val currentStatus: GlyphRuntimeStatus get() = runtimeStatus

    fun readManifestKey(): String? = try {
        val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA
            )
        }
        appInfo.metaData?.getString(META_NOTHING_KEY)
    } catch (t: Throwable) {
        Log.w(TAG, "Unable to read NOTHING_KEY meta-data", t)
        null
    }

    private fun probeSdk() {
        try {
            commonClass = Class.forName("com.nothing.ketchum.Common")
            glyphClass = Class.forName("com.nothing.ketchum.Glyph")
            glyphManagerClass = Class.forName("com.nothing.ketchum.GlyphManager")
            glyphCallbackClass = Class.forName("com.nothing.ketchum.GlyphManager\$Callback")
            glyphFrameClass = Class.forName("com.nothing.ketchum.GlyphFrame")
            isSdkPresent = true

            // Check Common.is24111() for Nothing Phone (3a)
            isPhone3a = try {
                val method = commonClass?.getMethod("is24111")
                (method?.invoke(null) as? Boolean) == true
            } catch (_: Throwable) {
                Build.MODEL.contains("A059", ignoreCase = true) ||
                    Build.DEVICE.contains("asteroids", ignoreCase = true)
            }

            // Read DEVICE_24111 constant if exposed
            device24111Token = try {
                val field = glyphClass?.getField("DEVICE_24111")
                (field?.get(null) as? String) ?: DEVICE_CODE_PHONE_3A
            } catch (_: Throwable) {
                DEVICE_CODE_PHONE_3A
            }

            // Read Zone B segment channel indices (B1..B5) exclusively — never A or C
            code24111BIndices = resolveZoneBIndices()

            runtimeStatus = if (isPhone3a) {
                GlyphRuntimeStatus.INITIALIZING
            } else {
                GlyphRuntimeStatus.LINKED_OTHER_NOTHING
            }
        } catch (_: ClassNotFoundException) {
            isSdkPresent = false
            isPhone3a = Build.MODEL.contains("A059", ignoreCase = true) ||
                Build.DEVICE.contains("asteroids", ignoreCase = true)
            runtimeStatus = GlyphRuntimeStatus.PREVIEW_FALLBACK
        } catch (t: Throwable) {
            Log.w(TAG, "Glyph SDK probe fell back to preview mode", t)
            isSdkPresent = false
            runtimeStatus = GlyphRuntimeStatus.PREVIEW_FALLBACK
        }
        onStatusChanged?.invoke(runtimeStatus, isSdkPresent, isPhone3a)
    }

    private fun resolveZoneBIndices(): List<Int> {
        val codeClass = try {
            Class.forName("com.nothing.ketchum.Glyph\$Code_24111")
        } catch (_: Throwable) {
            return emptyList()
        }
        return listOf("B1", "B2", "B3", "B4", "B5").mapNotNull { name ->
            try {
                codeClass.getField(name).getInt(null)
            } catch (_: Throwable) {
                null
            }
        }
    }

    /**
     * Initializes `GlyphManager` and opens a session strictly for Phone (3a) (`24111`).
     * Safe no-op if the SDK AAR is not bundled.
     */
    fun connect() {
        if (!isSdkPresent || glyphManagerInstance != null) return
        val gmClass = glyphManagerClass ?: return
        val cbClass = glyphCallbackClass ?: return

        try {
            val getInstance = gmClass.getMethod("getInstance", Context::class.java)
            val manager = getInstance.invoke(null, context.applicationContext) ?: return
            glyphManagerInstance = manager

            val callbackProxy = Proxy.newProxyInstance(
                cbClass.classLoader,
                arrayOf(cbClass)
            ) { _, method, args ->
                when (method.name) {
                    "onServiceConnected" -> {
                        val comp = args?.firstOrNull() as? ComponentName
                        Log.d(TAG, "Glyph service connected: $comp")
                        handleServiceConnected(manager)
                    }
                    "onServiceDisconnected" -> {
                        isSessionOpen = false
                        runtimeStatus = GlyphRuntimeStatus.DISCONNECTED
                        onStatusChanged?.invoke(runtimeStatus, isSdkPresent, isPhone3a)
                    }
                }
                null
            }

            gmClass.getMethod("init", cbClass).invoke(manager, callbackProxy)
        } catch (t: Throwable) {
            Log.w(TAG, "GlyphManager.connect() failed, using preview fallback", t)
            runtimeStatus = GlyphRuntimeStatus.PREVIEW_FALLBACK
            glyphManagerInstance = null
            onStatusChanged?.invoke(runtimeStatus, isSdkPresent, isPhone3a)
        }
    }

    private fun handleServiceConnected(manager: Any) {
        try {
            val gmClass = glyphManagerClass ?: return
            if (isPhone3a) {
                gmClass.getMethod("register", String::class.java).invoke(manager, device24111Token)
                gmClass.getMethod("openSession").invoke(manager)
                isSessionOpen = true
                runtimeStatus = GlyphRuntimeStatus.LINKED_PHONE_3A
            } else {
                // Only target Phone (3a) Zone B; keep status clear on non-3a devices.
                runtimeStatus = GlyphRuntimeStatus.LINKED_OTHER_NOTHING
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Glyph register/openSession failed", t)
            isSessionOpen = false
            runtimeStatus = GlyphRuntimeStatus.PREVIEW_FALLBACK
        }
        onStatusChanged?.invoke(runtimeStatus, isSdkPresent, isPhone3a)
    }

    /**
     * Pushes a single Zone B frame to `GlyphManager` (`toggle` or `animate`).
     * Zones A and C are intentionally never added to the builder.
     */
    fun applyZoneBFrame(settings: RecDotSettings, normalizedIntensity: Float) {
        if (!isSdkPresent || !isSessionOpen || !isPhone3a) return
        val manager = glyphManagerInstance ?: return
        val gmClass = glyphManagerClass ?: return
        val frameClass = glyphFrameClass ?: return

        try {
            val level = (normalizedIntensity.coerceIn(0f, 1f) * 4095f).toInt().coerceIn(0, 4095)
            if (level <= 0) {
                turnOff()
                return
            }

            val builder = gmClass.getMethod("getGlyphFrameBuilder").invoke(manager) ?: return
            val builderClass = builder.javaClass

            val targetIndices = when (settings.segmentMode) {
                SegmentMode.FULL_ZONE_B -> code24111BIndices
                SegmentMode.SINGLE_DOT -> {
                    val idx = code24111BIndices.getOrNull(settings.singleDotTarget.segmentIndex)
                    if (idx != null) listOf(idx) else emptyList()
                }
            }

            if (targetIndices.isNotEmpty()) {
                val twoArgMethod = runCatching {
                    builderClass.getMethod("buildChannel", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
                }.getOrNull()
                val oneArgMethod = runCatching {
                    builderClass.getMethod("buildChannel", Int::class.javaPrimitiveType)
                }.getOrNull()

                targetIndices.forEach { channel ->
                    when {
                        twoArgMethod != null -> twoArgMethod.invoke(builder, channel, level)
                        oneArgMethod != null -> oneArgMethod.invoke(builder, channel)
                    }
                }
            } else if (settings.segmentMode == SegmentMode.FULL_ZONE_B) {
                // Fallback to whole Zone B builder helper if individual B1..B5 constants differ
                runCatching { builderClass.getMethod("buildChannelB").invoke(builder) }
            }

            val periodMs = settings.cycleDurationMs.toInt()
            if (settings.blinkStyle == BlinkStyle.SMOOTH_PULSE) {
                runCatching {
                    builderClass.getMethod("buildPeriod", Int::class.javaPrimitiveType)
                        .invoke(builder, periodMs)
                    builderClass.getMethod("buildInterval", Int::class.javaPrimitiveType)
                        .invoke(builder, 10)
                    builderClass.getMethod("buildCycles", Int::class.javaPrimitiveType)
                        .invoke(builder, 1)
                }
            }

            val frame = builderClass.getMethod("build").invoke(builder) ?: return
            if (settings.blinkStyle == BlinkStyle.SMOOTH_PULSE) {
                gmClass.getMethod("animate", frameClass).invoke(manager, frame)
            } else {
                gmClass.getMethod("toggle", frameClass).invoke(manager, frame)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "applyZoneBFrame failed safely", t)
        }
    }

    /**
     * Immediately turns off all active Glyph LEDs. Called when camera closes or test stops.
     */
    fun turnOff() {
        if (!isSdkPresent || !isSessionOpen) return
        val manager = glyphManagerInstance ?: return
        val gmClass = glyphManagerClass ?: return
        try {
            gmClass.getMethod("turnOff").invoke(manager)
        } catch (t: Throwable) {
            Log.w(TAG, "turnOff() failed safely", t)
        }
    }

    fun release() {
        turnOff()
        if (!isSdkPresent) return
        val manager = glyphManagerInstance ?: return
        val gmClass = glyphManagerClass ?: return
        try {
            if (isSessionOpen) {
                gmClass.getMethod("closeSession").invoke(manager)
            }
            gmClass.getMethod("unInit").invoke(manager)
        } catch (t: Throwable) {
            Log.w(TAG, "release() failed safely", t)
        } finally {
            isSessionOpen = false
            glyphManagerInstance = null
        }
    }

    companion object {
        private const val TAG = "RecDotGlyph"
        private const val META_NOTHING_KEY = "com.nothing.ketchum.NOTHING_KEY"
        private const val DEVICE_CODE_PHONE_3A = "24111"
    }
}
