package com.hidaya.app.ui.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hidaya.app.ui.theme.CompactFontScale
import com.hidaya.app.ui.theme.GoldAccent
import com.hidaya.app.ui.theme.GoldHighlight
import com.hidaya.app.ui.theme.IvoryBorder
import kotlin.math.cos
import kotlin.math.sin

private fun routeIcon(route: HidayaRoute): ImageVector = when (route) {
    HidayaRoute.HOME -> Icons.Rounded.Home
    HidayaRoute.ATHKAR -> Icons.Rounded.NightsStay
    HidayaRoute.QIBLA -> Icons.Rounded.Explore
    HidayaRoute.COUNTER -> Icons.Rounded.Home
    HidayaRoute.SETTINGS -> Icons.Rounded.Settings
    HidayaRoute.REMINDERS -> Icons.Rounded.Notifications
    HidayaRoute.STATS -> Icons.Rounded.BarChart
}

@Composable
fun BeadedRingIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val orbitR = size.minDimension * 0.36f
        val beadR = size.minDimension * 0.082f
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            drawCircle(
                color = tint,
                radius = beadR,
                center = Offset(
                    cx + cos(angle).toFloat() * orbitR,
                    cy + sin(angle).toFloat() * orbitR
                )
            )
        }
    }
}

@Composable
fun AdaptiveScaffold(
    currentRoute: HidayaRoute,
    activeBottomTab: HidayaRoute = currentRoute,
    onNavigate: (HidayaRoute) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val navTabs = HidayaRoute.bottomTabs
    val railTabs = HidayaRoute.railTabs
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                CompactFontScale {
                    NavigationRail {
                        railTabs.forEach { dest ->
                            NavigationRailItem(
                                selected = activeBottomTab == dest,
                                onClick = { onNavigate(dest) },
                                icon = {
                                    if (dest == HidayaRoute.COUNTER) {
                                        BeadedRingIcon(
                                            tint = if (activeBottomTab == dest) GoldHighlight else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Icon(routeIcon(dest), contentDescription = dest.labelAr)
                                    }
                                },
                                label = {
                                    Text(
                                        dest.labelAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
                Scaffold(modifier = Modifier.weight(1f)) { innerPadding ->
                    content(Modifier.padding(innerPadding))
                }
            }
        } else {
            val isDark = MaterialTheme.colorScheme.background.red < 0.3f
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    CompactFontScale {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding(),
                            color = if (isDark) Color(0xFF081A14) else Color(0xFFFFFFFF),
                            shadowElevation = 6.dp
                        ) {
                            Column {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = if (isDark) GoldHighlight.copy(alpha = 0.22f) else IvoryBorder
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    navTabs.forEach { dest ->
                                        val active = activeBottomTab == dest
                                        val activeColor = if (isDark) GoldHighlight else GoldAccent
                                        val tint = if (active) {
                                            activeColor
                                        } else {
                                            if (isDark) Color(0xFF8EA59C) else Color(0xFF6A7570)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp)
                                                .clickable { onNavigate(dest) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (active) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopCenter)
                                                        .width(28.dp)
                                                        .height(2.5.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(activeColor)
                                                )
                                            }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.padding(top = 6.dp, bottom = 5.dp)
                                            ) {
                                                if (dest == HidayaRoute.COUNTER) {
                                                    BeadedRingIcon(
                                                        tint = tint,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = routeIcon(dest),
                                                        contentDescription = dest.labelAr,
                                                        tint = tint,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Text(
                                                    text = dest.labelAr,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        lineHeight = 13.sp,
                                                        letterSpacing = 0.sp,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = tint,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                content(Modifier.padding(bottom = innerPadding.calculateBottomPadding()))
            }
        }
    }
}
