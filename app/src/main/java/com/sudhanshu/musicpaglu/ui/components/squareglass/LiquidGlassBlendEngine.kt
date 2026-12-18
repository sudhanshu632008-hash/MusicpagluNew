package com.sudhanshu.musicpaglu.ui.components.squareglass

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import com.sudhanshu.musicpaglu.ui.components.backdrop.Backdrop
import com.sudhanshu.musicpaglu.ui.components.backdrop.BackdropEffectScope
import com.sudhanshu.musicpaglu.ui.components.backdrop.RuntimeShader
import com.sudhanshu.musicpaglu.ui.components.backdrop.asAndroidRuntimeShader
import com.sudhanshu.musicpaglu.ui.components.backdrop.drawBackdrop
import com.sudhanshu.musicpaglu.ui.components.backdrop.effects.blur
import com.sudhanshu.musicpaglu.ui.components.backdrop.effects.effect
import com.sudhanshu.musicpaglu.ui.components.backdrop.internal.RuntimeShaderEffect
import com.sudhanshu.musicpaglu.ui.components.backdrop.isRenderEffectSupported
import com.sudhanshu.musicpaglu.ui.components.backdrop.isRuntimeShaderSupported
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.settings.AppSettings
import com.sudhanshu.musicpaglu.data.settings.CustomizationSettings
import com.sudhanshu.musicpaglu.ui.components.LocalGlassFollowsOptions
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Runtime availability guard for Square's AGSL Liquid Glass metaball shader.
 * Safely disables itself for the process if a GPU driver refuses the shader.
 */
object LiquidGlassRenderer {
    private var available by mutableStateOf(true)

    val enabled: Boolean
        get() = available && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun unavailable(error: Throwable) {
        if (available) {
            android.util.Log.w("MusicPagluGlass", "Liquid Glass blend unavailable on this GPU; falling back", error)
            available = false
        }
    }
}

@Immutable
data class GlassShadowLayer(
    val alpha: Float,
    val blurRadius: Float,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
)

enum class GlassLensModel { Spherical, Paraxial }
enum class GlassBodyMode { Adaptive, Clear }

@Immutable
data class LiquidGlassSettings(
    val visibility: Float = 1f,
    val glassColor: Color = Color(255, 255, 255, 0),
    val thickness: Float = 20f,
    val blur: Float = 5f,
    val chromaticAberration: Float = 0.01f,
    val lightAngle: Float = DEFAULT_LIGHT_ANGLE,
    val lightIntensity: Float = 0.5f,
    val ambientStrength: Float = 0f,
    val ambientRim: Float = 0f,
    val fresnelStrength: Float = 1.15f,
    val refractiveIndex: Float = 1.26f,
    val saturation: Float = 1.5f,
    val shadowElevation: Float = 1f,
    val whitenStrength: Float = 0f,
    val whitenGated: Boolean = true,
    val edgeAbsorption: Float = 0f,
    val rimShade: Float = 0f,
    val rimShadeEnds: Float = 0.2f,
    val rimLight: Float = 0f,
    val bodyShade: Float = 0f,
    val lensModel: GlassLensModel = GlassLensModel.Spherical,
    val bodyMode: GlassBodyMode = GlassBodyMode.Adaptive,
    val pinchStrength: Float = 0f,
    val frost: Float = 0f,
    val frostOpacity: Float = 1f,
    val frostClamp: Float = 0f,
    val frostWeight: Float = 1f,
    val blurWeight: Float = 1f,
    val shadow: List<GlassShadowLayer>? = null,
) {
    val effectiveShadow: List<GlassShadowLayer>
        get() {
            shadow?.let { list -> return list.map { it.copy(alpha = it.alpha * visibility) } }
            val e = effectiveShadowElevation
            if (e <= 0f) return emptyList()
            return listOf(
                GlassShadowLayer(alpha = (0.06f * e).coerceIn(0f, 1f), blurRadius = 8f * e, offsetY = 2f * e),
                GlassShadowLayer(alpha = (0.02f * e).coerceIn(0f, 1f), blurRadius = 2f * e, offsetY = 1f * e),
            )
        }

    val effectiveGlassColor: Color get() = glassColor.copy(alpha = glassColor.alpha * visibility)
    val effectiveThickness: Float get() = thickness * visibility
    val effectiveBlur: Float get() = blur * visibility
    val effectiveChromaticAberration: Float get() = chromaticAberration * visibility
    val effectiveLightIntensity: Float get() = lightIntensity * visibility
    val effectiveFresnelStrength: Float get() = fresnelStrength * visibility
    val effectiveAmbientRim: Float get() = ambientRim * visibility
    val effectiveAmbientStrength: Float get() = ambientStrength * visibility
    val effectiveShadowElevation: Float get() = shadowElevation * visibility
    val effectiveWhitenStrength: Float get() = whitenStrength * visibility
    val effectiveEdgeAbsorption: Float get() = edgeAbsorption * visibility
    val effectiveRimShade: Float get() = rimShade * visibility
    val effectiveRimLight: Float get() = rimLight * visibility
    val effectiveBodyShade: Float get() = bodyShade * visibility
    val effectiveSaturation: Float get() = 1f + (saturation - 1f) * visibility
    val effectiveRefractiveIndex: Float get() = 1f + (refractiveIndex - 1f) * visibility
    val effectiveFrost: Float get() = frost * visibility

    companion object {
        const val DEFAULT_LIGHT_ANGLE = (0.75 * 3.14159265358979).toFloat()
        const val FROST_GHOST_MAX_SIGMA = 2.4f

        val Ios27Light = LiquidGlassSettings(
            glassColor = Color(0x87F8F8F8),
            saturation = 2.1f,
            blur = 0.6f,
            blurWeight = 0.8f,
            frost = 0f,
            thickness = 32f,
            refractiveIndex = 1.24f,
            lensModel = GlassLensModel.Paraxial,
            lightAngle = (Math.PI / 2).toFloat(),
            lightIntensity = 0f,
            fresnelStrength = 0f,
            chromaticAberration = 0.015f,
            edgeAbsorption = 0.035f,
            rimShade = 1f,
            rimLight = 1f,
            shadow = listOf(GlassShadowLayer(alpha = 4f / 255f, blurRadius = 10f, offsetY = 7f)),
        )

        val Ios27Dark = LiquidGlassSettings(
            glassColor = Color(0x1FFFFFFF),
            saturation = 1.4f,
            blur = 0.6f,
            blurWeight = 2.5f,
            frost = 0f,
            thickness = 32f,
            refractiveIndex = 1.24f,
            lensModel = GlassLensModel.Paraxial,
            lightAngle = (-Math.PI / 2).toFloat(),
            lightIntensity = 0f,
            fresnelStrength = 0f,
            chromaticAberration = 0.015f,
            edgeAbsorption = 0.035f,
            rimShade = 1f,
            rimShadeEnds = 0f,
            rimLight = 1.25f,
            bodyShade = 0.28f,
            shadowElevation = 0f,
        )
    }
}

enum class LiquidShapeType(val shaderIndex: Float) { Squircle(1f), Oval(2f), RoundedRectangle(3f) }

@Immutable
data class LiquidShape(
    val type: LiquidShapeType,
    val bounds: Rect,
    val cornerRadius: Float,
    val bottomCornerRadius: Float = cornerRadius,
)

@Immutable
data class GlassTouch(val position: Offset, val intensity: Float)

@Immutable
class GlassGroupFrame(
    val shapes: List<LiquidShape>,
    val blendPx: Float,
    val touch: GlassTouch?,
)

@Stable
class GlassGroupMember(
    internal val press: GlassPressState?,
) {
    var coordinates: LayoutCoordinates? by mutableStateOf(null, androidx.compose.runtime.neverEqualPolicy())
    var cornerRadiusPx: Float? = null
    /** Draw-time visibility gate so hidden/minimizing pills never leave ghost blobs in the dock blend group. */
    var isVisible: () -> Boolean = { true }
}

@Stable
class GlassBlendGroupState {
    internal val members = mutableStateListOf<GlassGroupMember>()
    internal var surface: LayoutCoordinates? by mutableStateOf(null)
    internal var blendPx = 0f

    fun draws(member: GlassGroupMember): Boolean {
        val index = members.indexOf(member)
        return index in 0 until LiquidGlassShader.MAX_SHAPES
    }

    fun register(member: GlassGroupMember) {
        if (member !in members) members += member
    }

    fun unregister(member: GlassGroupMember) {
        members -= member
    }

    internal fun hasVisibleMember(): Boolean {
        val s = surface ?: return false
        if (!s.isAttached) return false
        for (member in members) {
            if (member.isVisible() && member.coordinates?.isAttached == true) return true
        }
        return false
    }

    internal fun frame(): GlassGroupFrame {
        val surface = surface
        val shapes = ArrayList<LiquidShape>(LiquidGlassShader.MAX_SHAPES)
        var touch: GlassTouch? = null
        val resting = ArrayList<Rect>(LiquidGlassShader.MAX_SHAPES)
        if (surface != null && surface.isAttached) {
            for (member in members.take(LiquidGlassShader.MAX_SHAPES)) {
                if (!member.isVisible()) continue
                val coordinates = member.coordinates ?: continue
                if (!coordinates.isAttached) continue
                val origin = surface.localPositionOf(coordinates, Offset.Zero)
                val size = coordinates.size
                val local = member.press?.stretchedBounds()
                    ?: Rect(0f, 0f, size.width.toFloat(), size.height.toFloat())
                val bounds = local.translate(origin)
                resting += Rect(origin, Size(size.width.toFloat(), size.height.toFloat()))
                if (bounds.width <= 0f || bounds.height <= 0f) continue
                val restingShort = minOf(size.width, size.height).toFloat()
                val growth = if (restingShort > 0f) minOf(bounds.width, bounds.height) / restingShort else 1f
                val radius = ((member.cornerRadiusPx ?: Float.MAX_VALUE) * growth)
                    .coerceAtMost(minOf(bounds.width, bounds.height) / 2f)
                shapes += LiquidShape(LiquidShapeType.RoundedRectangle, bounds, radius)
                val press = member.press
                if (press != null && press.touchIntensity > (touch?.intensity ?: 0f)) {
                    touch = GlassTouch(origin + press.mapToParent(press.touchPosition), press.touchIntensity)
                }
            }
        }
        var narrowest = Float.POSITIVE_INFINITY
        for (i in resting.indices) for (j in i + 1 until resting.size) {
            narrowest = minOf(narrowest, gapBetween(resting[i], resting[j]))
        }
        // Keep shapes cleanly distinct at rest; as one inflates or stretches
        // toward its neighbour, the gap enters [blendPx] and melts like drops.
        val activeBlend = if (narrowest.isFinite()) minOf(blendPx, narrowest.coerceAtLeast(0f)) else blendPx
        return GlassGroupFrame(shapes, activeBlend, touch)
    }
}

private fun gapBetween(a: Rect, b: Rect): Float {
    val dx = maxOf(0f, maxOf(a.left - b.right, b.left - a.right))
    val dy = maxOf(0f, maxOf(a.top - b.bottom, b.top - a.bottom))
    return sqrt(dx * dx + dy * dy)
}

val LocalGlassBlendGroup = staticCompositionLocalOf<GlassBlendGroupState?> { null }

private val GroupHeadroom = 24.dp
private const val BLEND_RESOLUTION_SCALE = 0.50f

/**
 * Square's LiquidGlassBlendGroup for Music Paglu:
 * Renders neighbouring glass controls in a single AGSL smooth-union pass so
 * that when icons/pills swell under a finger or slide close to each other,
 * they bridge and melt together like liquid drops and pinch cleanly apart on release.
 */
@Composable
fun GlassBlendGroup(
    backdrop: Backdrop,
    dark: Boolean,
    modifier: Modifier = Modifier,
    blend: Dp = 24.dp,
    blurDp: Dp = 10.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val active = enabled && LiquidGlassRenderer.enabled && isRenderEffectSupported() && isRuntimeShaderSupported()
    if (!active) {
        Box(modifier, content = content)
        return
    }
    val state = remember { GlassBlendGroupState() }
    val density = LocalDensity.current
    state.blendPx = with(density) { blend.toPx() }
    val followsOptions = LocalGlassFollowsOptions.current
    val clearStyle by CustomizationSettings.clearGlassStyle.collectAsStateWithLifecycle()
    val glassQuality by AppSettings.glassQuality.collectAsStateWithLifecycle()
    val options = CustomizationSettings.glassOptions(clear = clearStyle, dark = dark)
    val userTransparency by options.transparency.collectAsStateWithLifecycle()
    val userBlurDp by options.blur.collectAsStateWithLifecycle()
    val userSaturation by options.saturation.collectAsStateWithLifecycle()
    val userDarkness by options.darkness.collectAsStateWithLifecycle()
    val pickedTint by options.tint.collectAsStateWithLifecycle()
    val followsArtwork by CustomizationSettings.ambientFollowsArtwork.collectAsStateWithLifecycle()
    val dynamicSongColor = com.sudhanshu.musicpaglu.ui.components.LocalAmbientAccent.current
        ?: com.sudhanshu.musicpaglu.ui.theme.LocalNowPlayingTint.current
    val isNeutralDefault = pickedTint == com.sudhanshu.musicpaglu.ui.components.GlassTint.themeNeutral(dark)
    val resolvedTint = when {
        pickedTint == com.sudhanshu.musicpaglu.ui.components.GlassTint.SONG -> dynamicSongColor
        isNeutralDefault && followsArtwork && dynamicSongColor != null -> dynamicSongColor
        else -> pickedTint.color()
    }
    val hasDynamicTint = resolvedTint != null &&
        (pickedTint == com.sudhanshu.musicpaglu.ui.components.GlassTint.SONG || (isNeutralDefault && followsArtwork && dynamicSongColor != null))
    val backdropFloor = androidx.compose.material3.MaterialTheme.colorScheme.background

    val baseSettings = if (dark) LiquidGlassSettings.Ios27Dark else LiquidGlassSettings.Ios27Light
    val effectiveBlurDp = if (followsOptions) userBlurDp.coerceAtLeast(0f).dp else blurDp
    val effectiveScale = glassQuality.scaleFor(BLEND_RESOLUTION_SCALE)
    val settings = remember(
        baseSettings,
        followsOptions,
        clearStyle,
        dark,
        userTransparency,
        userSaturation,
        userDarkness,
        resolvedTint,
        hasDynamicTint,
        effectiveBlurDp,
    ) {
        val baseColor = baseSettings.glassColor
        if (!followsOptions && !hasDynamicTint) {
            baseSettings
        } else {
            val opacity = (1f - userTransparency).coerceIn(0f, 1f)
            val tinted = if (resolvedTint != null) {
                val anchor = if (hasDynamicTint && dark) Color(0xFF141418) else baseColor
                val mix = when {
                    hasDynamicTint && dark -> 0.78f
                    hasDynamicTint -> 0.45f
                    dark -> 0.38f
                    else -> 0.28f
                }
                Color(
                    red = anchor.red * (1f - mix) + resolvedTint.red * mix,
                    green = anchor.green * (1f - mix) + resolvedTint.green * mix,
                    blue = anchor.blue * (1f - mix) + resolvedTint.blue * mix,
                    alpha = baseColor.alpha,
                )
            } else {
                baseColor
            }
            val safeAlpha = if (dark) {
                val baseA = if (hasDynamicTint) (0.24f + opacity * 0.24f) else (baseColor.alpha + opacity * 0.28f)
                baseA.coerceIn(0.14f, 0.50f)
            } else {
                val baseA = if (hasDynamicTint) (0.34f + opacity * 0.30f) else (baseColor.alpha * (0.72f + opacity * 0.50f))
                baseA.coerceIn(0.32f, 0.78f)
            }
            baseSettings.copy(
                glassColor = tinted.copy(alpha = safeAlpha),
                saturation = userSaturation.coerceIn(0.5f, 2.4f),
                blur = (effectiveBlurDp.value / 16f).coerceIn(0f, 2.0f),
                bodyMode = if (clearStyle) GlassBodyMode.Clear else GlassBodyMode.Adaptive,
                bodyShade = if (dark) (baseSettings.bodyShade + userDarkness * 0.26f).coerceIn(0f, 0.60f) else 0f,
            )
        }
    }
    val zeroShape = remember { RoundedCornerShape(0.dp) }

    Box(modifier) {
        Box(
            Modifier
                .matchParentSize()
                .layout { measurable, constraints ->
                    val pad = GroupHeadroom.roundToPx()
                    val placeable = measurable.measure(
                        Constraints.fixed(constraints.maxWidth + 2 * pad, constraints.maxHeight + 2 * pad),
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place(-pad, -pad)
                    }
                }
                .onGloballyPositioned { state.surface = it }
                .drawWithContent { if (state.hasVisibleMember()) drawContent() }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { zeroShape },
                    onDrawBackdrop = { draw ->
                        drawRect(backdropFloor)
                        draw()
                    },
                    effects = {
                        val gf = state.frame()
                        if (gf.shapes.isNotEmpty()) {
                            if (effectiveBlurDp > 0.dp) blur(effectiveBlurDp.toPx())
                            liquidGlassMaterial(
                                settings = settings,
                                touchPosition = gf.touch?.position,
                                touchIntensity = gf.touch?.intensity ?: 0f,
                                groupShapes = gf.shapes,
                                blendPx = gf.blendPx,
                                groupShadow = !dark,
                                contentScale = effectiveScale,
                            )
                        }
                    },
                    highlight = null,
                    shadow = null,
                    backdropScale = effectiveScale,
                ),
        )
        CompositionLocalProvider(LocalGlassBlendGroup provides state) {
            content()
        }
    }
}

/**
 * Square's AGSL smooth-union metaball render pass adapted to Dial's [BackdropEffectScope].
 * Expects backdropScale = 1f so group shape coordinates match the effect layer 1:1.
 */
fun BackdropEffectScope.liquidGlassMaterial(
    settings: LiquidGlassSettings,
    touchPosition: Offset? = null,
    touchIntensity: Float = 0f,
    groupShapes: List<LiquidShape>? = null,
    blendPx: Float = 0f,
    groupShadow: Boolean = false,
    contentScale: Float = 1f,
) {
    if (!isRuntimeShaderSupported() || !LiquidGlassRenderer.enabled) return
    if (size.width <= 0f || size.height <= 0f) return

    // BackdropEffectScope.density is already scaled by contentScale inside Dial's backdrop.
    val dpr = density
    val scale = dpr / 3f
    val radius = (shape as? CornerBasedShape)
        ?.topStart?.toPx(size, this)
        ?.fastCoerceAtMost(size.minDimension / 2f)
        ?: (size.minDimension / 2f)

    val shader = runCatching {
        if (groupShapes == null) {
            obtainRuntimeShader("LiquidGlassOne", LiquidGlassShader.SOURCE_SINGLE_ONE)
        } else {
            obtainRuntimeShader("LiquidGlassSingle", LiquidGlassShader.SOURCE_SINGLE)
        }
    }.onFailure(LiquidGlassRenderer::unavailable).getOrNull() ?: return

    val left = padding
    val top = padding
    val width = size.width
    val height = size.height
    val shapeData = FloatArray(LiquidGlassShader.MAX_SHAPES * LiquidGlassShader.SHAPE_STRIDE)
    val scaledBlend = blendPx * contentScale
    val inflate = 3f + scaledBlend * 0.25f
    var geometryLeft = left
    var geometryTop = top
    var geometryRight = left + width
    var geometryBottom = top + height
    val shapes = groupShapes?.take(LiquidGlassShader.MAX_SHAPES)
    if (shapes == null) {
        shapeData[0] = LiquidShapeType.RoundedRectangle.shaderIndex
        shapeData[1] = left + width / 2f
        shapeData[2] = top + height / 2f
        shapeData[3] = width
        shapeData[4] = height
        shapeData[5] = radius
        shapeData[6] = radius
    } else {
        if (shapes.isEmpty()) return
        geometryLeft = Float.POSITIVE_INFINITY
        geometryTop = Float.POSITIVE_INFINITY
        geometryRight = Float.NEGATIVE_INFINITY
        geometryBottom = Float.NEGATIVE_INFINITY
        shapes.forEachIndexed { index, s ->
            val l = left + s.bounds.left * contentScale
            val t = top + s.bounds.top * contentScale
            val w = s.bounds.width * contentScale
            val h = s.bounds.height * contentScale
            geometryLeft = minOf(geometryLeft, l)
            geometryTop = minOf(geometryTop, t)
            geometryRight = maxOf(geometryRight, l + w)
            geometryBottom = maxOf(geometryBottom, t + h)
            val base = index * LiquidGlassShader.SHAPE_STRIDE
            shapeData[base] = s.type.shaderIndex
            shapeData[base + 1] = l + w / 2f
            shapeData[base + 2] = t + h / 2f
            shapeData[base + 3] = w
            shapeData[base + 4] = h
            shapeData[base + 5] = (s.cornerRadius * contentScale).fastCoerceAtMost(minOf(w, h) / 2f)
            shapeData[base + 6] = (s.bottomCornerRadius * contentScale).fastCoerceAtMost(minOf(w, h) / 2f)
        }
    }

    val glass = settings.effectiveGlassColor
    shader.setFloatUniform("uSize", width + 2f * padding, height + 2f * padding)
    shader.setFloatUniform("uGeometryOffset", geometryLeft - inflate, geometryTop - inflate)
    shader.setFloatUniform(
        "uGeometrySize",
        geometryRight - geometryLeft + 2f * inflate,
        geometryBottom - geometryTop + 2f * inflate,
    )
    shader.setFloatUniform("uGlassColor", glass.red, glass.green, glass.blue, glass.alpha)
    shader.setFloatUniform(
        "uOpticalProps",
        settings.effectiveRefractiveIndex,
        settings.effectiveChromaticAberration,
        settings.effectiveThickness * scale,
        1f,
    )
    shader.setFloatUniform(
        "uLightConfig",
        settings.effectiveLightIntensity,
        settings.effectiveAmbientStrength,
        settings.effectiveSaturation,
    )
    shader.setFloatUniform("uLightDirection", cos(settings.lightAngle), -sin(settings.lightAngle))
    shader.setFloatUniform("uWhiten", settings.effectiveWhitenStrength)
    shader.setFloatUniform("uWhitenGated", if (settings.whitenGated) 1f else 0f)
    shader.setFloatUniform("uPinchStrength", settings.pinchStrength)
    shader.setFloatUniform(
        "uEdgeConfig",
        settings.effectiveAmbientRim * scale,
        settings.effectiveFresnelStrength,
        scale,
        settings.effectiveEdgeAbsorption,
    )
    shader.setFloatUniform("uBodyMode", if (settings.bodyMode == GlassBodyMode.Clear) 1f else 0f)
    if (touchPosition != null && touchIntensity > 0f) {
        shader.setFloatUniform("uTouchPosition", left + touchPosition.x * contentScale, top + touchPosition.y * contentScale)
        shader.setFloatUniform("uTouchIntensity", touchIntensity.coerceIn(0f, 1f))
    } else {
        shader.setFloatUniform("uTouchPosition", 0f, 0f)
        shader.setFloatUniform("uTouchIntensity", 0f)
    }
    shader.setFloatUniform(
        "uRimConfig",
        settings.effectiveRimShade,
        settings.effectiveRimLight,
        settings.rimShadeEnds,
    )
    shader.setFloatUniform("uLensModel", if (settings.lensModel == GlassLensModel.Paraxial) 1f else 0f)
    shader.setFloatUniform("uBodyShade", settings.effectiveBodyShade.coerceIn(0f, 1f))
    val ghostSigma = settings.effectiveBlur * dpr
    shader.setFloatUniform(
        "uFrost",
        0f,
        settings.frostClamp.coerceIn(-1f, 1f),
        if (ghostSigma > LiquidGlassSettings.FROST_GHOST_MAX_SIGMA) 0f else ghostSigma,
        settings.blurWeight.coerceAtLeast(0f),
    )
    shader.setFloatUniform("uNumShapes", (shapes?.size ?: 1).toFloat())
    shader.setFloatUniform("uDpr", dpr)
    shader.setFloatUniform("uBlend", scaledBlend)
    shader.setFloatUniform("uNativeEdge", if (settings.rimShade > 0f) 1f else 0f)
    shader.setFloatUniform("uShapeData", shapeData)
    shader.setFloatUniform("uOpacity", 1f)

    val shadows = if (groupShadow) settings.effectiveShadow else emptyList()
    if (shadows.isNotEmpty()) {
        fun sigma(blurRadius: Float) = (blurRadius * 0.57735f + 0.5f) * dpr
        val a = shadows[0]
        shader.setFloatUniform("uShadowA", a.alpha, sigma(a.blurRadius), a.offsetX * dpr, a.offsetY * dpr)
        val b = shadows.getOrNull(1)
        if (b != null) {
            shader.setFloatUniform("uShadowB", b.alpha, sigma(b.blurRadius), b.offsetX * dpr, b.offsetY * dpr)
        } else {
            shader.setFloatUniform("uShadowB", 0f, 0f, 0f, 0f)
        }
    } else {
        shader.setFloatUniform("uShadowA", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("uShadowB", 0f, 0f, 0f, 0f)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        effect(RuntimeShaderEffect(shader, "content"))
    }
}
