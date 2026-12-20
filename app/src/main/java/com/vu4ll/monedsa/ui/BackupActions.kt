package com.vu4ll.monedsa.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.vu4ll.monedsa.AppContainer
import com.vu4ll.monedsa.R
import com.vu4ll.monedsa.backup.BackupException
import com.vu4ll.monedsa.backup.BackupFile
import com.vu4ll.monedsa.backup.DriveAuth
import com.vu4ll.monedsa.ui.components.ConfirmDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What to do once Drive authorization succeeds. */
enum class DriveAction { CONNECT, BACKUP, RESTORE }

/**
 * Drive, file import/export and restore, shared by Settings and the welcome screens.
 * Create with [rememberBackupActions]; show [RestoreConfirm] next to it.
 */
class BackupActions {
    /** Text of the running step for a progress pill; null when idle. */
    var busy by mutableStateOf<Int?>(null)
        internal set

    /** A parsed backup waiting for the user to confirm the restore. */
    var pendingRestore by mutableStateOf<BackupFile?>(null)
        internal set

    internal var driveImpl: (DriveAction) -> Unit = {}
    internal var importImpl: () -> Unit = {}
    internal var exportImpl: () -> Unit = {}
    internal var restoreImpl: (BackupFile) -> Unit = {}

    fun drive(action: DriveAction) = driveImpl(action)
    fun importFile() = importImpl()
    fun exportFile() = exportImpl()
}

@Composable
fun rememberBackupActions(
    c: AppContainer,
    onMessage: (String) -> Unit,
    onRestored: () -> Unit = {},
): BackupActions {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val a = remember { BackupActions() }
    val message by rememberUpdatedState(onMessage)
    val restored by rememberUpdatedState(onRestored)
    var pendingAction by remember { mutableStateOf<DriveAction?>(null) }

    fun msg(id: Int, vararg args: Any) = message(ctx.getString(id, *args))
    fun errorMsg(e: Exception) =
        message(if (e is BackupException) e.message.orEmpty() else ctx.getString(R.string.error_drive))

    suspend fun runWithToken(action: DriveAction, token: String) {
        when (action) {
            DriveAction.CONNECT -> {
                c.prefs.setDriveConnected(true)
                msg(R.string.drive_connected)
            }
            DriveAction.BACKUP -> {
                c.drive.upload(token, c.backup.exportJson())
                c.prefs.setDriveConnected(true)
                c.prefs.setLastBackupAt(System.currentTimeMillis())
                msg(R.string.backup_done)
            }
            DriveAction.RESTORE -> {
                c.prefs.setDriveConnected(true)
                val text = c.drive.download(token)
                if (text == null) msg(R.string.no_backup_found)
                else a.pendingRestore = withContext(Dispatchers.Default) { c.backup.parse(text) }
            }
        }
    }

    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        val action = pendingAction ?: return@rememberLauncherForActivityResult
        pendingAction = null
        if (res.resultCode != Activity.RESULT_OK) {
            // A cancel returns no data; a Google-side error (e.g. no OAuth client) carries a status.
            if (res.data != null) runCatching { c.drive.handleConsentResult(res.data) }.onFailure { e ->
                android.util.Log.w("Monedsa", "Drive authorization failed", e)
                // Closing the account picker is a choice, not an error.
                if ((e as? ApiException)?.statusCode == CommonStatusCodes.CANCELED) return@onFailure
                msg(R.string.error_drive_auth, e.message.orEmpty())
            }
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            a.busy = action.progress
            try {
                when (val auth = c.drive.handleConsentResult(res.data)) {
                    is DriveAuth.Token -> runWithToken(action, auth.value)
                    is DriveAuth.NeedsConsent -> msg(R.string.error_drive)
                }
            } catch (e: Exception) {
                errorMsg(e)
            } finally {
                a.busy = null
            }
        }
    }

    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    ctx.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                }
                a.pendingRestore = withContext(Dispatchers.Default) { c.backup.parse(text) }
            } catch (e: Exception) {
                errorMsg(if (e is BackupException) e else BackupException(ctx.getString(R.string.error_import)))
            }
        }
    }

    val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val text = c.backup.exportJson()
                withContext(Dispatchers.IO) {
                    ctx.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(text) }
                }
                msg(R.string.export_done)
            } catch (e: Exception) {
                android.util.Log.w("Monedsa", "Export to file failed", e)
                msg(R.string.error_export)
            }
        }
    }

    a.driveImpl = { action ->
        if (a.busy == null) scope.launch {
            a.busy = action.progress
            try {
                when (val auth = c.drive.authorize()) {
                    is DriveAuth.Token -> runWithToken(action, auth.value)
                    is DriveAuth.NeedsConsent -> {
                        pendingAction = action
                        consent.launch(IntentSenderRequest.Builder(auth.intent.intentSender).build())
                    }
                }
            } catch (e: Exception) {
                errorMsg(e)
            } finally {
                a.busy = null
            }
        }
    }
    a.importImpl = { importFile.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
    a.exportImpl = { exportFile.launch("monedsa-backup-${java.time.LocalDate.now()}.json") }
    a.restoreImpl = { file ->
        scope.launch {
            a.busy = R.string.progress_restore
            try {
                c.backup.restore(file)
                msg(R.string.restore_done)
                restored()
            } catch (e: Exception) {
                errorMsg(if (e is BackupException) e else BackupException(ctx.getString(R.string.error_import)))
            } finally {
                a.busy = null
            }
        }
    }
    return a
}

/**
 * Asks before a parsed backup replaces the data on the device. With [replacesData] false
 * (a fresh install, only default categories) it is a calm "import" question instead.
 */
@Composable
fun RestoreConfirm(a: BackupActions, replacesData: Boolean = true) {
    val file = a.pendingRestore ?: return
    val tx = file.transactions.size
    val cats = file.categories.size
    ConfirmDialog(
        title = stringResource(if (replacesData) R.string.restore_confirm_title else R.string.onb_import_confirm_title),
        text = stringResource(if (replacesData) R.string.restore_confirm_text else R.string.onb_import_confirm_text, tx, cats),
        confirmLabel = stringResource(if (replacesData) R.string.restore else R.string.onb_import_confirm),
        dismissLabel = stringResource(R.string.cancel),
        destructive = replacesData,
        onDismiss = { a.pendingRestore = null },
        onConfirm = {
            a.pendingRestore = null
            a.restoreImpl(file)
        },
    )
}

/** Small floating "working on it" note, in place of a blocking dialog. */
@Composable
fun ProgressPill(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 6.dp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 20.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.inversePrimary,
            )
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val DriveAction.progress get() = when (this) {
    DriveAction.CONNECT -> R.string.progress_connect
    DriveAction.BACKUP -> R.string.progress_backup
    DriveAction.RESTORE -> R.string.progress_download
}
