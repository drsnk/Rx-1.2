package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppSection
import com.example.model.MenuBarPosition
import com.example.model.MenuDockSide
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.abs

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
 * Flat Matte Obsidian Page Canvas Backdrop (Zero glass shaders, zero animations).
 */
@Composable
fun ObsidianPageBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val obsidian = LocalObsidianTheme.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(obsidian.pageBackground),
        content = content
    )
}

/**
 * Flat Obsidian Callout / Note Block Container with crisp 1dp border and solid matte surface.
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

/**
 * Pill-Shaped Movable & Swipeable Vertical Menu Bar in Flat Obsidian Workspace Theme.
 *
 * - Full Pill / Capsule shape (`RoundedCornerShape(percent = 50)`)
 * - No move handle, no indicator dots, no up/down arrows, and zero animations to prevent mistouches
 * - Displays just the icon representing the active tab by default (`showMenuBarText = false`),
 *   or stacked vertical letters when toggled back on in Settings (`showMenuBarText = true`)
 * - Swiping UP or DOWN immediately cycles sections seamlessly
 * - Holding (long-pressing) and dragging moves the pill menu bar vertically and across Left/Right edges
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
    onSwipeUpNext: () -> Unit,
    onSwipeDownPrevious: () -> Unit,
    onUpdateMenuPosition: (MenuDockSide, Float) -> Unit,
    onToggleDockSide: () -> Unit,
    onEditClicked: () -> Unit,
    onSearchClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val haptic = LocalHapticFeedback.current

    val currentMenuPosition by rememberUpdatedState(menuPosition)
    val currentWidthPx by rememberUpdatedState(containerWidthPx)
    val currentHeightPx by rememberUpdatedState(containerHeightPx)
    val currentOnSwipeUpNext by rememberUpdatedState(onSwipeUpNext)
    val currentOnSwipeDownPrevious by rememberUpdatedState(onSwipeDownPrevious)
    val currentOnUpdateMenuPosition by rememberUpdatedState(onUpdateMenuPosition)

    var isHoldMoveActive by remember { mutableStateOf(false) }

    val swipeThresholdPx = 42f
    val moveSlopPx = 16f
    val holdTimeoutMs = 360L

    val pillShape = RoundedCornerShape(percent = 50)
    val isLeftDocked = menuPosition.dockSide == MenuDockSide.LEFT
    val horizontalAlign = if (isLeftDocked) Alignment.Start else Alignment.End

    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlign,
        verticalArrangement = Arrangement.Center
    ) {
        // Contextual Edit (Pencil) and Search (Magnifying Glass) Circles docked above the pill menu bar
        if (showContextualTools) {
            Column(
                horizontalAlignment = horizontalAlign,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                ObsidianCircleTile(
                    onClick = onEditClicked,
                    isActive = false,
                    testTag = "docked_edit_button",
                    contentDescription = stringResource(R.string.cd_edit_action)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.cd_edit_action),
                        tint = obsidian.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                ObsidianCircleTile(
                    onClick = onSearchClicked,
                    isActive = isSearchActive,
                    testTag = "docked_search_button",
                    contentDescription = stringResource(R.string.cd_search_action)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(R.string.cd_search_action),
                        tint = if (isSearchActive) obsidian.onAccentColor else obsidian.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // PILL-SHAPED OBSIDIAN VERTICAL MENU BAR (Swipe to cycle tabs, Hold & Drag to move)
        val menuCd = stringResource(R.string.cd_vertical_menu)
        Box(
            modifier = Modifier
                .width(46.dp)
                .clip(pillShape)
                .background(if (isHoldMoveActive) obsidian.accentSoftBg else obsidian.pillMenuSurface)
                .border(
                    width = if (isHoldMoveActive) 2.dp else 1.25.dp,
                    color = if (isHoldMoveActive) obsidian.accentColor else obsidian.accentColor.copy(alpha = 0.65f),
                    shape = pillShape
                )
                .semantics { contentDescription = menuCd }
                .testTag("vertical_swipe_menu_bar")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pointerId = down.id
                        var totalDisplacement = Offset.Zero
                        var decidedSwipeMode = false
                        var pointerReleasedEarly = false

                        // Wait up to holdTimeoutMs to see if the user holds still or starts swiping immediately
                        val earlyAction = withTimeoutOrNull(holdTimeoutMs) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed || change.changedToUpIgnoreConsumed()) {
                                    pointerReleasedEarly = true
                                    break
                                }
                                val delta = change.positionChange()
                                totalDisplacement += delta
                                if (abs(totalDisplacement.y) > moveSlopPx || abs(totalDisplacement.x) > moveSlopPx) {
                                    decidedSwipeMode = true
                                    change.consume()
                                    break
                                }
                            }
                            Unit
                        }

                        if (pointerReleasedEarly) {
                            isHoldMoveActive = false
                            return@awaitEachGesture
                        }

                        if (earlyAction != null && decidedSwipeMode) {
                            // Immediate Vertical Swipe Mode -> Cycle through sections seamlessly
                            var accumulatedVerticalSwipe = totalDisplacement.y
                            if (accumulatedVerticalSwipe <= -swipeThresholdPx) {
                                accumulatedVerticalSwipe = 0f
                                currentOnSwipeUpNext()
                            } else if (accumulatedVerticalSwipe >= swipeThresholdPx) {
                                accumulatedVerticalSwipe = 0f
                                currentOnSwipeDownPrevious()
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed || change.changedToUpIgnoreConsumed()) {
                                    break
                                }
                                val dy = change.positionChange().y
                                change.consume()
                                accumulatedVerticalSwipe += dy
                                if (accumulatedVerticalSwipe <= -swipeThresholdPx) {
                                    accumulatedVerticalSwipe = 0f
                                    currentOnSwipeUpNext()
                                } else if (accumulatedVerticalSwipe >= swipeThresholdPx) {
                                    accumulatedVerticalSwipe = 0f
                                    currentOnSwipeDownPrevious()
                                }
                            }
                        } else {
                            // Hold & Drag Mode -> Unlock menu bar movement
                            isHoldMoveActive = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            var moveDragOffsetX = 0f

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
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
                                            MenuDockSide.LEFT
                                        }
                                        activePos.dockSide == MenuDockSide.LEFT && moveDragOffsetX > flipThreshold -> {
                                            moveDragOffsetX = 0f
                                            MenuDockSide.RIGHT
                                        }
                                        else -> activePos.dockSide
                                    }
                                    currentOnUpdateMenuPosition(newSide, newBias)
                                }
                            } finally {
                                isHoldMoveActive = false
                            }
                        }
                    }
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            if (showMenuBarText) {
                // Stacked Vertical Section Letters inside the Pill (when toggled back on in Settings)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .padding(vertical = 6.dp)
                        .testTag("menu_bar_text_content")
                ) {
                    currentSection.verticalTitle.forEach { char ->
                        Text(
                            text = char.toString(),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (currentSection == AppSection.SETTINGS) 13.sp else 15.sp,
                            lineHeight = if (currentSection == AppSection.SETTINGS) 15.sp else 17.sp,
                            color = obsidian.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Tab Icon representing the current section inside the Pill (default)
                Box(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(obsidian.accentSoftBg)
                        .testTag("menu_bar_icon_content"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = currentSection.tabIcon(),
                        contentDescription = currentSection.displayTitle,
                        tint = obsidian.inkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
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
