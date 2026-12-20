package com.vu4ll.monedsa.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.SyncDisabled
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vu4ll.monedsa.AppContainer
import com.vu4ll.monedsa.R
import com.vu4ll.monedsa.backup.BackupWorker
import com.vu4ll.monedsa.data.AutoBackup
import com.vu4ll.monedsa.data.Prefs
import com.vu4ll.monedsa.data.Settings
import com.vu4ll.monedsa.ui.components.ChoiceSheet
import com.vu4ll.monedsa.ui.components.OptionText
import com.vu4ll.monedsa.ui.components.Segment
import com.vu4ll.monedsa.ui.components.SegmentedPills
import kotlinx.coroutines.launch

private const val CONTACT_EMAIL = "contact@vu4ll.nl"

private enum class Page { WELCOME, FEATURES, V1, BACKUP }

/**
 * Swipeable first-launch introduction: what the app does, the currency, bringing data
 * over from 1.6 and setting up a Drive backup. [onDone] runs on finish or skip.
 */
@Composable
fun OnboardingScreen(c: AppContainer, s: Settings, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val fromV1 = remember { c.prefs.cameFromV1() }
    // 1.6 users see the "bring your data" page right after the greeting.
    val pages = remember(fromV1) {
        if (fromV1) listOf(Page.WELCOME, Page.V1, Page.FEATURES, Page.BACKUP)
        else listOf(Page.WELCOME, Page.FEATURES, Page.V1, Page.BACKUP)
    }
    val pager = rememberPagerState { pages.size }
    var imported by rememberSaveable { mutableStateOf<Int?>(null) }
    val backup = rememberBackupActions(
        c,
        onMessage = { scope.launch { snackbar.showSnackbar(it) } },
        onRestored = {
            // Count comes from the database, so it is right for both file and Drive restores.
            scope.launch {
                imported = c.db.transactions().all().size
                val next = pages.indexOf(Page.V1) + 1
                if (pages[pager.currentPage] == Page.V1 && next < pages.size) pager.animateScrollToPage(next)
            }
        },
    )
    val last = pager.currentPage == pages.lastIndex

    BackHandler(pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    // Surface (not a plain Box) so text gets the theme's content colour.
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                AnimatedVisibility(!last, enter = fadeIn(), exit = fadeOut()) {
                    TextButton(onClick = onDone) { Text(stringResource(R.string.onb_skip)) }
                }
            }
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { i ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (pages[i]) {
                        Page.WELCOME -> WelcomePage(fromV1)
                        Page.FEATURES -> FeaturesPage(c, s)
                        Page.V1 -> V1Page(fromV1, imported, backup) {
                            ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$CONTACT_EMAIL")))
                        }
                        Page.BACKUP -> BackupPage(c, s, backup)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 28.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Dots(pages.size, pager.currentPage)
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    },
                    modifier = Modifier.height(52.dp),
                ) {
                    Text(stringResource(if (last) R.string.onb_start else R.string.onb_next))
                    if (!last) {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp))
                    }
                }
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(backup.busy != null, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut()) {
                var lastText by remember { mutableStateOf(R.string.progress_backup) }
                backup.busy?.let { lastText = it }
                ProgressPill(stringResource(lastText))
            }
            SnackbarHost(snackbar)
        }
    } }
    // Before anything was imported here the device only holds the default categories.
    RestoreConfirm(backup, replacesData = imported != null)
}

@Composable
private fun WelcomePage(fromV1: Boolean) {
    Spacer(Modifier.height(24.dp))
    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(200.dp))
    Title(if (fromV1) R.string.onb_welcome_back_title else R.string.onb_welcome_title)
    Body(stringResource(if (fromV1) R.string.onb_welcome_back_text else R.string.onb_welcome_text))
    Spacer(Modifier.height(28.dp))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Chip(Icons.Outlined.Lock, R.string.onb_welcome_point_private)
        Chip(Icons.Outlined.CloudDone, R.string.onb_welcome_point_drive)
    }
}

@Composable
private fun FeaturesPage(c: AppContainer, s: Settings) {
    val scope = rememberCoroutineScope()
    var pickCurrency by remember { mutableStateOf(false) }
    Spacer(Modifier.height(16.dp))
    Title(R.string.onb_features_title)
    Spacer(Modifier.height(20.dp))
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Feature(Icons.Outlined.SwapVert, R.string.onb_feature_tx, R.string.onb_feature_tx_desc)
        Feature(Icons.Outlined.BarChart, R.string.onb_feature_month, R.string.onb_feature_month_desc)
        Feature(Icons.Outlined.Category, R.string.onb_feature_categories, R.string.onb_feature_categories_desc)
        Feature(Icons.Outlined.Search, R.string.onb_feature_search, R.string.onb_feature_search_desc)
        Feature(Icons.Outlined.Palette, R.string.onb_feature_look, R.string.onb_feature_look_desc)
    }
    Spacer(Modifier.height(24.dp))
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable { pickCurrency = true },
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            OptionText(Format.symbol(s.currency).takeLast(1), true)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.currency), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(currencyName(s.currency), style = MaterialTheme.typography.bodyLarge)
            }
            Text(stringResource(R.string.onb_change), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
    Spacer(Modifier.height(24.dp))
    if (pickCurrency) ChoiceSheet(
        stringResource(R.string.currency), Prefs.CURRENCIES, s.currency, { it }, { pickCurrency = false }, { currencyName(it) },
        leading = { code, sel -> OptionText(Format.symbol(code).takeLast(1), sel) },
    ) { scope.launch { c.prefs.setCurrency(it) } }
}

@Composable
private fun V1Page(fromV1: Boolean, imported: Int?, backup: BackupActions, onEmail: () -> Unit) {
    Spacer(Modifier.height(24.dp))
    Badge(if (imported != null) Icons.Outlined.CheckCircle else Icons.Outlined.History)
    Title(
        when {
            imported != null -> R.string.onb_v1_done_title
            fromV1 -> R.string.onb_v1_title_detected
            else -> R.string.onb_v1_title
        },
    )
    if (imported != null) {
        Body(pluralStringResource(R.plurals.onb_v1_done, imported, imported))
        return
    }
    Body(stringResource(R.string.onb_v1_text))
    Spacer(Modifier.height(28.dp))
    Button(onClick = backup::importFile, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Icon(Icons.Outlined.FileOpen, null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.import_file))
    }
    Spacer(Modifier.height(24.dp))
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.onb_v1_no_file_title), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.onb_v1_no_file_text, CONTACT_EMAIL),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onEmail, modifier = Modifier.padding(top = 4.dp)) {
                Icon(Icons.Outlined.MailOutline, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(CONTACT_EMAIL)
            }
        }
    }
    if (!fromV1) {
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.onb_v1_new_user), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun BackupPage(c: AppContainer, s: Settings, backup: BackupActions) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    Spacer(Modifier.height(24.dp))
    Badge(if (s.driveConnected) Icons.Outlined.CloudDone else Icons.Outlined.CloudUpload)
    Title(R.string.onb_backup_title)
    Body(stringResource(R.string.onb_backup_text))
    Spacer(Modifier.height(28.dp))
    if (!s.driveConnected) {
        Button(onClick = { backup.drive(DriveAction.CONNECT) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.drive_connect))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { backup.drive(DriveAction.RESTORE) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Outlined.CloudDownload, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.onb_backup_restore))
        }
    } else {
        Text(stringResource(R.string.drive_connected), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(R.string.auto_backup), style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        val scheme = MaterialTheme.colorScheme
        val modes = AutoBackup.entries
        SegmentedPills(
            segments = listOf(
                Segment(stringResource(R.string.auto_off), Icons.Outlined.SyncDisabled, scheme.primaryContainer, scheme.onPrimaryContainer),
                Segment(stringResource(R.string.auto_daily), Icons.Outlined.Today, scheme.primaryContainer, scheme.onPrimaryContainer),
                Segment(stringResource(R.string.auto_weekly), Icons.Outlined.CalendarViewWeek, scheme.primaryContainer, scheme.onPrimaryContainer),
            ),
            selected = modes.indexOf(s.autoBackup),
            onSelect = { i ->
                scope.launch {
                    c.prefs.setAutoBackup(modes[i])
                    BackupWorker.schedule(ctx, modes[i])
                }
            },
        )
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(onClick = { backup.drive(DriveAction.RESTORE) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Outlined.CloudDownload, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.onb_backup_restore))
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(
        stringResource(R.string.onb_backup_later), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun Title(@StringRes id: Int) {
    Spacer(Modifier.height(20.dp))
    Text(
        stringResource(id), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Body(text: String) {
    Spacer(Modifier.height(10.dp))
    Text(
        text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Large round brass icon at the top of a page. */
@Composable
private fun Badge(icon: ImageVector) {
    Box(
        Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(44.dp))
    }
}

@Composable
private fun Chip(icon: ImageVector, @StringRes text: Int) {
    Row(
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Feature(icon: ImageVector, @StringRes title: Int, @StringRes desc: Int) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Page indicator: the current page is a wider brass pill. */
@Composable
private fun Dots(count: Int, current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val on = i == current
            val w by animateDpAsState(if (on) 22.dp else 8.dp, label = "dot$i")
            val color by animateColorAsState(
                if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, label = "dotc$i",
            )
            Box(Modifier.height(8.dp).width(w).clip(CircleShape).background(color))
        }
    }
}
