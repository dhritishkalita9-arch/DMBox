package com.dmonly.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dmonly.app.ui.theme.DmOnlyGeometry
import com.dmonly.app.ui.theme.DmOnlyIcons
import com.dmonly.app.ui.theme.DmOnlyTheme
import com.dmonly.app.ui.theme.LocalReducedMotion

enum class DmOnlyTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Home", DmOnlyIcons.Shield),
    RULES("Rules", DmOnlyIcons.Sliders),
    DIGEST("Inbox", DmOnlyIcons.Inbox)
}

@Composable
fun BottomDock(
    selectedTab: DmOnlyTab,
    quarantineCount: Int,
    onSelectTab: (DmOnlyTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DmOnlyTheme.colors
    val haptics = rememberHapticController()
    val reducedMotion = LocalReducedMotion.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DmOnlyGeometry.BorderWidth)
                .background(colors.border)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DmOnlyTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accentViolet else colors.surface,
                    animationSpec = tween(if (reducedMotion) 0 else 150),
                    label = "tabBg"
                )
                val fgColor = if (isSelected) colors.inkOnViolet else colors.ink

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neoBrutalistClickable(
                                shadowOffset = if (isSelected) DmOnlyGeometry.SmallShadowOffset else 3.dp,
                                cornerRadius = DmOnlyGeometry.ButtonRadius,
                                borderWidth = DmOnlyGeometry.BorderWidth,
                                backgroundColor = bgColor,
                                borderColor = colors.border,
                                shadowColor = colors.shadow,
                                hapticOnPress = false,
                                onClick = {
                                    if (!isSelected) {
                                        haptics.tick()
                                        onSelectTab(tab)
                                    }
                                }
                            )
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                colorFilter = ColorFilter.tint(fgColor),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.height(3.dp))
                            BasicText(
                                text = tab.label,
                                style = DmOnlyTheme.typography.monoBadge.copy(
                                    color = fgColor,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (tab == DmOnlyTab.DIGEST && quarantineCount > 0) {
                        Box(
                            modifier = Modifier
                                .offset(x = (-1).dp, y = (-5).dp)
                                .clip(DmOnlyGeometry.BadgeShape)
                                .background(colors.accentBrandCoral, DmOnlyGeometry.BadgeShape)
                                .border(1.5.dp, colors.border, DmOnlyGeometry.BadgeShape)
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = if (quarantineCount > 99) "99+" else quarantineCount.toString(),
                                style = DmOnlyTheme.typography.monoBadge.copy(
                                    color = colors.inkOnAccent,
                                    fontSize = 9.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
