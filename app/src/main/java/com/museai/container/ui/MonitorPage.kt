package com.museai.container.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MonitorPage(
    accounts: List<MuseAccount>,
    telemetry: HomeTelemetry,
    dailyActivity: List<DailyActivityPoint>,
    warmAccountIds: Set<String>,
    cookieAccountIds: Set<String> = emptySet(),
    onRefreshTelemetry: () -> Unit,
    onAddAccountClick: () -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onSyncAccountQuota: (MuseAccount) -> Unit,
    onCloseWarmTab: (MuseAccount) -> Unit = {},
    onCloseAllWarmTabs: () -> Unit = {},
    onResetSession: (MuseAccount) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val weekTotal = remember(dailyActivity) { dailyActivity.sumOf { it.count } }
    val syncedCount = remember(accounts) { accounts.count { it.usageQuota != null } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "monitor_header", contentType = "header") {
            LightPageHeader(
                title = "Monitor",
                onRefresh = onRefreshTelemetry,
                onAddClick = onAddAccountClick
            )
        }

        // Card 1: Performa & Koneksi
        item(key = "perf_card", contentType = "perf") {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                EditorialCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MuseColors.SurfaceWhite,
                    borderColor = MuseColors.BorderSubtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonitorSectionHeading(
                                icon = Icons.Rounded.BarChart, title = "Performa & Koneksi",
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = telemetry.lastUpdatedText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MuseColors.TextMuted
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val primaryMetric = when {
                                telemetry.isProbing -> "..."
                                telemetry.museOnline == true -> telemetry.museLatencyMs?.toString() ?: "—"
                                telemetry.museOnline == false -> "Off"
                                else -> "${telemetry.appHeapUsedMb}"
                            }
                            val primaryUnit = when {
                                telemetry.isProbing -> "uji koneksi"
                                telemetry.museOnline == true -> "ms muse.ai"
                                telemetry.museOnline == false -> "muse.ai offline"
                                else -> "MB heap"
                            }
                            Text(
                                text = primaryMetric,
                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, fontWeight = FontWeight.Bold),
                                color = if (telemetry.museOnline == false) MuseColors.StatusDanger else MuseColors.TextPrimary
                            )
                            Text(
                                text = primaryUnit,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MuseColors.TextSecondary,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }

                        HorizontalDivider(color = MuseColors.BorderSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonitorMetric(Icons.Rounded.Memory, "${telemetry.deviceRamPercent}%", "RAM HP", Modifier.weight(1f))
                            VerticalDivider(Modifier.height(31.dp), color = MuseColors.BorderSubtle)
                            MonitorMetric(Icons.Rounded.Storage, formatBytes(telemetry.profileStorageBytes), "Memori", Modifier.weight(1.16f))
                            VerticalDivider(Modifier.height(31.dp), color = MuseColors.BorderSubtle)
                            MonitorMetric(Icons.Rounded.Language, "${telemetry.appHeapUsedMb} MB", "App", Modifier.weight(0.95f), onRefreshTelemetry)
                        }
                    }
                }
            }
        }

        // Card 2: Aktivitas 7 Hari
        item(key = "activity_card", contentType = "activity") {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                EditorialCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MuseColors.SurfaceWhite,
                    borderColor = MuseColors.BorderSubtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonitorSectionHeading(
                                icon = Icons.Rounded.CalendarToday,
                                title = "Aktivitas 7 Hari",
                                subtitle = "Ringkasan Mingguan",
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = MuseColors.AccentSoft
                            ) {
                                Text(
                                    text = "$weekTotal sesi",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MuseColors.AccentText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { CapsuleBarChart(dailyActivity = dailyActivity) }
                            VerticalDivider(Modifier.height(58.dp), color = MuseColors.BorderSubtle)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$weekTotal", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.TextPrimary)
                                Text("Total Sesi", style = MaterialTheme.typography.labelSmall, color = MuseColors.TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Card 3: Status, Sesi & Kuota Akun (merged Sesi & RAM + per-account quotas)
        item(key = "ops_quota_card", contentType = "ops_quota") {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                EditorialCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MuseColors.SurfaceWhite,
                    borderColor = MuseColors.BorderSubtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonitorSectionHeading(
                                icon = Icons.Rounded.Layers, title = "Status, Sesi & Kuota",
                                modifier = Modifier.weight(1f)
                            )
                            if (warmAccountIds.isNotEmpty()) {
                                Surface(
                                    onClick = onCloseAllWarmTabs,
                                    shape = CircleShape,
                                    color = MuseColors.StatusDangerBg
                                ) {
                                    Text(
                                        text = "Bebaskan RAM",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MuseColors.StatusDangerText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactStatTile(
                                icon = Icons.Rounded.Memory,
                                label = "Tab RAM",
                                value = "${warmAccountIds.size}/${accounts.size}",
                                valueColor = if (warmAccountIds.isNotEmpty()) MuseColors.StatusLiveText else MuseColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            CompactStatTile(
                                icon = Icons.Rounded.Cookie,
                                label = "Cookie Login",
                                value = "${cookieAccountIds.size}/${accounts.size}",
                                valueColor = if (cookieAccountIds.isNotEmpty()) MuseColors.StatusInfoText else MuseColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            CompactStatTile(
                                icon = Icons.Rounded.Sync,
                                label = "Kuota Sync",
                                value = "$syncedCount/${accounts.size}",
                                valueColor = if (syncedCount > 0) MuseColors.AccentText else MuseColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (accounts.isEmpty()) {
                            Text(
                                text = "Belum ada akun Muse. Tambahkan akun untuk mulai memantau sesi, RAM, dan kuota.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MuseColors.TextSecondary
                            )
                        } else {
                            accounts.forEach { account ->
                                val isWarm = account.id in warmAccountIds
                                val hasCookie = account.id in cookieAccountIds
                                val quota = account.usageQuota
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MuseColors.SurfaceSoft)
                                        .clickable { onOpenAccount(account) }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            AccountAvatar(account = account, size = 38.dp, showLiveDot = isWarm)
                                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = account.label,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = MuseColors.TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    AccountUnreadBadge(account.unreadCount)
                                                }
                                                val stateText = buildString {
                                                    append(if (isWarm) "RAM Aktif" else "Standby")
                                                    if (hasCookie) append(" • Login")
                                                    if (!account.vmState.isNullOrBlank()) append(" • VM ${account.vmState}")
                                                    if (account.sessionExpired) append(" • Kedaluwarsa")
                                                }
                                                Text(
                                                    text = stateText,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                    color = if (account.sessionExpired) MuseColors.StatusDanger else MuseColors.TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                onClick = { if (isWarm) onSyncAccountQuota(account) else onOpenAccount(account) },
                                                shape = CircleShape,
                                                color = if (isWarm) MuseColors.AccentSoft else MuseColors.Accent
                                            ) {
                                                Text(
                                                    text = if (isWarm) "Sync" else "Buka",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isWarm) MuseColors.AccentText else Color.White,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                            if (isWarm) {
                                                Surface(
                                                    onClick = { onCloseWarmTab(account) },
                                                    shape = CircleShape,
                                                    color = MuseColors.StatusDangerBg
                                                ) {
                                                    Text(
                                                        text = "Tutup",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = MuseColors.StatusDangerText,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            } else if (hasCookie) {
                                                Surface(
                                                    onClick = { onResetSession(account) },
                                                    shape = CircleShape,
                                                    color = MuseColors.SurfaceWhite
                                                ) {
                                                    Text(
                                                        text = "Reset",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MuseColors.TextSecondary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (quota != null) {
                                        quota.weeklyUsedPercent?.let { usedPct ->
                                            val leftPct = (100 - usedPct).coerceIn(0, 100)
                                            val barColor = when {
                                                usedPct >= 90 -> MuseColors.StatusDanger
                                                usedPct >= 70 -> Color(0xFFF2994A)
                                                else -> MuseColors.StatusLive
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "Weekly" + if (quota.weeklyResetText.isNotEmpty()) " • Reset ${quota.weeklyResetText}" else "",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                                        color = MuseColors.TextMuted
                                                    )
                                                    Text(
                                                        text = "Sisa $leftPct%",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                                        color = MuseColors.TextPrimary
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(5.dp)
                                                        .clip(CircleShape)
                                                        .background(MuseColors.SurfaceWhite)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth((usedPct.coerceIn(0, 100) / 100f).coerceAtLeast(if (usedPct > 0) 0.04f else 0f))
                                                            .fillMaxHeight()
                                                            .clip(CircleShape)
                                                            .background(barColor)
                                                    )
                                                }
                                            }
                                        }

                                        if (quota.additionalUsedPercent != null || quota.additionalLeftText.isNotEmpty()) {
                                            val extraInfo = buildString {
                                                append("Additional: ")
                                                if (quota.additionalLeftText.isNotEmpty()) {
                                                    append(quota.additionalLeftText)
                                                } else if (quota.additionalUsedPercent != null) {
                                                    append("Sisa ${(100 - quota.additionalUsedPercent).coerceIn(0, 100)}%")
                                                }
                                            }
                                            Text(
                                                text = extraInfo,
                                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                                color = MuseColors.StatusInfoText
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Kuota belum tersinkron. Tekan ${if (isWarm) "Sync" else "Buka"} setelah login muse.ai.",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = MuseColors.TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonitorSectionHeading(icon: ImageVector, title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = RoundedCornerShape(11.dp), color = MuseColors.SurfaceSoft) {
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = MuseColors.AccentText, modifier = Modifier.size(21.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (subtitle != null) Text(subtitle, color = MuseColors.TextSecondary,
                style = MaterialTheme.typography.labelSmall, maxLines = 2)
            Text(title, color = MuseColors.TextPrimary, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MonitorMetric(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Row(modifier.clip(RoundedCornerShape(8.dp))
        .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
        .padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, null, tint = MuseColors.TextSecondary, modifier = Modifier.size(17.dp))
        Column(Modifier.weight(1f)) {
            Text(value, color = MuseColors.TextPrimary,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, color = MuseColors.TextSecondary, style = MaterialTheme.typography.labelSmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CapsuleBarChart(dailyActivity: List<DailyActivityPoint>) {
    val maxCount = dailyActivity.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom) {
        dailyActivity.forEachIndexed { index, point ->
            val isToday = index == dailyActivity.lastIndex
            val fraction = if (point.count == 0) 0.17f else (point.count.toFloat() / maxCount).coerceIn(0.30f, 1f)
            val height by animateFloatAsState(fraction, tween(360, easing = FastOutSlowInEasing),
                label = "monitor_chart_$index")
            val tint = when {
                point.count == 0 -> MuseColors.SurfaceMuted
                isToday -> MuseColors.Accent
                else -> MuseColors.AccentBorder
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.fillMaxWidth().height(59.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.fillMaxWidth(0.77f).fillMaxHeight(height).clip(CircleShape).background(tint),
                        contentAlignment = Alignment.Center
                    ) {
                        if (point.count > 0 && height > 0.43f) Text(
                            point.count.toString(), color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
                Text(point.dayLabel, style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal),
                    color = if (isToday) MuseColors.TextPrimary else MuseColors.TextSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun CompactStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(MuseColors.SurfaceSoft)
        .heightIn(min = 62.dp).padding(horizontal = 7.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = MuseColors.TextSecondary, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MuseColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor, maxLines = 1)
    }
}
