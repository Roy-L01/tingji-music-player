package com.listenlocal.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.listenlocal.app.data.ListenEvent
import com.listenlocal.app.domain.StatsCalculator
import com.listenlocal.app.domain.YearStats
import com.listenlocal.app.domain.formatCompactDuration
import com.listenlocal.app.domain.formatDuration
import com.listenlocal.app.domain.formatTrackDuration
import com.listenlocal.app.domain.minutesLabel
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    events: List<ListenEvent>,
    dailyGoalMinutes: Int,
    onBack: () -> Unit,
    onOpenReport: (YearStats) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val years = remember(events) { StatsCalculator.availableYears(events, zone) }
    var selectedYear by rememberSaveable { mutableIntStateOf(today.year) }
    LaunchedEffect(years) {
        if (selectedYear !in years && years.isNotEmpty()) selectedYear = years.first()
    }
    val stats = remember(events, selectedYear) {
        StatsCalculator.calculate(events, selectedYear, zone)
    }
    val todayMs = remember(events, today) { StatsCalculator.listenedOn(events, today, zone) }
    val week = remember(events, today) { StatsCalculator.lastDays(events, today, 7, zone) }
    val goalMs = dailyGoalMinutes * 60_000L
    val goalProgress = if (goalMs > 0L) (todayMs.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f) else 0f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            FilledTonalIconButton(
                onClick = onBack,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回本地音乐")
            }
            Spacer(Modifier.height(10.dp))
            PageHeader(
                eyebrow = "LISTENING · YEAR IN REVIEW",
                title = "聆听统计",
                subtitle = "只记录真正播放的时间。暂停、缓冲与静音期间都不计入。",
            )
            Spacer(Modifier.height(18.dp))
        }

        item(key = "years") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                years.forEach { year ->
                    FilterChip(
                        selected = year == selectedYear,
                        onClick = { selectedYear = year },
                        label = { Text("$year 年") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }

        item(key = "today-goal") {
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                "今日已听",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${minutesLabel(todayMs)} 分钟",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "每日目标 $dailyGoalMinutes 分钟",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                if (todayMs >= goalMs && todayMs > 0L) "今日目标已达成"
                                else "完成 ${(goalProgress * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (todayMs >= goalMs && todayMs > 0L) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { goalProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    )
                    SparklineWeek(week = week)
                }
            }
        }

        item(key = "year-hero") {
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 22.dp) {
                Column {
                    Text(
                        "${selectedYear} 年度累计聆听",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = formatDuration(stats.totalMs),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (stats.totalMs == 0L) "播放一首喜欢的歌，年度唱片就开始转动。"
                        else "这是只属于你的本地音乐年度痕迹。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item(key = "summary") {
            val metrics = listOf(
                "有效播放" to "${stats.playCount} 次",
                "听过歌曲" to "${stats.uniqueSongs} 首",
                "活跃天数" to "${stats.activeDays} 天",
                "最长连续" to "${stats.longestStreak} 天",
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                metrics.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { (label, value) ->
                            GlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(112.dp),
                                padding = 16.dp,
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "monthly") {
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
                Column {
                    SectionTitle("月度聆听分布")
                    MonthlyBars(monthly = stats.monthlyMs)
                    if (stats.totalMs > 0L) {
                        Spacer(Modifier.height(12.dp))
                        val bestIndex = stats.monthlyMs.indices.maxByOrNull { stats.monthlyMs[it] } ?: 0
                        val bestMs = stats.monthlyMs.getOrElse(bestIndex) { 0L }
                        if (bestMs > 0L) {
                            Text(
                                "听得最多的月份是 ${bestIndex + 1} 月，共 ${formatCompactDuration(bestMs)}。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item(key = "top-songs") {
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
                Column {
                    SectionTitle("年度循环单曲")
                    if (stats.topSongs.isEmpty()) {
                        Text(
                            "还没有曲目数据，去播放一首本地音乐吧。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        stats.topSongs.forEachIndexed { index, song ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "%02d".format(index + 1),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(28.dp),
                                )
                                Artwork(
                                    seed = song.songId,
                                    label = song.title,
                                    modifier = Modifier.size(44.dp),
                                    corner = 12.dp,
                                    glyphSize = 16,
                                )
                                Spacer(Modifier.size(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        song.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        song.artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.size(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        formatCompactDuration(song.listenedMs),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        "${song.plays} 次有效播放",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (index < stats.topSongs.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            }
                        }
                    }
                }
            }
        }

        if (stats.topArtists.isNotEmpty()) {
            item(key = "top-artists") {
                GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
                    Column {
                        SectionTitle("最常相伴的艺术家")
                        val maxMs = stats.topArtists.first().listenedMs.coerceAtLeast(1L)
                        stats.topArtists.forEachIndexed { index, artist ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "${index + 1}. ${artist.name}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        formatCompactDuration(artist.listenedMs),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { artist.listenedMs.toFloat() / maxMs.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(5.dp)),
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "report-button") {
            Button(
                onClick = { onOpenReport(stats) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(vertical = 15.dp),
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("生成 ${selectedYear} 年度长图")
            }
        }

        item(key = "note") {
            Text(
                text = "统计按本地时区归属自然日与年份；有效播放指单次聆听满 30 秒或自然播放完毕。",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun SparklineWeek(week: List<Pair<LocalDate, Long>>) {
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    val maxMs = week.maxOfOrNull { it.second } ?: 0L
    Column {
        Text(
            "近 7 天",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            week.forEach { (date, value) ->
                val fraction = if (maxMs > 0L) value.toFloat() / maxMs.toFloat() else 0f
                val barHeight = (54f * fraction).coerceAtLeast(if (value > 0L) 5f else 2f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(barHeight.dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                            .background(
                                if (date == week.last().first) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.secondary.copy(alpha = if (value > 0L) 0.72f else 0.2f)
                            ),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        labels.getOrElse(date.dayOfWeek.value - 1) { "" },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (date == week.last().first) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyBars(monthly: List<Long>) {
    val maxMs = monthly.maxOrNull() ?: 0L
    val currentMonth = LocalDate.now().monthValue
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            monthly.forEachIndexed { index, value ->
                val fraction = if (maxMs > 0L) value.toFloat() / maxMs.toFloat() else 0f
                val barHeight = (100f * fraction).coerceAtLeast(if (value > 0L) 6f else 2f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight.dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(
                            if (index + 1 == currentMonth) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondary.copy(alpha = if (value > 0L) 0.72f else 0.2f)
                        ),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            (1..12).forEach { month ->
                Text(
                    text = month.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (month == currentMonth) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}
