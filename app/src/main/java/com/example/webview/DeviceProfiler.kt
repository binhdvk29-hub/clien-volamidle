package com.example.webview

import android.content.Context
import android.content.res.Configuration
import android.os.Build

enum class DeviceClass {
    PHONE,
    TABLET,
    EMULATOR,
    CLOUD_PHONE
}

/**
 * Nhận diện môi trường thiết bị (Điện thoại, Máy tính bảng, Giả lập PC, CloudPhone như
 * Redfinger/UgPhone/LDCloud) để tinh chỉnh nhịp tải tab, watchdog, GC và ngưỡng FPS phù hợp.
 */
object DeviceProfiler {

    val isEmulator: Boolean by lazy {
        detectEmulator(
            fingerprint = Build.FINGERPRINT ?: "",
            model = Build.MODEL ?: "",
            manufacturer = Build.MANUFACTURER ?: "",
            brand = Build.BRAND ?: "",
            device = Build.DEVICE ?: "",
            product = Build.PRODUCT ?: "",
            hardware = Build.HARDWARE ?: "",
            abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        )
    }

    val isCloudPhone: Boolean by lazy {
        detectCloudPhone(
            fingerprint = Build.FINGERPRINT ?: "",
            model = Build.MODEL ?: "",
            manufacturer = Build.MANUFACTURER ?: "",
            brand = Build.BRAND ?: "",
            device = Build.DEVICE ?: "",
            product = Build.PRODUCT ?: "",
            hardware = Build.HARDWARE ?: ""
        )
    }

    val isVirtualEnvironment: Boolean
        get() = isEmulator || isCloudPhone

    fun isTablet(context: Context): Boolean {
        val cfg: Configuration = context.resources.configuration
        return cfg.smallestScreenWidthDp >= 600
    }

    fun classify(context: Context): DeviceClass = when {
        isEmulator -> DeviceClass.EMULATOR
        isCloudPhone -> DeviceClass.CLOUD_PHONE
        isTablet(context) -> DeviceClass.TABLET
        else -> DeviceClass.PHONE
    }

    internal fun detectEmulator(
        fingerprint: String,
        model: String,
        manufacturer: String,
        brand: String,
        device: String,
        product: String,
        hardware: String,
        abis: List<String>
    ): Boolean {
        val combined = listOf(
            fingerprint,
            model,
            manufacturer,
            brand,
            device,
            product,
            hardware
        ).joinToString(" ").lowercase()

        val emulatorMarkers = listOf(
            "ldplayer", "ttvm", "vbox", "vbox86", "nox", "bluestacks", "hd-player",
            "memu", "mumu", "nemud", "cancro", "genymotion", "goldfish", "ranchu",
            "sdk_gphone", "emulator", "android sdk built for", "generic_x86",
            "generic_x86_64", "waydroid", "kiwi", "battlestar", "phoenix",
            "bliss", "droid4x", "koplayer"
        )
        if (emulatorMarkers.any { combined.contains(it) }) return true

        if (brand.startsWith("generic", ignoreCase = true) &&
            device.startsWith("generic", ignoreCase = true)
        ) {
            return true
        }

        // LDPlayer và phần lớn giả lập Windows chạy ABI x86/x86_64.
        if (abis.any { it.equals("x86", ignoreCase = true) || it.equals("x86_64", ignoreCase = true) }) {
            return true
        }

        return false
    }

    internal fun detectCloudPhone(
        fingerprint: String,
        model: String,
        manufacturer: String,
        brand: String,
        device: String,
        product: String,
        hardware: String
    ): Boolean {
        val combined = listOf(
            fingerprint,
            model,
            manufacturer,
            brand,
            device,
            product,
            hardware
        ).joinToString(" ").lowercase()

        val cloudMarkers = listOf(
            "redfinger", "ugphone", "ldcloud", "vmos", "armcloud",
            "cloudphone", "xcloud", "cuttlefish", "vsoc", "virtio"
        )
        return cloudMarkers.any { combined.contains(it) }
    }

    fun tabStaggerMs(): Long = when {
        isEmulator -> 1800L
        isCloudPhone -> 1650L
        else -> 1350L
    }

    fun loginStepStaggerMs(): Long = when {
        isEmulator -> 800L
        isCloudPhone -> 750L
        else -> 650L
    }

    fun loginRoundIntervalMs(): Long = when {
        isEmulator -> 2600L
        isCloudPhone -> 2450L
        else -> 2200L
    }

    fun watchdogTickMs(activeTabCount: Int): Long {
        val count = activeTabCount.coerceAtLeast(1)
        val basePerRound = when {
            isEmulator -> 6400L
            isCloudPhone -> 5800L
            else -> 5200L
        }
        val minTick = when {
            isEmulator -> 2500L
            isCloudPhone -> 2200L
            else -> 2000L
        }
        return (basePerRound / count).coerceAtLeast(minTick)
    }

    fun gcTickMs(): Long = when {
        isEmulator -> 20_000L
        isCloudPhone -> 22_000L
        else -> 25_000L
    }

    fun autoFpsThresholdTabCount(): Int = when {
        isEmulator -> 2
        isCloudPhone -> 3
        else -> 3
    }
}
