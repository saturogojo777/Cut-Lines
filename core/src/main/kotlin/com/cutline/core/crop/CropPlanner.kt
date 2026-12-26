package com.cutline.core.crop

import kotlin.math.roundToInt

/**
 * Pure-Kotlin Crop & Resize planning (Phase 4) — no Android dependencies,
 * fully unit-testable on the JVM.
 *
 * Geometry pipeline (identical on Android preview, Android export, web):
 * UI crop rect is normalized `0..1` (y-down, relative to the
 * rotation-applied display frame) → Media3 NDC for the `Crop` effect
 * (y-up: −1 = left/bottom edge, +1 = right/top edge; constructor order is
 * `(left, right, bottom, top)`) → cropped pixels → output frame via
 * `Presentation` layout (Fit / Fill / Stretch) at the chosen resolution.
 *
 * Output frames are always even (min 2×2) for yuv420 encoder safety, and
 * resolution presets never upscale (see [outputSize]).
 */
object CropPlanner {

    /** Normalized UI crop rect: fractions of display dims, y-down from top. */
    data class CropRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
        val aspect: Float get() = if (height > 0f) width / height else 1f

        companion object {
            val FULL = CropRect(0f, 0f, 1f, 1f)
        }
    }

    /** Media3 `Crop` constructor values, in constructor order (left, right, bottom, top). */
    data class NdcCrop(val left: Float, val right: Float, val bottom: Float, val top: Float)

    data class Size(val width: Int, val height: Int)

    enum class AspectPreset { FREE, ORIGINAL, PORTRAIT_9_16, LANDSCAPE_16_9, SQUARE_1_1, STANDARD_4_3 }

    /** How the cropped image is mapped into the output frame (Presentation layouts). */
    enum class LayoutMode { FIT, FILL, STRETCH }

    enum class ResolutionPreset { ORIGINAL, P1080, P720, P480 }

    sealed interface CropResult {
        data class Ok(val plan: CropPlan) : CropResult
        data class Invalid(val reason: String) : CropResult
    }

    data class CropPlan(
        val rect: CropRect,
        val ndc: NdcCrop,
        val croppedPx: Size,
        val output: Size,
        val layout: LayoutMode,
        val resolution: ResolutionPreset
    )

    /** Smallest crop the exporter accepts, per axis, in source-display pixels. */
    const val MIN_CROP_PX = 16

    /** Smallest crop fraction the drag UI allows (planner px guard still applies). */
    const val MIN_CROP_FRACTION = 0.02f

    fun isUsableSize(width: Int, height: Int): Boolean = width > 0 && height > 0

    /** Floors to the nearest even value, minimum 2 (yuv420 encoder safety). */
    fun evenFloor(value: Int): Int = maxOf(2, value - (value % 2))

    /** Clamps edges into 0..1 and orders left<right, top<bottom; enforces a min fraction. */
    fun clampRect(rect: CropRect, minFraction: Float = MIN_CROP_FRACTION): CropRect {
        val min = minFraction.coerceIn(0f, 1f)
        var left = rect.left.coerceIn(0f, 1f)
        var top = rect.top.coerceIn(0f, 1f)
        var right = rect.right.coerceIn(0f, 1f)
        var bottom = rect.bottom.coerceIn(0f, 1f)
        if (right < left) { val t = left; left = right; right = t }
        if (bottom < top) { val t = top; top = bottom; bottom = t }
        if (right - left < min) {
            right = left + min
            if (right > 1f) { right = 1f; left = (1f - min).coerceAtLeast(0f) }
        }
        if (bottom - top < min) {
            bottom = top + min
            if (bottom > 1f) { bottom = 1f; top = (1f - min).coerceAtLeast(0f) }
        }
        return CropRect(left, top, right, bottom)
    }

    /** Target pixel aspect (w/h) for a preset; null = unlocked (Free/Custom). */
    fun aspectFor(preset: AspectPreset, displayWidth: Int, displayHeight: Int): Float? =
        when (preset) {
            AspectPreset.FREE -> null
            AspectPreset.ORIGINAL ->
                if (isUsableSize(displayWidth, displayHeight)) {
                    displayWidth.toFloat() / displayHeight.toFloat()
                } else {
                    null
                }
            AspectPreset.PORTRAIT_9_16 -> 9f / 16f
            AspectPreset.LANDSCAPE_16_9 -> 16f / 9f
            AspectPreset.SQUARE_1_1 -> 1f
            AspectPreset.STANDARD_4_3 -> 4f / 3f
        }

    /**
     * Re-fits [rect] to a pixel [aspect] (w/h), center-anchored and clamped
     * inside the frame. Shrinks the longer side; never grows the rect.
     */
    fun fitRectToAspect(
        rect: CropRect,
        aspect: Float,
        displayWidth: Int,
        displayHeight: Int
    ): CropRect {
        if (aspect <= 0f || !isUsableSize(displayWidth, displayHeight)) return clampRect(rect)
        // Fraction-space aspect: rectW/rectH = aspect * displayH/displayW.
        val target = aspect * displayHeight.toFloat() / displayWidth.toFloat()
        val cx = (rect.left + rect.right) / 2f
        val cy = (rect.top + rect.bottom) / 2f
        var w = rect.width.coerceIn(0f, 1f)
        var h = rect.height.coerceIn(0f, 1f)
        if (w <= 0f || h <= 0f) { w = 1f; h = 1f }
        if (w / h > target) w = h * target else h = w / target
        if (w > 1f) { w = 1f; h = w / target }
        if (h > 1f) { h = 1f; w = h * target }
        val left = (cx - w / 2f).coerceIn(0f, (1f - w).coerceAtLeast(0f))
        val top = (cy - h / 2f).coerceIn(0f, (1f - h).coerceAtLeast(0f))
        return CropRect(left, top, left + w, top + h)
    }

    /** UI rect (y-down) → Media3 NDC (y-up). Full frame maps to (-1, 1, -1, 1). */
    fun toNdc(rect: CropRect): NdcCrop = NdcCrop(
        left = 2f * rect.left - 1f,
        right = 2f * rect.right - 1f,
        bottom = 1f - 2f * rect.bottom,
        top = 1f - 2f * rect.top
    )

    /** Cropped pixel dims in source-display space (rounded like Crop.configure). */
    fun croppedPixels(rect: CropRect, displayWidth: Int, displayHeight: Int): Size = Size(
        width = (rect.width * displayWidth).roundToInt(),
        height = (rect.height * displayHeight).roundToInt()
    )

    /**
     * Output frame dims for a crop of [croppedPx]:
     * - ORIGINAL: even-floored crop dims.
     * - Presets: canonical frame (1920×1080 / 1280×720 / 854×480), swapped
     *   when the crop is portrait, uniformly scaled down so its long edge
     *   never exceeds the crop's — presets never upscale. Even-floored.
     */
    fun outputSize(croppedPx: Size, preset: ResolutionPreset): Size {
        if (preset == ResolutionPreset.ORIGINAL) {
            return Size(evenFloor(croppedPx.width), evenFloor(croppedPx.height))
        }
        val (baseW, baseH) = when (preset) {
            ResolutionPreset.P1080 -> 1920 to 1080
            ResolutionPreset.P720 -> 1280 to 720
            ResolutionPreset.P480 -> 854 to 480
            ResolutionPreset.ORIGINAL -> error("unreachable")
        }
        val portrait = croppedPx.height > croppedPx.width
        val boxW = if (portrait) baseH else baseW
        val boxH = if (portrait) baseW else baseH
        val cropLong = maxOf(croppedPx.width, croppedPx.height).toFloat()
        val boxLong = maxOf(boxW, boxH).toFloat()
        val scale = if (boxLong > 0f) minOf(1f, cropLong / boxLong) else 1f
        return Size(
            width = evenFloor((boxW * scale).roundToInt()),
            height = evenFloor((boxH * scale).roundToInt())
        )
    }

    /**
     * Full plan: clamps the rect, enforces the min-crop guard, converts to
     * NDC, and computes the exact output frame. [displayWidth]/[displayHeight]
     * are rotation-applied display dims.
     */
    fun plan(
        rect: CropRect,
        displayWidth: Int,
        displayHeight: Int,
        resolution: ResolutionPreset,
        layout: LayoutMode
    ): CropResult {
        if (!isUsableSize(displayWidth, displayHeight)) {
            return CropResult.Invalid("Can't read this video's dimensions — it may be unsupported")
        }
        val clamped = clampRect(rect)
        val cropPx = croppedPixels(clamped, displayWidth, displayHeight)
        if (cropPx.width < MIN_CROP_PX || cropPx.height < MIN_CROP_PX) {
            return CropResult.Invalid(
                "Crop is too small — minimum $MIN_CROP_PX\u00D7$MIN_CROP_PX px. Make the selection bigger."
            )
        }
        return CropResult.Ok(
            CropPlan(
                rect = clamped,
                ndc = toNdc(clamped),
                croppedPx = cropPx,
                output = outputSize(cropPx, resolution),
                layout = layout,
                resolution = resolution
            )
        )
    }

    fun aspectLabel(preset: AspectPreset): String = when (preset) {
        AspectPreset.FREE -> "Free"
        AspectPreset.ORIGINAL -> "Original"
        AspectPreset.PORTRAIT_9_16 -> "9:16"
        AspectPreset.LANDSCAPE_16_9 -> "16:9"
        AspectPreset.SQUARE_1_1 -> "1:1"
        AspectPreset.STANDARD_4_3 -> "4:3"
    }

    /**
     * Fraction of the cropped width/height that remains visible in the
     * output frame, centered. Only FILL trims (scale-to-cover): a crop
     * wider than the output frame loses its sides, a taller crop loses
     * top/bottom. FIT keeps everything (bars appear instead) and STRETCH
     * keeps everything (distorted), so both return (1, 1). The preview
     * overlay uses this to show — honestly — which part FILL will cut.
     */
    fun visibleFractions(
        cropWidthPx: Int,
        cropHeightPx: Int,
        outputWidth: Int,
        outputHeight: Int,
        layout: LayoutMode
    ): Pair<Float, Float> {
        if (layout != LayoutMode.FILL) return 1f to 1f
        if (cropWidthPx <= 0 || cropHeightPx <= 0 || outputWidth <= 0 || outputHeight <= 0) {
            return 1f to 1f
        }
        val cropAspect = cropWidthPx.toFloat() / cropHeightPx.toFloat()
        val outputAspect = outputWidth.toFloat() / outputHeight.toFloat()
        return if (cropAspect > outputAspect) {
            (outputAspect / cropAspect).coerceIn(0f, 1f) to 1f
        } else {
            1f to (cropAspect / outputAspect).coerceIn(0f, 1f)
        }
    }

    /** Plain-language explanation of a layout mode, shown under the pills. */
    fun layoutHint(mode: LayoutMode): String = when (mode) {
        LayoutMode.FIT ->
            "Everything will be visible — if your crop is wider or taller " +
                "than the frame, empty bars will appear on the sides."
        LayoutMode.FILL ->
            "Only the middle part will be visible — the side edges will be " +
                "cut off. The cut-off area is dimmed in the preview."
        LayoutMode.STRETCH ->
            "The whole picture will stretch to fill the frame — faces may " +
                "look stretched or squashed."
    }

    fun layoutLabel(mode: LayoutMode): String = when (mode) {
        LayoutMode.FIT -> "Fit"
        LayoutMode.FILL -> "Fill"
        LayoutMode.STRETCH -> "Stretch"
    }

    fun resolutionLabel(preset: ResolutionPreset): String = when (preset) {
        ResolutionPreset.ORIGINAL -> "Original"
        ResolutionPreset.P1080 -> "1080p"
        ResolutionPreset.P720 -> "720p"
        ResolutionPreset.P480 -> "480p"
    }

    fun isDefaultState(
        rect: CropRect,
        aspect: AspectPreset,
        layout: LayoutMode,
        resolution: ResolutionPreset
    ): Boolean =
        layout == LayoutMode.FIT &&
            resolution == ResolutionPreset.ORIGINAL &&
            aspect == AspectPreset.FREE &&
            rect.left <= 0.001f && rect.top <= 0.001f &&
            rect.right >= 0.999f && rect.bottom >= 0.999f

    /** Deterministic output name: `<base>_cropped.mp4` (base already sanitized). */
    fun outputFileName(baseName: String): String = "${baseName}_cropped.mp4"
}
