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
 * 3 nhóm tối ưu riêng biệt cho người dùng lựa chọn khi mở app hoặc đổi trong Sidebar:
 * - [MOBILE_TABLET]: Điện thoại & Máy tính bảng thật (tối ưu pin, nhiệt, cảm ứng, OLED; tự co giãn ĐT/MTB).
 * - [CLOUD_PHONE]: CloudPhone ARM ảo hóa (ngừa OOM RAM thấp, giữ đủ nhịp DOM tránh sót Phó Bản/Sát Thủ).
 * - [EMULATOR]: Giả lập PC x86/x86_64 (giảm tải GPU/WebView đa tab, giãn nhịp chống đơ máy).
 */
enum class DeviceOptimizationMode(
    val prefKey: String,
    val title: String,
    val shortBadge: String,
    val summary: String
) {
    MOBILE_TABLET(
        prefKey = "mobile_tablet",
        title = "Điện thoại / Máy tính bảng",
        shortBadge = "ĐT / MTB",
        summary = "Tối ưu pin, giảm nóng máy, hỗ trợ Màn đen OLED & tự co giãn ĐT/MTB"
    ),
    CLOUD_PHONE(
        prefKey = "cloud_phone",
        title = "CloudPhone",
        shortBadge = "CloudPhone",
        summary = "Ngừa văng tab (OOM) RAM thấp, giữ đủ nhịp DOM tránh sót Phó Bản / Sát Thủ"
    ),
    EMULATOR(
        prefKey = "emulator",
        title = "Giả lập PC",
        shortBadge = "Giả lập PC",
        summary = "Giảm tải GPU/WebView x86 đa tab, giãn nhịp mở & đăng nhập chống đơ máy"
    );

    companion object {
        fun fromPrefKey(raw: String?): DeviceOptimizationMode? {
            val clean = raw?.trim()?.lowercase() ?: return null
            return entries.firstOrNull { it.prefKey == clean }
        }
    }
}

data class DeviceOptimizationSpec(
    val mode: DeviceOptimizationMode,
    val tabStaggerMs: Long,
    val loginStepStaggerMs: Long,
    val loginRoundIntervalMs: Long,
    val watchdogBasePerRoundMs: Long,
    val watchdogMinTickMs: Long,
    val gcTickMs: Long,
    val autoPilotStaggerMs: Long,
    val autoPilotTickMs: Long,
    val autoFpsThresholdTabCount: Int,
    val singleTabPreferredFps: Int,
    val backgroundIntervalMs: Int,
    val multiTabUnselectedIntervalMs: Int,
    val ultraLightIntervalMs: Int,
    val sleepIntervalMs: Int,
    val allowBatterySleepHints: Boolean,
    val aggressiveCacheTrimOnCriticalMemory: Boolean
) {
    fun recommendedFpsForTabCount(tabCount: Int): Int {
        val count = tabCount.coerceAtLeast(1)
        if (count >= autoFpsThresholdTabCount) return 30
        return singleTabPreferredFps
    }

    fun watchdogTickMs(activeTabCount: Int): Long {
        val count = activeTabCount.coerceAtLeast(1)
        return (watchdogBasePerRoundMs / count).coerceAtLeast(watchdogMinTickMs)
    }
}

/**
 * Nhận diện & áp dụng cấu hình tối ưu theo từng dòng máy (Điện thoại/MTB, CloudPhone, Giả lập PC).
 * Logic auto game vẫn dùng chung 1 lõi duy nhất (`1.0x`), chỉ tách tham số vận hành phần cứng.
 */
object DeviceProfiler {

    private val isEmulatorHardware: Boolean by lazy {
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

    private val isCloudPhoneHardware: Boolean by lazy {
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

    @Volatile
    private var selectedModeOverride: DeviceOptimizationMode? = null

    private val specs: Map<DeviceOptimizationMode, DeviceOptimizationSpec> = mapOf(
        DeviceOptimizationMode.MOBILE_TABLET to DeviceOptimizationSpec(
            mode = DeviceOptimizationMode.MOBILE_TABLET,
            tabStaggerMs = 1350L,
            loginStepStaggerMs = 650L,
            loginRoundIntervalMs = 2200L,
            watchdogBasePerRoundMs = 5200L,
            watchdogMinTickMs = 2000L,
            gcTickMs = 25_000L,
            autoPilotStaggerMs = 180L,
            autoPilotTickMs = 22_000L,
            autoFpsThresholdTabCount = 3,
            singleTabPreferredFps = 60,
            backgroundIntervalMs = 125,
            multiTabUnselectedIntervalMs = 95,
            ultraLightIntervalMs = 115,
            sleepIntervalMs = 135,
            allowBatterySleepHints = true,
            aggressiveCacheTrimOnCriticalMemory = false
        ),
        DeviceOptimizationMode.CLOUD_PHONE to DeviceOptimizationSpec(
            mode = DeviceOptimizationMode.CLOUD_PHONE,
            tabStaggerMs = 1650L,
            loginStepStaggerMs = 750L,
            loginRoundIntervalMs = 2450L,
            watchdogBasePerRoundMs = 5800L,
            watchdogMinTickMs = 2200L,
            gcTickMs = 18_000L,
            autoPilotStaggerMs = 320L,
            autoPilotTickMs = 26_000L,
            autoFpsThresholdTabCount = 5,
            singleTabPreferredFps = 60,
            backgroundIntervalMs = 115,
            multiTabUnselectedIntervalMs = 95,
            ultraLightIntervalMs = 110,
            sleepIntervalMs = 135,
            allowBatterySleepHints = false,
            aggressiveCacheTrimOnCriticalMemory = true
        ),
        DeviceOptimizationMode.EMULATOR to DeviceOptimizationSpec(
            mode = DeviceOptimizationMode.EMULATOR,
            tabStaggerMs = 1800L,
            loginStepStaggerMs = 800L,
            loginRoundIntervalMs = 2600L,
            watchdogBasePerRoundMs = 6400L,
            watchdogMinTickMs = 2500L,
            gcTickMs = 20_000L,
            autoPilotStaggerMs = 350L,
            autoPilotTickMs = 28_000L,
            autoFpsThresholdTabCount = 2,
            singleTabPreferredFps = 30,
            backgroundIntervalMs = 130,
            multiTabUnselectedIntervalMs = 110,
            ultraLightIntervalMs = 120,
            sleepIntervalMs = 140,
            allowBatterySleepHints = false,
            aggressiveCacheTrimOnCriticalMemory = true
        )
    )

    val isEmulator: Boolean
        get() = selectedModeOverride?.let { it == DeviceOptimizationMode.EMULATOR } ?: isEmulatorHardware

    val isCloudPhone: Boolean
        get() = selectedModeOverride?.let { it == DeviceOptimizationMode.CLOUD_PHONE } ?: isCloudPhoneHardware

    val isVirtualEnvironment: Boolean
        get() = isEmulator || isCloudPhone

    fun detectHardwareDefault(): DeviceOptimizationMode = when {
        isEmulatorHardware -> DeviceOptimizationMode.EMULATOR
        isCloudPhoneHardware -> DeviceOptimizationMode.CLOUD_PHONE
        else -> DeviceOptimizationMode.MOBILE_TABLET
    }

    fun currentMode(): DeviceOptimizationMode = selectedModeOverride ?: detectHardwareDefault()

    fun setSelectedMode(mode: DeviceOptimizationMode?) {
        selectedModeOverride = mode
    }

    fun specFor(mode: DeviceOptimizationMode): DeviceOptimizationSpec =
        specs.getValue(mode)

    fun currentSpec(): DeviceOptimizationSpec = specFor(currentMode())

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

    fun tabStaggerMs(): Long = currentSpec().tabStaggerMs

    fun loginStepStaggerMs(): Long = currentSpec().loginStepStaggerMs

    fun loginRoundIntervalMs(): Long = currentSpec().loginRoundIntervalMs

    fun watchdogTickMs(activeTabCount: Int): Long = currentSpec().watchdogTickMs(activeTabCount)

    fun gcTickMs(): Long = currentSpec().gcTickMs

    fun autoFpsThresholdTabCount(): Int = currentSpec().autoFpsThresholdTabCount
}
