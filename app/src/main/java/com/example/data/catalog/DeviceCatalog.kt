package com.example.data.catalog

data class DevicePreset(
    val id: String,
    val manufacturer: String,
    val model: String,
    val category: String, // Flagship, Foldable, Compact, Pro
    val osCompatibilityTarget: String,
    val physicalWidthPx: Int,
    val physicalHeightPx: Int,
    val viewportWidthDp: Int,
    val viewportHeightDp: Int,
    val pixelRatio: Float,
    val touchEnabled: Boolean = true,
    val defaultColorScheme: String = "Dark",
    val supportedCapabilities: List<String>,
    val isIosCompatibilityOnly: Boolean = false,
    val notes: String = ""
) {
    val resolutionLabel: String get() = "${physicalWidthPx} × ${physicalHeightPx}"
    val viewportLabel: String get() = "${viewportWidthDp} × ${viewportHeightDp}"
    val densityLabel: String get() = "${pixelRatio}x"

    fun buildUserAgent(browserVersion: String): String {
        val major = browserVersion.substringBefore(".").ifBlank { "134" }
        return if (isIosCompatibilityOnly) {
            "Mozilla/5.0 (iPhone; CPU iPhone OS 18_3 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.3 Mobile/15E148 Safari/604.1"
        } else {
            "Mozilla/5.0 (Linux; Android 15; $model) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Mobile Safari/537.36"
        }
    }
}

/**
 * Verified virtual device preset catalog across 10 smartphone manufacturers.
 * Explicitly independent from the physical host device's Build.MODEL / Build.BRAND.
 */
object DeviceCatalog {

    val manufacturers: List<String> = listOf(
        "Samsung",
        "Apple",
        "Google Pixel",
        "Xiaomi",
        "OnePlus",
        "OPPO",
        "Vivo",
        "Huawei",
        "Sony",
        "Motorola"
    )

    val presets: List<DevicePreset> = listOf(
        // Samsung
        DevicePreset(
            id = "sam_s25_ultra",
            manufacturer = "Samsung",
            model = "Galaxy S25 Ultra",
            category = "Flagship",
            osCompatibilityTarget = "Android 15 (One UI 7)",
            physicalWidthPx = 1440,
            physicalHeightPx = 3120,
            viewportWidthDp = 412,
            viewportHeightDp = 891,
            pixelRatio = 3.5f,
            supportedCapabilities = listOf("WebGL2", "WebGPU", "Touch", "HDR", "PWA"),
            notes = "6.9-in QHD+ LTPO AMOLED flagship reference."
        ),
        DevicePreset(
            id = "sam_z_fold6",
            manufacturer = "Samsung",
            model = "Galaxy Z Fold6 (Inner)",
            category = "Foldable",
            osCompatibilityTarget = "Android 14 (One UI 6.1)",
            physicalWidthPx = 1856,
            physicalHeightPx = 2160,
            viewportWidthDp = 768,
            viewportHeightDp = 894,
            pixelRatio = 2.4f,
            supportedCapabilities = listOf("WebGL2", "Multi-Window", "Touch", "Wide Viewport"),
            notes = "Ideal for testing responsive tablet/foldable breakpoints."
        ),
        DevicePreset(
            id = "sam_z_flip6",
            manufacturer = "Samsung",
            model = "Galaxy Z Flip6",
            category = "Foldable",
            osCompatibilityTarget = "Android 14 (One UI 6.1)",
            physicalWidthPx = 1080,
            physicalHeightPx = 2640,
            viewportWidthDp = 360,
            viewportHeightDp = 880,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("WebGL2", "Touch", "Tall Viewport"),
            notes = "22:9 tall aspect ratio responsive layout check."
        ),
        // Apple (honestly flagged as iOS compatibility simulation only)
        DevicePreset(
            id = "apl_16_pro_max",
            manufacturer = "Apple",
            model = "iPhone 16 Pro Max",
            category = "Pro Max",
            osCompatibilityTarget = "iOS 18 (Compat. Profile)",
            physicalWidthPx = 1320,
            physicalHeightPx = 2868,
            viewportWidthDp = 440,
            viewportHeightDp = 956,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("Viewport Compat", "Touch", "Dynamic Island Safe Area"),
            isIosCompatibilityOnly = true,
            notes = "Simulated viewport & UA compatibility only. Real WebKit/iOS Safari requires an actual iOS device or cloud lab."
        ),
        DevicePreset(
            id = "apl_16_pro",
            manufacturer = "Apple",
            model = "iPhone 16 Pro",
            category = "Pro",
            osCompatibilityTarget = "iOS 18 (Compat. Profile)",
            physicalWidthPx = 1206,
            physicalHeightPx = 2622,
            viewportWidthDp = 402,
            viewportHeightDp = 874,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("Viewport Compat", "Touch", "HDR Layout"),
            isIosCompatibilityOnly = true,
            notes = "Simulated iOS Safari layout preview only; engine remains Chromium."
        ),
        DevicePreset(
            id = "apl_15_pro",
            manufacturer = "Apple",
            model = "iPhone 15 Pro",
            category = "Pro",
            osCompatibilityTarget = "iOS 17 (Compat. Profile)",
            physicalWidthPx = 1179,
            physicalHeightPx = 2556,
            viewportWidthDp = 393,
            viewportHeightDp = 852,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("Viewport Compat", "Touch"),
            isIosCompatibilityOnly = true,
            notes = "Common 393px breakpoint check; not genuine iOS Safari."
        ),
        // Google Pixel
        DevicePreset(
            id = "ggl_pixel_9_pro_xl",
            manufacturer = "Google Pixel",
            model = "Pixel 9 Pro XL",
            category = "Pro XL",
            osCompatibilityTarget = "Android 15 (AOSP)",
            physicalWidthPx = 1344,
            physicalHeightPx = 2992,
            viewportWidthDp = 448,
            viewportHeightDp = 997,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("WebGL2", "WebGPU", "Touch", "PWA", "Passkeys"),
            notes = "Reference Android 15 Chromium viewport."
        ),
        DevicePreset(
            id = "ggl_pixel_9_pro",
            manufacturer = "Google Pixel",
            model = "Pixel 9 Pro",
            category = "Pro",
            osCompatibilityTarget = "Android 15 (AOSP)",
            physicalWidthPx = 1280,
            physicalHeightPx = 2856,
            viewportWidthDp = 412,
            viewportHeightDp = 924,
            pixelRatio = 3.1f,
            supportedCapabilities = listOf("WebGL2", "WebGPU", "Touch", "PWA"),
            notes = "Compact flagship QA device profile."
        ),
        DevicePreset(
            id = "ggl_pixel_8_pro",
            manufacturer = "Google Pixel",
            model = "Pixel 8 Pro",
            category = "Flagship",
            osCompatibilityTarget = "Android 14 (AOSP)",
            physicalWidthPx = 1344,
            physicalHeightPx = 2992,
            viewportWidthDp = 412,
            viewportHeightDp = 915,
            pixelRatio = 3.25f,
            supportedCapabilities = listOf("WebGL2", "Touch", "HDR", "PWA"),
            notes = "Standard 412px Android baseline."
        ),
        // Xiaomi
        DevicePreset(
            id = "xm_15_ultra",
            manufacturer = "Xiaomi",
            model = "Xiaomi 15 Ultra",
            category = "Ultra",
            osCompatibilityTarget = "Android 15 (HyperOS 2)",
            physicalWidthPx = 1440,
            physicalHeightPx = 3200,
            viewportWidthDp = 412,
            viewportHeightDp = 915,
            pixelRatio = 3.5f,
            supportedCapabilities = listOf("WebGL2", "Touch", "HDR", "Wide Color"),
            notes = "High-DPI OLED flagship viewport."
        ),
        DevicePreset(
            id = "xm_14_pro",
            manufacturer = "Xiaomi",
            model = "Xiaomi 14 Pro",
            category = "Pro",
            osCompatibilityTarget = "Android 14 (HyperOS)",
            physicalWidthPx = 1440,
            physicalHeightPx = 3200,
            viewportWidthDp = 412,
            viewportHeightDp = 915,
            pixelRatio = 3.5f,
            supportedCapabilities = listOf("WebGL2", "Touch", "PWA"),
            notes = "2K micro-curved flagship display preset."
        ),
        // OnePlus
        DevicePreset(
            id = "op_13",
            manufacturer = "OnePlus",
            model = "OnePlus 13",
            category = "Flagship",
            osCompatibilityTarget = "Android 15 (OxygenOS 15)",
            physicalWidthPx = 1440,
            physicalHeightPx = 3168,
            viewportWidthDp = 412,
            viewportHeightDp = 906,
            pixelRatio = 3.5f,
            supportedCapabilities = listOf("WebGL2", "WebGPU", "Touch", "120Hz Smooth"),
            notes = "Flagship high-refresh QA profile."
        ),
        DevicePreset(
            id = "op_12",
            manufacturer = "OnePlus",
            model = "OnePlus 12",
            category = "Flagship",
            osCompatibilityTarget = "Android 14 (OxygenOS 14)",
            physicalWidthPx = 1440,
            physicalHeightPx = 3168,
            viewportWidthDp = 412,
            viewportHeightDp = 906,
            pixelRatio = 3.5f,
            supportedCapabilities = listOf("WebGL2", "Touch", "HDR"),
            notes = "Standard QHD+ Android viewport."
        ),
        // OPPO
        DevicePreset(
            id = "oppo_find_x8_pro",
            manufacturer = "OPPO",
            model = "Find X8 Pro",
            category = "Pro",
            osCompatibilityTarget = "Android 15 (ColorOS 15)",
            physicalWidthPx = 1264,
            physicalHeightPx = 2780,
            viewportWidthDp = 421,
            viewportHeightDp = 927,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("WebGL2", "Touch", "HDR"),
            notes = "Slightly wider 421px mobile layout test."
        ),
        DevicePreset(
            id = "oppo_find_x7_ultra",
            manufacturer = "OPPO",
            model = "Find X7 Ultra",
            category = "Ultra",
            osCompatibilityTarget = "Android 14 (ColorOS 14)",
            physicalWidthPx = 1440,
            physicalHeightPx = 3168,
            viewportWidthDp = 412,
            viewportHeightDp = 906,
            pixelRatio = 3.5f,
            supportedCapabilities = listOf("WebGL2", "Touch", "Wide Color"),
            notes = "Premium LTPO AMOLED flagship profile."
        ),
        // Vivo
        DevicePreset(
            id = "vivo_x200_pro",
            manufacturer = "Vivo",
            model = "Vivo X200 Pro",
            category = "Pro",
            osCompatibilityTarget = "Android 15 (Funtouch OS 15)",
            physicalWidthPx = 1260,
            physicalHeightPx = 2800,
            viewportWidthDp = 420,
            viewportHeightDp = 933,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("WebGL2", "Touch", "HDR"),
            notes = "1.5K flagship LTPO display check."
        ),
        DevicePreset(
            id = "vivo_x100_pro",
            manufacturer = "Vivo",
            model = "Vivo X100 Pro",
            category = "Pro",
            osCompatibilityTarget = "Android 14 (Funtouch OS 14)",
            physicalWidthPx = 1260,
            physicalHeightPx = 2800,
            viewportWidthDp = 420,
            viewportHeightDp = 933,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("WebGL2", "Touch"),
            notes = "Balanced 3x DPR Asian flagship preset."
        ),
        // Huawei
        DevicePreset(
            id = "hw_pura_70_ultra",
            manufacturer = "Huawei",
            model = "Pura 70 Ultra",
            category = "Ultra",
            osCompatibilityTarget = "HarmonyOS / Android Compat",
            physicalWidthPx = 1260,
            physicalHeightPx = 2844,
            viewportWidthDp = 420,
            viewportHeightDp = 948,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("WebGL2", "Touch", "LTPO"),
            notes = "Compatibility layout profile without HMS services."
        ),
        DevicePreset(
            id = "hw_mate_60_pro",
            manufacturer = "Huawei",
            model = "Mate 60 Pro",
            category = "Pro",
            osCompatibilityTarget = "HarmonyOS / Android Compat",
            physicalWidthPx = 1260,
            physicalHeightPx = 2720,
            viewportWidthDp = 420,
            viewportHeightDp = 907,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("WebGL2", "Touch"),
            notes = "Wide-screen HarmonyOS viewport check."
        ),
        // Sony
        DevicePreset(
            id = "sony_xperia_1_vi",
            manufacturer = "Sony",
            model = "Xperia 1 VI",
            category = "Flagship",
            osCompatibilityTarget = "Android 15 (Xperia UI)",
            physicalWidthPx = 1080,
            physicalHeightPx = 2340,
            viewportWidthDp = 411,
            viewportHeightDp = 891,
            pixelRatio = 2.625f,
            supportedCapabilities = listOf("WebGL2", "Touch", "HDR", "Pro Media"),
            notes = "19.5:9 FHD+ creator flagship display."
        ),
        DevicePreset(
            id = "sony_xperia_1_v",
            manufacturer = "Sony",
            model = "Xperia 1 V",
            category = "Flagship",
            osCompatibilityTarget = "Android 14 (Xperia UI)",
            physicalWidthPx = 1644,
            physicalHeightPx = 3840,
            viewportWidthDp = 411,
            viewportHeightDp = 960,
            pixelRatio = 4.0f,
            supportedCapabilities = listOf("WebGL2", "Touch", "4K High DPR"),
            notes = "4.0x high-density image/srcset testing profile."
        ),
        // Motorola
        DevicePreset(
            id = "moto_edge_50_ultra",
            manufacturer = "Motorola",
            model = "Edge 50 Ultra",
            category = "Ultra",
            osCompatibilityTarget = "Android 14 (Hello UI)",
            physicalWidthPx = 1220,
            physicalHeightPx = 2712,
            viewportWidthDp = 407,
            viewportHeightDp = 904,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("WebGL2", "Touch", "HDR"),
            notes = "Clean Android-style flagship preset."
        ),
        DevicePreset(
            id = "moto_razr_50_ultra",
            manufacturer = "Motorola",
            model = "Razr 50 Ultra",
            category = "Foldable",
            osCompatibilityTarget = "Android 14 (Hello UI)",
            physicalWidthPx = 1080,
            physicalHeightPx = 2640,
            viewportWidthDp = 360,
            viewportHeightDp = 880,
            pixelRatio = 3.0f,
            supportedCapabilities = listOf("WebGL2", "Touch", "Tall Foldable"),
            notes = "Compact 360px width breakpoint test."
        )
    )

    fun byManufacturer(manufacturer: String): List<DevicePreset> =
        presets.filter { it.manufacturer.equals(manufacturer, ignoreCase = true) }

    fun find(manufacturer: String, model: String): DevicePreset? =
        presets.firstOrNull {
            it.manufacturer.equals(manufacturer, ignoreCase = true) &&
                it.model.equals(model, ignoreCase = true)
        }
}
