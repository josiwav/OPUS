// TransferSection.kt

package com.mochyy.mochymusic.ui.screens.settings.storage

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.mochyy.mochymusic.ui.theme.OpusForeground
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.screens.library.showConfirm
import com.mochyy.mochymusic.viewmodels.TransferStep
import com.mochyy.mochymusic.viewmodels.TransferViewModel
import kotlinx.coroutines.launch

private val ZipTypes = arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")

// export your user data to one zip for a new phone, or bring such a zip back in
@Composable
internal fun TransferSection(
    viewModel: TransferViewModel = hiltViewModel(),
    showProfileExplanation: Boolean = false,
) {
    val export by viewModel.export.collectAsState()
    val import by viewModel.import.collectAsState()
    val menuState = LocalMenuState.current
    val scope = rememberCoroutineScope()
    var checkError by remember { mutableStateOf<String?>(null) }
    var waitingForPermission by remember { mutableStateOf<Uri?>(null) }

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) viewModel.exportTo(uri)
    }
    // local songs come back through the phone's music library, a no still imports everything else
    val audioPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        waitingForPermission?.let(viewModel::importFrom)
        waitingForPermission = null
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        checkError = null
        scope.launch {
            viewModel.check(uri)
                .onSuccess { manifest ->
                    if (viewModel.wantsAudioPermission(manifest)) {
                        waitingForPermission = uri
                        audioPermission.launch(TransferViewModel.AudioPermission)
                    } else {
                        viewModel.importFrom(uri)
                    }
                }
                .onFailure { checkError = it.message }
        }
    }

    val importTitle = stringResource(R.string.storage_import_title)
    val importMessage = stringResource(R.string.storage_import_message)
    val importAction = stringResource(R.string.storage_import_action)
    val introduction = stringResource(if (showProfileExplanation) R.string.opus_profile_transfer_heading else R.string.storage_transfer_title)
    if (showProfileExplanation) {
        val questionEnd = introduction.indexOfAny(charArrayOf('?', '？', '؟', ';'))
        val question = if (questionEnd < 0) introduction else introduction.substring(0, questionEnd + 1)
        val subtitle = if (questionEnd < 0) "" else introduction.substring(questionEnd + 1).trim()
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(R.drawable.opus_profile_exchange), null, Modifier.size(94.dp, 40.dp), tint = Color.Unspecified)
            Spacer(Modifier.height(12.dp))
            Text(question, style = storageText(22f, FontWeight.Bold, OpusForeground), textAlign = TextAlign.Center)
            if (subtitle.isNotBlank()) Text(subtitle, style = storageText(17f, FontWeight.SemiBold, OpusForeground),
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            Text(stringResource(R.string.opus_profile_transfer_description), style = storageText(14f, FontWeight.Normal, StorageMuted),
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp, start = 6.dp, end = 6.dp))
        }
    } else {
        Text(introduction, style = storageText(17f, FontWeight.SemiBold), modifier = Modifier.padding(horizontal = 2.dp))
    }
    StorageActionGroup(Modifier.padding(top = 12.dp), grouped = !showProfileExplanation) {
        StorageActionButton(
            grouped = !showProfileExplanation,
            label = stringResource(R.string.storage_export_user_data),
            icon = R.drawable.podium_share.takeIf { showProfileExplanation },
            // quiet until it's running, then it says how far along it is
            detail = when (val step = export) {
                is TransferStep.Working -> step.progress?.let { stringResource(R.string.storage_transfer_exporting_percent, (it * 100).toInt()) }
                    ?: stringResource(R.string.storage_transfer_exporting)
                TransferStep.Done -> stringResource(R.string.storage_transfer_exported)
                is TransferStep.Failed -> step.message
                TransferStep.Idle -> null
            },
            enabled = export !is TransferStep.Working && import !is TransferStep.Working,
            onClick = { exportPicker.launch(viewModel.exportFileName()) },
        )
        if (!showProfileExplanation) StorageDivider()
        StorageActionButton(
            grouped = !showProfileExplanation,
            label = stringResource(R.string.storage_import_user_data),
            icon = R.drawable.download.takeIf { showProfileExplanation },
            detail = when (val step = import) {
                is TransferStep.Working -> step.progress?.let { stringResource(R.string.storage_transfer_importing_percent, (it * 100).toInt()) }
                    ?: stringResource(R.string.storage_transfer_importing)
                TransferStep.Done -> stringResource(R.string.storage_transfer_restarting)
                is TransferStep.Failed -> step.message
                TransferStep.Idle -> checkError
            },
            danger = true,
            enabled = export !is TransferStep.Working && import !is TransferStep.Working && import !is TransferStep.Done,
            onClick = {
                menuState.showConfirm(title = importTitle, message = importMessage, action = importAction) {
                    viewModel.clearImport()
                    importPicker.launch(ZipTypes)
                }
            },
        )
    }
}
