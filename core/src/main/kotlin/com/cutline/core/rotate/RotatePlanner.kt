package com.cutline.core.rotate

/**
 * Pure-Kotlin Rotate & Flip planning (Phase 3) — no Android dependencies,
 * fully unit-testable on the JVM.
 *
 * Canonical order (preview == export, Android == web), matching Media3's
 * `ScaleAndRotateTransformation` (`postScale` then `postRotate`):
 * source display rotation (metadata, renderer-applied) → **flip first** →
 * **rotate second**.
 *
 * UI quarter-turns count **clockwise** (gallery convention). Media3's
 * ScaleAndRotateTransformation rotation is counterclockwise, so the Android
 * exporter converts via [sartRotationDegrees]; web CSS `rotate()` is
 * clockwise-positive and uses the quarters directly.
 *
 * Pixel-bake policy: flips and odd-dim sources always bake (their scale
 * factors differ from ±1-unit). A pure rotation on an already-even source
 * may take Transformer's lossless metadata shortcut — validation therefore
 * accepts either candidate coded size ([expectedCodedSizes]) while the UI
 * always shows display dims ([effectiveSize]).
 */
object RotatePlanner {

    data class TransformState(
        val quarterTurns: Int = 0,
        val flipHorizontal: Boolean = false,
        val flipVertical: Boolean = false
    ) {
        val normalizedQuarters: Int get() = normalizeQuarters(quarterTurns)
        val isIdentity: Boolean
            get() = normalizedQuarters == 0 && !flipHorizontal && !flipVertical
    }

    data class Size(val width: Int, val height: Int)

    /** Signed scale factors for ScaleAndRotateTransformation (flip signs applied). */
    data class ScaleFactors(val scaleX: Float, val scaleY: Float)

    fun normalizeQuarters(quarters: Int): Int = ((quarters % 4) + 4) % 4

    fun isUsableSize(width: Int, height: Int): Boolean = width > 0 && height > 0

    /**
     * Display dims for coded dims under a metadata rotation. Mirrors
     * TransformerUtil: swap when `rotationDegrees % 180 != 0`.
     */
    fun displaySize(codedWidth: Int, codedHeight: Int, metadataRotationDegrees: Int): Size {
        val normalized = ((metadataRotationDegrees % 360) + 360) % 360
        return if (normalized % 180 != 0) Size(codedHeight, codedWidth)
        else Size(codedWidth, codedHeight)
    }

    /** Floors to the nearest even value, minimum 2 (yuv420 encoder safety). */
    fun evenFloor(value: Int): Int = maxOf(2, value - (value % 2))

    /** Display dims after [state], even-floored. Input must be display dims. */
    fun effectiveSize(displayWidth: Int, displayHeight: Int, state: TransformState): Size {
        val odd = state.normalizedQuarters % 2 == 1
        val rawW = if (odd) displayHeight else displayWidth
        val rawH = if (odd) displayWidth else displayHeight
        return Size(evenFloor(rawW), evenFloor(rawH))
    }

    /**
     * Both coded-size outcomes the exporter may legitimately produce:
     * the baked effective size, and (metadata-shortcut path) the input's
     * coded size. Validation accepts either; identical when they coincide.
     */
    fun expectedCodedSizes(
        codedWidth: Int,
        codedHeight: Int,
        metadataRotationDegrees: Int,
        state: TransformState
    ): List<Size> {
        val display = displaySize(codedWidth, codedHeight, metadataRotationDegrees)
        val baked = effectiveSize(display.width, display.height, state)
        val coded = Size(codedWidth, codedHeight)
        return if (baked == coded) listOf(baked) else listOf(baked, coded)
    }

    /**
     * Scale factors (with flip signs) for ScaleAndRotateTransformation,
     * computed from *display* dims. Magnitudes floor each axis to even
     * (≤ 1.0): after the quarter turn, output width derives from display
     * height on odd turns and from display width on even turns, so both
     * magnitudes are needed in all cases. Flips make scale != 1 (baked
     * path); pure rotations on even sources keep exactly ±1 (metadata
     * shortcut allowed, see class doc).
     */
    fun scaleFactors(displayWidth: Int, displayHeight: Int, state: TransformState): ScaleFactors {
        val magX = evenScale(displayWidth)
        val magY = evenScale(displayHeight)
        return ScaleFactors(
            scaleX = (if (state.flipHorizontal) -1f else 1f) * magX,
            scaleY = (if (state.flipVertical) -1f else 1f) * magY
        )
    }

    private fun evenScale(dim: Int): Float =
        if (dim <= 0) 1f else evenFloor(dim).toFloat() / dim.toFloat()

    /** Counterclockwise degrees for ScaleAndRotateTransformation from clockwise UI quarters. */
    fun sartRotationDegrees(state: TransformState): Float =
        ((360 - state.normalizedQuarters * 90) % 360).toFloat()

    /** Human-readable state for the readout line, e.g. "90° CW · Flip H". */
    fun describe(state: TransformState): String {
        if (state.isIdentity) return "Original orientation"
        val parts = mutableListOf<String>()
        val quarters = state.normalizedQuarters
        if (quarters != 0) parts += "${quarters * 90}° CW"
        if (state.flipHorizontal) parts += "Flip H"
        if (state.flipVertical) parts += "Flip V"
        return parts.joinToString(" · ")
    }

    /** Deterministic output name: `<base>_rotated.mp4` (base already sanitized). */
    fun outputFileName(baseName: String): String = "${baseName}_rotated.mp4"
}
