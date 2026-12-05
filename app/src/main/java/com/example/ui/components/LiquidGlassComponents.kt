package com.example.ui.components

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppSection
import com.example.model.MenuBarPosition
import com.example.model.MenuDockSide
import com.example.model.ThemeSurfaceStyle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Live state for the Hold-and-Drag Semi-Circular 5-Wedge Radial Navigation Dial
 * and Double-Tap-and-Drag Reposition Mode.
 */
data class SemiCircularRadialOverlayState(
    val isRadialDialOpen: Boolean = false,
    val isRepositionModeActive: Boolean = false,
    val dockSide: MenuDockSide = MenuDockSide.RIGHT,
    val anchorCenterInRoot: Offset = Offset.Zero,
    val thumbOffsetFromAnchor: Offset = Offset.Zero,
    val highlightedSection: AppSection? = null
)

/**
 * Returns the representative Material icon for each application tab/section.
 */
fun AppSection.tabIcon(): ImageVector = when (this) {
    AppSection.HOME -> Icons.Filled.Home
    AppSection.RECORDS -> Icons.Filled.FolderShared
    AppSection.DRUGS -> Icons.Filled.Medication
    AppSection.SYMPTOMS_DX -> Icons.Filled.MedicalServices
    AppSection.SETTINGS -> Icons.Filled.Settings
}

/**
 * Theme-plugin-aware Page Canvas Backdrop supporting Flat Matte, Tactile Neumorphic Clay,
 * and Frosted Glassmorphic atmospheric lighting (Zero animations).
 */
@Composable
fun ObsidianPageBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val obsidian = LocalObsidianTheme.current
    val baseBg = obsidian.pageBackground
    val accent = obsidian.accentColor
    val surfaceStyle = obsidian.surfaceStyle

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                if (surfaceStyle == ThemeSurfaceStyle.GLASSMORPHIC) {
                    // Soft ambient atmospheric glows behind translucent frosted glass containers
                    val topOrbRadius = size.minDimension * 0.65f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = if (obsidian.isDark) 0.16f else 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.14f),
                            radius = topOrbRadius
                        ),
                        radius = topOrbRadius,
                        center = Offset(size.width * 0.85f, size.height * 0.14f)
                    )
                    val bottomOrbRadius = size.minDimension * 0.72f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                obsidian.elevatedSurface.copy(alpha = if (obsidian.isDark) 0.38f else 0.25f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.15f, size.height * 0.82f),
                            radius = bottomOrbRadius
                        ),
                        radius = bottomOrbRadius,
                        center = Offset(size.width * 0.15f, size.height * 0.82f)
                    )
                }
            },
        content = content
    )
}

/**
 * Theme-plugin-aware Block Container supporting:
 * - FLAT: Crisp 1dp border and solid matte surface.
 * - NEUMORPHIC: Soft tactile extruded 3D relief with top-left light highlight bevel and bottom-right ambient shadow.
 * - GLASSMORPHIC: Translucent frosted glass surface with diagonal specular rim reflection.
 */
@Composable
fun ObsidianBlockContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    elevated: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val obsidian = LocalObsidianTheme.current
    val fill = if (elevated) obsidian.elevatedSurface else obsidian.blockSurface

    when (obsidian.surfaceStyle) {
        ThemeSurfaceStyle.NEUMORPHIC -> {
            val neuShape = RoundedCornerShape(12.dp)
            val topLightColor = if (obsidian.isDark) {
                Color.White.copy(alpha = 0.09f)
            } else {
                Color.White.copy(alpha = 0.88f)
            }
            val bottomShadowColor = if (obsidian.isDark) {
                Color.Black.copy(alpha = 0.45f)
            } else {
                Color(0xFFA2B0C2).copy(alpha = 0.52f)
            }

            Box(
                modifier = modifier
                    .drawBehind {
                        val cornerPx = 12.dp.toPx()
                        val offsetPx = 2.5.dp.toPx()
                        // Top-left soft neumorphic light halo
                        drawRoundRect(
                            color = topLightColor,
                            topLeft = Offset(-offsetPx, -offsetPx),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(cornerPx, cornerPx)
                        )
                        // Bottom-right soft neumorphic ambient drop shadow
                        drawRoundRect(
                            color = bottomShadowColor,
                            topLeft = Offset(offsetPx, offsetPx),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(cornerPx, cornerPx)
                        )
                    }
                    .clip(neuShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                obsidian.elevatedSurface,
                                fill
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                topLightColor,
                                bottomShadowColor
                            )
                        ),
                        shape = neuShape
                    ),
                content = content
            )
        }

        ThemeSurfaceStyle.GLASSMORPHIC -> {
            val glassShape = RoundedCornerShape(11.dp)
            val glassFill = fill.copy(alpha = if (obsidian.isDark) 0.72f else 0.76f)
            val specularTopLeft = if (obsidian.isDark) {
                Color.White.copy(alpha = 0.36f)
            } else {
                Color.White.copy(alpha = 0.75f)
            }
            val specularBottomRight = obsidian.accentColor.copy(alpha = 0.26f)

            Box(
                modifier = modifier
                    .clip(glassShape)
                    .background(glassFill)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (obsidian.isDark) 0.08f else 0.24f),
                                Color.Transparent,
                                obsidian.accentColor.copy(alpha = 0.05f)
                            )
                        )
                    )
                    .border(
                        width = 1.15.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                specularTopLeft,
                                obsidian.borderColor.copy(alpha = 0.45f),
                                specularBottomRight
                            )
                        ),
                        shape = glassShape
                    ),
                content = content
            )
        }

        ThemeSurfaceStyle.FLAT -> {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(fill)
                    .border(
                        width = 1.dp,
                        color = obsidian.borderColor,
                        shape = shape
                    ),
                content = content
            )
        }
    }
}

/**
 * Computes which of the 5 Semi-Circular Arc Wedges the user's thumb vector is currently targeting.
 *
 * - Returns `null` when the thumb is inside the inner hub dead-zone (`distance < deadZoneRadiusPx`).
 * - Maps the 180-degree inward semi-circle from Top (-90°) to Bottom (+90°) into 5 equal 36° wedges:
 *   0 -> HOME, 1 -> RECORDS, 2 -> DRUGS, 3 -> SYMPTOMS_DX, 4 -> SETTINGS.
 */
private fun resolveTargetedRadialSection(
    thumbOffsetFromHub: Offset,
    dockSide: MenuDockSide,
    deadZoneRadiusPx: Float
): AppSection? {
    val distance = hypot(thumbOffsetFromHub.x, thumbOffsetFromHub.y)
    if (distance < deadZoneRadiusPx) return null

    // Bias horizontal component slightly inward so even nearly-vertical drags along the screen edge
    // smoothly sweep across all 5 semi-circular wedges from top to bottom.
    val inwardDx = if (dockSide == MenuDockSide.LEFT) {
        max(thumbOffsetFromHub.x, 8f)
    } else {
        min(thumbOffsetFromHub.x, -8f)
    }

    // Compute normalized vertical angle from Top (0° at straight up) to Bottom (180° at straight down)
    val horizontalInwardMagnitude = kotlin.math.abs(inwardDx)
    // atan2(y, horizontalInwardMagnitude) yields -90° (straight up) through 0° (straight inward) to +90° (straight down)
    val angleFromHorizontalDeg = Math.toDegrees(
        atan2(thumbOffsetFromHub.y.toDouble(), horizontalInwardMagnitude.toDouble())
    ).toFloat()

    // Shift [-90°, +90°] into [0°, 180°] where 0° is top and 180° is bottom
    val normalizedTopToBottomDeg = (angleFromHorizontalDeg + 90f).coerceIn(0f, 179.99f)
    val wedgeIndex = (normalizedTopToBottomDeg / 36f).toInt().coerceIn(0, 4)
    return AppSection.entries[wedgeIndex]
}

/**
 * Pill-Shaped Movable Vertical Menu Bar with:
 * 1. Hold-and-Drag Semi-Circular 5-Wedge Navigation Dial (fanning inward from the screen edge).
 * 2. Double-Tap-and-Drag Menu Repositioning (drag vertically along edge or horizontally across screen to flip sides).
 * 3. Fixed symmetric 102.dp top and bottom quick-action slots so the menu button never shifts position between tabs.
 */
@Composable
fun MovableSwipeableVerticalMenuBar(
    currentSection: AppSection,
    menuPosition: MenuBarPosition,
    showMenuBarText: Boolean,
    containerWidthPx: Float,
    containerHeightPx: Float,
    showContextualTools: Boolean,
    isSearchActive: Boolean,
    onSelectSection: (AppSection) -> Unit,
    onSwipeUpNext: () -> Unit = {},
    onSwipeDownPrevious: () -> Unit = {},
    onUpdateMenuPosition: (MenuDockSide, Float) -> Unit,
    onToggleDockSide: () -> Unit = {},
    onRadialOverlayStateChanged: (SemiCircularRadialOverlayState) -> Unit = {},
    onEditClicked: () -> Unit,
    onSearchClicked: () -> Unit,
    onLogToRecordsClicked: () -> Unit = {},
    onPrintClicked: () -> Unit = {},
    onImportClicked: () -> Unit = {},
    onExportClicked: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val currentMenuPosition by rememberUpdatedState(menuPosition)
    val currentWidthPx by rememberUpdatedState(containerWidthPx)
    val currentHeightPx by rememberUpdatedState(containerHeightPx)
    val currentOnSelectSection by rememberUpdatedState(onSelectSection)
    val currentOnUpdateMenuPosition by rememberUpdatedState(onUpdateMenuPosition)
    val currentOnRadialOverlayStateChanged by rememberUpdatedState(onRadialOverlayStateChanged)

    var isRepositionDragActive by remember { mutableStateOf(false) }
    var isRadialMenuActive by remember { mutableStateOf(false) }
    var pillCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var lastTapReleaseUptimeMs by remember { mutableLongStateOf(0L) }

    val deadZoneRadiusPx = with(density) { 26.dp.toPx() }
    val doubleTapWindowMs = 340L
    val quickTapMaxDurationMs = 230L

    val pillShape = RoundedCornerShape(percent = 50)
    val isLeftDocked = menuPosition.dockSide == MenuDockSide.LEFT
    val horizontalAlign = if (isLeftDocked) Alignment.Start else Alignment.End
    val topBoxAlign = if (isLeftDocked) Alignment.BottomStart else Alignment.BottomEnd
    val bottomBoxAlign = if (isLeftDocked) Alignment.TopStart else Alignment.TopEnd

    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlign,
        verticalArrangement = Arrangement.Center
    ) {
        // Fixed-height Top Contextual Slot (102.dp) so the pill menu bar never shifts vertically between pages
        Box(
            modifier = Modifier.height(102.dp),
            contentAlignment = topBoxAlign
        ) {
            if (showContextualTools) {
                val isHomeTab = currentSection == AppSection.HOME
                val topActionCd = if (isHomeTab) "New Note" else stringResource(R.string.cd_edit_action)
                val searchActionCd = if (isHomeTab) "Combined Vault Search" else stringResource(R.string.cd_search_action)

                Column(
                    horizontalAlignment = horizontalAlign,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    ObsidianCircleTile(
                        onClick = onEditClicked,
                        isActive = false,
                        testTag = "docked_edit_button",
                        contentDescription = topActionCd
                    ) {
                        Icon(
                            imageVector = if (isHomeTab) Icons.Filled.NoteAdd else Icons.Filled.Edit,
                            contentDescription = topActionCd,
                            tint = obsidian.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    ObsidianCircleTile(
                        onClick = onSearchClicked,
                        isActive = isSearchActive,
                        testTag = "docked_search_button",
                        contentDescription = searchActionCd
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = searchActionCd,
                            tint = if (isSearchActive) obsidian.onAccentColor else obsidian.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // PILL-SHAPED OBSIDIAN VERTICAL MENU BAR (Constant height across all pages)
        val menuCd = stringResource(R.string.cd_vertical_menu)
        val pillHeight = if (showMenuBarText) 158.dp else 78.dp
        val isHighlightedState = isRepositionDragActive || isRadialMenuActive

        Box(
            modifier = Modifier
                .width(46.dp)
                .height(pillHeight)
                .onGloballyPositioned { coords ->
                    val rootPos = coords.positionInRoot()
                    pillCenterInRoot = Offset(
                        x = rootPos.x + coords.size.width / 2f,
                        y = rootPos.y + coords.size.height / 2f
                    )
                }
                .clip(pillShape)
                .background(if (isHighlightedState) obsidian.accentSoftBg else obsidian.pillMenuSurface)
                .border(
                    width = if (isHighlightedState) 2.dp else 1.25.dp,
                    color = if (isHighlightedState) obsidian.accentColor else obsidian.accentColor.copy(alpha = 0.65f),
                    shape = pillShape
                )
                .semantics { contentDescription = menuCd }
                .testTag("vertical_swipe_menu_bar")
                .pointerInput(deadZoneRadiusPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pointerId = down.id
                        val downTimestamp = SystemClock.uptimeMillis()
                        val isSecondTapOfDoubleTap =
                            (downTimestamp - lastTapReleaseUptimeMs) in 15L..doubleTapWindowMs

                        if (isSecondTapOfDoubleTap) {
                            // =================================================================
                            // MODE 1: DOUBLE-TAP & DRAG -> REPOSITION MENU BUTTON
                            // =================================================================
                            lastTapReleaseUptimeMs = 0L
                            isRepositionDragActive = true
                            isRadialMenuActive = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                            currentOnRadialOverlayStateChanged(
                                SemiCircularRadialOverlayState(
                                    isRadialDialOpen = false,
                                    isRepositionModeActive = true,
                                    dockSide = currentMenuPosition.dockSide,
                                    anchorCenterInRoot = pillCenterInRoot
                                )
                            )

                            var moveDragOffsetX = 0f
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                        ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed || change.changedToUpIgnoreConsumed()) {
                                        break
                                    }
                                    val dragAmount = change.positionChange()
                                    change.consume()

                                    moveDragOffsetX += dragAmount.x
                                    val heightSpan = (currentHeightPx * 0.42f).coerceAtLeast(200f)
                                    val activePos = currentMenuPosition
                                    val newBias = (activePos.verticalBias + (dragAmount.y / heightSpan))
                                        .coerceIn(-0.82f, 0.82f)

                                    val flipThreshold = (currentWidthPx * 0.25f).coerceAtLeast(100f)
                                    val newSide = when {
                                        activePos.dockSide == MenuDockSide.RIGHT && moveDragOffsetX < -flipThreshold -> {
                                            moveDragOffsetX = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            MenuDockSide.LEFT
                                        }
                                        activePos.dockSide == MenuDockSide.LEFT && moveDragOffsetX > flipThreshold -> {
                                            moveDragOffsetX = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            MenuDockSide.RIGHT
                                        }
                                        else -> activePos.dockSide
                                    }
                                    currentOnUpdateMenuPosition(newSide, newBias)
                                    currentOnRadialOverlayStateChanged(
                                        SemiCircularRadialOverlayState(
                                            isRadialDialOpen = false,
                                            isRepositionModeActive = true,
                                            dockSide = newSide,
                                            anchorCenterInRoot = pillCenterInRoot
                                        )
                                    )
                                }
                            } finally {
                                isRepositionDragActive = false
                                currentOnRadialOverlayStateChanged(SemiCircularRadialOverlayState())
                            }
                        } else {
                            // =================================================================
                            // MODE 2: HOLD & DRAG -> SEMI-CIRCULAR 5-WEDGE NAVIGATION DIAL
                            // =================================================================
                            val localPillCenter = Offset(size.width / 2f, size.height / 2f)
                            var currentThumbOffset = down.position - localPillCenter
                            var activeHighlightedSection: AppSection? = resolveTargetedRadialSection(
                                thumbOffsetFromHub = currentThumbOffset,
                                dockSide = currentMenuPosition.dockSide,
                                deadZoneRadiusPx = deadZoneRadiusPx
                            )
                            var maxDisplacementPx = 0f

                            isRadialMenuActive = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                            currentOnRadialOverlayStateChanged(
                                SemiCircularRadialOverlayState(
                                    isRadialDialOpen = true,
                                    isRepositionModeActive = false,
                                    dockSide = currentMenuPosition.dockSide,
                                    anchorCenterInRoot = pillCenterInRoot,
                                    thumbOffsetFromAnchor = currentThumbOffset,
                                    highlightedSection = activeHighlightedSection
                                )
                            )

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                        ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed || change.changedToUpIgnoreConsumed()) {
                                        break
                                    }

                                    change.consume()
                                    currentThumbOffset = change.position - localPillCenter
                                    val dist = hypot(currentThumbOffset.x, currentThumbOffset.y)
                                    if (dist > maxDisplacementPx) {
                                        maxDisplacementPx = dist
                                    }

                                    val targeted = resolveTargetedRadialSection(
                                        thumbOffsetFromHub = currentThumbOffset,
                                        dockSide = currentMenuPosition.dockSide,
                                        deadZoneRadiusPx = deadZoneRadiusPx
                                    )
                                    if (targeted != activeHighlightedSection) {
                                        activeHighlightedSection = targeted
                                        if (targeted != null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }

                                    currentOnRadialOverlayStateChanged(
                                        SemiCircularRadialOverlayState(
                                            isRadialDialOpen = true,
                                            isRepositionModeActive = false,
                                            dockSide = currentMenuPosition.dockSide,
                                            anchorCenterInRoot = pillCenterInRoot,
                                            thumbOffsetFromAnchor = currentThumbOffset,
                                            highlightedSection = activeHighlightedSection
                                        )
                                    )
                                }

                                val releaseTimestamp = SystemClock.uptimeMillis()
                                val gestureDuration = releaseTimestamp - downTimestamp

                                if (activeHighlightedSection != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    currentOnSelectSection(activeHighlightedSection!!)
                                    lastTapReleaseUptimeMs = 0L
                                } else if (gestureDuration <= quickTapMaxDurationMs && maxDisplacementPx < deadZoneRadiusPx) {
                                    // Quick single tap released inside hub -> arm double-tap timer for repositioning
                                    lastTapReleaseUptimeMs = releaseTimestamp
                                }
                            } finally {
                                isRadialMenuActive = false
                                currentOnRadialOverlayStateChanged(SemiCircularRadialOverlayState())
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (showMenuBarText) {
                // Stacked Vertical Section Letters inside the Pill (when toggled on in Settings)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.testTag("menu_bar_text_content")
                ) {
                    currentSection.verticalTitle.forEach { char ->
                        Text(
                            text = char.toString(),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (currentSection == AppSection.SETTINGS) 12.sp else 14.sp,
                            lineHeight = if (currentSection == AppSection.SETTINGS) 14.sp else 16.sp,
                            color = obsidian.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Tab Icon representing the current section inside the Pill (default)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(obsidian.accentSoftBg)
                        .testTag("menu_bar_icon_content"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRepositionDragActive) {
                            Icons.Filled.OpenWith
                        } else {
                            currentSection.tabIcon()
                        },
                        contentDescription = currentSection.displayTitle,
                        tint = obsidian.inkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Fixed-height Bottom Contextual Slot (102.dp) directly below the pill menu bar:
        // - On HOME: Log to Records button + Print/PDF button right below the Home button
        // - On SETTINGS: Import & Export database buttons right below the Settings button
        Box(
            modifier = Modifier.height(102.dp),
            contentAlignment = bottomBoxAlign
        ) {
            when (currentSection) {
                AppSection.HOME -> {
                    Column(
                        horizontalAlignment = horizontalAlign,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        ObsidianCircleTile(
                            onClick = onLogToRecordsClicked,
                            isActive = true,
                            testTag = "save_prescription_button",
                            contentDescription = "Log to Records"
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Log to Records",
                                tint = obsidian.onAccentColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        ObsidianCircleTile(
                            onClick = onPrintClicked,
                            isActive = false,
                            testTag = "docked_print_pdf_button",
                            contentDescription = "Print or Export PDF"
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Print,
                                contentDescription = "Print or Export PDF",
                                tint = obsidian.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                AppSection.SETTINGS -> {
                    Column(
                        horizontalAlignment = horizontalAlign,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        ObsidianCircleTile(
                            onClick = onImportClicked,
                            isActive = false,
                            testTag = "docked_import_button",
                            contentDescription = "Import Database"
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileUpload,
                                contentDescription = "Import Database",
                                tint = obsidian.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        ObsidianCircleTile(
                            onClick = onExportClicked,
                            isActive = false,
                            testTag = "docked_export_button",
                            contentDescription = "Export Database"
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileDownload,
                                contentDescription = "Export Database",
                                tint = obsidian.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                else -> {
                    // Empty fixed-height slot so the pill menu bar button stays in the exact same position
                }
            }
        }
    }
}

/**
 * Full-Screen Flat Obsidian Overlay rendering:
 * 1. The 5-Wedge Semi-Circular Radial Navigation Dial when holding & dragging the menu button.
 * 2. The Live Reposition HUD Banner when double-tapping & dragging the menu button to customize its position.
 */
@Composable
fun SemiCircularRadialNavigationOverlay(
    overlayState: SemiCircularRadialOverlayState,
    currentSection: AppSection,
    containerRootOffset: Offset,
    containerWidthPx: Float,
    containerHeightPx: Float,
    modifier: Modifier = Modifier
) {
    if (!overlayState.isRadialDialOpen && !overlayState.isRepositionModeActive) return

    val obsidian = LocalObsidianTheme.current
    val density = LocalDensity.current

    // If Double-Tap & Drag Reposition Mode is active, display a clean minimal pill
    if (overlayState.isRepositionModeActive) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("menu_reposition_hud_overlay")
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = obsidian.elevatedSurface,
                border = BorderStroke(1.5.dp, obsidian.accentColor),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 42.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenWith,
                        contentDescription = null,
                        tint = obsidian.accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Move Menu Bar",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = obsidian.inkPrimary
                    )
                }
            }
        }
        return
    }

    // Semi-Circular 5-Wedge Navigation Dial Geometry
    val innerRadiusPx = with(density) { 46.dp.toPx() }
    val outerRadiusPx = with(density) { 168.dp.toPx() }
    val labelRadiusPx = (innerRadiusPx + outerRadiusPx) * 0.52f
    val verticalMarginPx = outerRadiusPx + with(density) { 16.dp.toPx() }

    val localAnchorX = if (overlayState.anchorCenterInRoot != Offset.Zero) {
        (overlayState.anchorCenterInRoot.x - containerRootOffset.x)
            .coerceIn(0f, containerWidthPx)
    } else {
        if (overlayState.dockSide == MenuDockSide.LEFT) with(density) { 28.dp.toPx() }
        else containerWidthPx - with(density) { 28.dp.toPx() }
    }

    val rawLocalAnchorY = if (overlayState.anchorCenterInRoot != Offset.Zero) {
        overlayState.anchorCenterInRoot.y - containerRootOffset.y
    } else {
        containerHeightPx * 0.5f
    }

    // Clamp hub vertically so all 5 semi-circular wedges stay 100% inside the visible screen bounds
    val hubCenterY = if (containerHeightPx > verticalMarginPx * 2f) {
        rawLocalAnchorY.coerceIn(verticalMarginPx, containerHeightPx - verticalMarginPx)
    } else {
        containerHeightPx * 0.5f
    }
    val hubCenter = Offset(localAnchorX, hubCenterY)

    val sections = AppSection.entries
    val isLeftDocked = overlayState.dockSide == MenuDockSide.LEFT

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f))
            .testTag("semi_circular_radial_dial_overlay")
    ) {
        // Minimal Floating HUD Pill showing active / targeted section
        val previewSection = overlayState.highlightedSection
        if (previewSection != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = obsidian.elevatedSurface,
                border = BorderStroke(1.5.dp, obsidian.accentColor),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 42.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = previewSection.tabIcon(),
                        contentDescription = null,
                        tint = obsidian.accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = previewSection.displayTitle,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = obsidian.inkPrimary
                    )
                }
            }
        }

        // Custom Canvas drawing the 5 Annular Arc Wedges + Structural Borders + Live Thumb Vector
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerRect = Rect(
                left = hubCenter.x - outerRadiusPx,
                top = hubCenter.y - outerRadiusPx,
                right = hubCenter.x + outerRadiusPx,
                bottom = hubCenter.y + outerRadiusPx
            )
            val innerRect = Rect(
                left = hubCenter.x - innerRadiusPx,
                top = hubCenter.y - innerRadiusPx,
                right = hubCenter.x + innerRadiusPx,
                bottom = hubCenter.y + innerRadiusPx
            )

            sections.forEachIndexed { index, section ->
                // For LEFT dock: semi-circle spans -90° (top) clockwise to +90° (bottom), each wedge is +36°
                // For RIGHT dock: semi-circle spans 270° (top) counter-clockwise to 90° (bottom), each wedge is -36°
                val startAngleDeg = if (isLeftDocked) {
                    -90f + index * 36f
                } else {
                    270f - (index + 1) * 36f
                }
                val sweepAngleDeg = 36f

                val isHighlighted = overlayState.highlightedSection == section
                val isCurrentTab = currentSection == section

                val wedgeFillColor = when {
                    isHighlighted -> obsidian.accentColor
                    isCurrentTab -> obsidian.accentSoftBg
                    else -> obsidian.blockSurface
                }
                val wedgeBorderColor = when {
                    isHighlighted -> obsidian.onAccentColor
                    isCurrentTab -> obsidian.accentColor
                    else -> obsidian.borderColor
                }

                val startRad = startAngleDeg * (PI.toFloat() / 180f)
                val endRad = (startAngleDeg + sweepAngleDeg) * (PI.toFloat() / 180f)

                val wedgePath = Path().apply {
                    moveTo(
                        x = hubCenter.x + innerRadiusPx * cos(startRad),
                        y = hubCenter.y + innerRadiusPx * sin(startRad)
                    )
                    lineTo(
                        x = hubCenter.x + outerRadiusPx * cos(startRad),
                        y = hubCenter.y + outerRadiusPx * sin(startRad)
                    )
                    arcTo(
                        rect = outerRect,
                        startAngleDegrees = startAngleDeg,
                        sweepAngleDegrees = sweepAngleDeg,
                        forceMoveTo = false
                    )
                    lineTo(
                        x = hubCenter.x + innerRadiusPx * cos(endRad),
                        y = hubCenter.y + innerRadiusPx * sin(endRad)
                    )
                    arcTo(
                        rect = innerRect,
                        startAngleDegrees = startAngleDeg + sweepAngleDeg,
                        sweepAngleDegrees = -sweepAngleDeg,
                        forceMoveTo = false
                    )
                    close()
                }

                drawPath(
                    path = wedgePath,
                    color = wedgeFillColor
                )
                drawPath(
                    path = wedgePath,
                    color = wedgeBorderColor,
                    style = Stroke(
                        width = if (isHighlighted) 2.2.dp.toPx() else 1.25.dp.toPx(),
                        join = StrokeJoin.Round
                    )
                )
            }

            // Inner Anchor Hub Circle
            drawCircle(
                color = obsidian.elevatedSurface,
                radius = innerRadiusPx * 0.86f,
                center = hubCenter
            )
            drawCircle(
                color = obsidian.accentColor,
                radius = innerRadiusPx * 0.86f,
                center = hubCenter,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Live Thumb Vector Line & Cursor Dot
            val rawThumbTip = Offset(
                x = hubCenter.x + overlayState.thumbOffsetFromAnchor.x,
                y = hubCenter.y + overlayState.thumbOffsetFromAnchor.y
            )
            val thumbDist = hypot(
                overlayState.thumbOffsetFromAnchor.x,
                overlayState.thumbOffsetFromAnchor.y
            )
            val clampedDist = min(thumbDist, outerRadiusPx * 0.92f)
            val thumbTip = if (thumbDist > 1f) {
                Offset(
                    x = hubCenter.x + (overlayState.thumbOffsetFromAnchor.x / thumbDist) * clampedDist,
                    y = hubCenter.y + (overlayState.thumbOffsetFromAnchor.y / thumbDist) * clampedDist
                )
            } else {
                rawThumbTip
            }

            drawLine(
                color = obsidian.accentColor,
                start = hubCenter,
                end = thumbTip,
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = obsidian.onAccentColor,
                radius = 5.dp.toPx(),
                center = thumbTip
            )
            drawCircle(
                color = obsidian.accentColor,
                radius = 5.dp.toPx(),
                center = thumbTip,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Position Section Icon + Label at the centroid of each of the 5 Semi-Circular Wedges
        val boxWidthDp = 64.dp
        val boxHeightDp = 44.dp
        val halfBoxWidthPx = with(density) { (boxWidthDp / 2).toPx() }
        val halfBoxHeightPx = with(density) { (boxHeightDp / 2).toPx() }

        sections.forEachIndexed { index, section ->
            val midAngleDeg = if (isLeftDocked) {
                -72f + index * 36f
            } else {
                252f - index * 36f
            }
            val midRad = midAngleDeg * (PI.toFloat() / 180f)
            val centerX = hubCenter.x + labelRadiusPx * cos(midRad)
            val centerY = hubCenter.y + labelRadiusPx * sin(midRad)

            val isHighlighted = overlayState.highlightedSection == section
            val isCurrentTab = currentSection == section
            val contentColor = when {
                isHighlighted -> obsidian.onAccentColor
                isCurrentTab -> obsidian.accentColor
                else -> obsidian.inkPrimary
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (centerX - halfBoxWidthPx).roundToInt(),
                            y = (centerY - halfBoxHeightPx).roundToInt()
                        )
                    }
                    .size(width = boxWidthDp, height = boxHeightDp)
            ) {
                Icon(
                    imageVector = section.tabIcon(),
                    contentDescription = section.displayTitle,
                    tint = contentColor,
                    modifier = Modifier.size(if (isHighlighted) 20.dp else 17.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = section.verticalTitle,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isHighlighted) 10.sp else 9.sp,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ObsidianCircleTile(
    onClick: () -> Unit,
    isActive: Boolean,
    testTag: String,
    contentDescription: String,
    content: @Composable BoxScope.() -> Unit
) {
    val obsidian = LocalObsidianTheme.current
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (isActive) obsidian.accentColor else obsidian.pillMenuSurface)
            .border(
                width = 1.dp,
                color = if (isActive) obsidian.accentColor else obsidian.borderColor,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Instant responsive horizontal padding based on whether the movable pill menu bar is on the LEFT or RIGHT edge.
 */
@Composable
fun rememberResponsiveMenuPadding(dockSide: MenuDockSide): Pair<Dp, Dp> {
    val startPad = if (dockSide == MenuDockSide.LEFT) 58.dp else 14.dp
    val endPad = if (dockSide == MenuDockSide.RIGHT) 58.dp else 14.dp
    return startPad to endPad
}

@androidx.compose.runtime.Immutable
private data class RealTimeAppTelemetry(
    val cpuFraction: Float = 0.06f,
    val cpuPercent: Int = 6,
    val ramFraction: Float = 0.24f,
    val ramPercent: Int = 24,
    val ramUsedMb: Int = 48
)

/**
 * Lightweight background sampler for real-time process CPU power and RAM usage.
 * Runs sampling math on Dispatchers.Default so it never blocks the UI thread,
 * and scopes state reads inside [MenuColumnResourceDonutsOverlay] so the rest of the screen never recomposes.
 */
@Composable
private fun rememberRealTimeAppTelemetry(): RealTimeAppTelemetry {
    var telemetry by remember {
        val rt = Runtime.getRuntime()
        val usedBytes = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
        val maxBytes = rt.maxMemory().coerceAtLeast(64L * 1024L * 1024L)
        val initialRamFrac = (usedBytes.toFloat() / maxBytes.toFloat()).coerceIn(0.05f, 0.96f)
        mutableStateOf(
            RealTimeAppTelemetry(
                cpuFraction = 0.05f,
                cpuPercent = 5,
                ramFraction = initialRamFrac,
                ramPercent = (initialRamFrac * 100f).roundToInt().coerceIn(1, 99),
                ramUsedMb = (usedBytes / (1024L * 1024L)).toInt().coerceAtLeast(12)
            )
        )
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        var lastCpuTimeMs = android.os.Process.getElapsedCpuTime()
        var lastWallTimeMs = SystemClock.elapsedRealtime()
        var smoothedCpu = 0.05f

        while (true) {
            kotlinx.coroutines.delay(950L)
            val sample = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                val nowCpuTimeMs = android.os.Process.getElapsedCpuTime()
                val nowWallTimeMs = SystemClock.elapsedRealtime()

                val deltaCpuMs = (nowCpuTimeMs - lastCpuTimeMs).coerceAtLeast(0L)
                val deltaWallMs = (nowWallTimeMs - lastWallTimeMs).coerceAtLeast(1L)
                lastCpuTimeMs = nowCpuTimeMs
                lastWallTimeMs = nowWallTimeMs

                // Process CPU time over elapsed wall time (scaled smoothly so UI thread + worker threads map to 2%..98%)
                val rawCpuRatio = (deltaCpuMs.toFloat() / deltaWallMs.toFloat()).coerceIn(0f, 1.6f)
                val normalizedCpu = (rawCpuRatio * 0.72f).coerceIn(0.02f, 0.96f)
                smoothedCpu = (smoothedCpu * 0.42f + normalizedCpu * 0.58f).coerceIn(0.02f, 0.96f)

                val rt = Runtime.getRuntime()
                val jvmUsed = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
                val jvmMax = rt.maxMemory().coerceAtLeast(64L * 1024L * 1024L)
                val nativeUsed = runCatching { android.os.Debug.getNativeHeapAllocatedSize() }
                    .getOrDefault(0L)
                    .coerceAtLeast(0L)

                // Combine JVM allocated heap with a gentle fraction of native heap relative to app heap budget
                val effectiveUsed = (jvmUsed + (nativeUsed / 3L)).coerceAtMost(jvmMax)
                val ramFrac = (effectiveUsed.toFloat() / jvmMax.toFloat()).coerceIn(0.05f, 0.96f)

                RealTimeAppTelemetry(
                    cpuFraction = smoothedCpu,
                    cpuPercent = (smoothedCpu * 100f).roundToInt().coerceIn(1, 99),
                    ramFraction = ramFrac,
                    ramPercent = (ramFrac * 100f).roundToInt().coerceIn(1, 99),
                    ramUsedMb = (effectiveUsed / (1024L * 1024L)).toInt().coerceAtLeast(1)
                )
            }
            telemetry = sample
        }
    }

    return telemetry
}

/**
 * Renders the 2 real-time resource donuts (CPU Power & RAM Usage) paired together
 * inside a unified vertical capsule in the exact same 46.dp column as the menubar (Left or Right edge),
 * always pinned to the extreme edge of the screen based on the menubar's position:
 * - When the menubar is in the upper half or center (`verticalBias <= 0.05f`), the paired CPU + RAM
 *   capsule sits at the extreme Bottom edge of the menubar column.
 * - When the menubar is in the lower half (`verticalBias > 0.05f`), the paired CPU + RAM
 *   capsule sits at the extreme Top edge of the menubar column.
 */
@Composable
fun BoxScope.MenuColumnResourceDonutsOverlay(
    menuPosition: MenuBarPosition
) {
    val obsidian = LocalObsidianTheme.current
    val telemetry = rememberRealTimeAppTelemetry()
    val isLeftDocked = menuPosition.dockSide == MenuDockSide.LEFT

    val topCornerAlignment = if (isLeftDocked) Alignment.TopStart else Alignment.TopEnd
    val bottomCornerAlignment = if (isLeftDocked) Alignment.BottomStart else Alignment.BottomEnd
    val pinToBottomEdge = menuPosition.verticalBias <= 0.05f
    val extremeEdgeAlignment = if (pinToBottomEdge) bottomCornerAlignment else topCornerAlignment

    // Distinct, high-visibility muted colors for CPU and RAM donut rings
    val cpuRingColor = when {
        telemetry.cpuPercent >= 65 -> Color(0xFFD99B38) // Muted warm amber
        obsidian.isDark -> Color(0xFF62C294)            // Muted clinical sage-emerald
        else -> Color(0xFF2D8559)                       // Muted forest sage
    }
    val ramRingColor = if (obsidian.isDark) {
        Color(0xFF5AB8C8) // Muted clinical seafoam-cyan
    } else {
        Color(0xFF247A8A) // Muted deep mineral teal
    }

    val capsuleShape = RoundedCornerShape(percent = 50)

    Box(
        modifier = Modifier
            .align(extremeEdgeAlignment)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .width(46.dp)
            .testTag(
                if (pinToBottomEdge) "menu_column_telemetry_donuts_bottom"
                else "menu_column_telemetry_donuts_top"
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(44.dp)
                .clip(capsuleShape)
                .background(obsidian.elevatedSurface)
                .border(
                    width = 1.25.dp,
                    color = obsidian.accentColor.copy(alpha = 0.55f),
                    shape = capsuleShape
                )
                .padding(vertical = 5.dp, horizontal = 3.dp)
                .testTag("menu_column_paired_telemetry_capsule"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TinyMutedTelemetryDonut(
                label = "CPU",
                percent = telemetry.cpuPercent,
                fraction = telemetry.cpuFraction,
                ringColor = cpuRingColor,
                testTag = "menu_column_cpu_donut",
                contentDescription = "Real-time CPU power ${telemetry.cpuPercent} percent"
            )

            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(1.dp)
                    .background(obsidian.borderColor)
            )

            TinyMutedTelemetryDonut(
                label = "RAM",
                percent = telemetry.ramPercent,
                fraction = telemetry.ramFraction,
                ringColor = ramRingColor,
                testTag = "menu_column_ram_donut",
                contentDescription = "Real-time RAM usage ${telemetry.ramPercent} percent (${telemetry.ramUsedMb} MB)"
            )
        }
    }
}

@Composable
private fun TinyMutedTelemetryDonut(
    label: String,
    percent: Int,
    fraction: Float,
    ringColor: Color,
    testTag: String,
    contentDescription: String
) {
    val obsidian = LocalObsidianTheme.current
    val trackColor = if (obsidian.isDark) {
        obsidian.borderColor.copy(alpha = 0.85f)
    } else {
        obsidian.borderColor.copy(alpha = 0.90f)
    }

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(obsidian.pageBackground)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(35.dp)) {
            val strokePx = 3.6.dp.toPx()
            val diameter = size.minDimension - strokePx
            val topLeftOffset = Offset(strokePx / 2f, strokePx / 2f)
            val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)

            // Clearly visible full 360° muted donut track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeftOffset,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // High-visibility muted real-time usage donut arc (minimum 42° sweep so low CPU is still clearly visible)
            val sweep = (fraction.coerceIn(0.12f, 1f) * 360f)
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeftOffset,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 7.2.sp,
                lineHeight = 7.5.sp,
                color = ringColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = "$percent%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 8.5.sp,
                lineHeight = 9.sp,
                color = obsidian.inkPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}


