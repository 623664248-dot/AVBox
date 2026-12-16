package com.github.avbox.osc.ui.page

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.avbox.osc.R
import com.github.avbox.osc.ui.ConfigManageActivity
import com.github.avbox.osc.ui.PageRoute
import com.github.avbox.osc.ui.platform.DohOptions
import com.github.avbox.osc.ui.platform.PlatformNavigator
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.ui.settings.SettingsLinks
import com.github.avbox.osc.util.DefaultConfig
import com.github.avbox.osc.util.HistoryHelper
import com.github.avbox.osc.util.SpiderStorageNotice
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_off
import com.github.avbox.shared.ui.resources.settings_history_limit_value
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/** Settings top-card custom image, kept in the app-private files dir. */
private const val CustomImageFileName = "settings_custom_image"

/** Decode [bytes] downsampled so the long edge is at most [maxDim] px. */
private fun decodeSampled(bytes: ByteArray, maxDim: Int = 1024): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxDim || bounds.outHeight / (sample * 2) >= maxDim) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}

@Composable
fun SettingsPageHost(contentPadding: PaddingValues = PaddingValues(0.dp)) {
    val vm: SettingsViewModel = viewModel()
    val state by vm.state
    val searchSettings by vm.searchSettings.collectAsStateWithLifecycle()
    val ui by vm.uiSettings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val versionName = remember { DefaultConfig.appVersionName(context) ?: "" }

    // Custom top-card image: saved bytes live in filesDir; a fresh pick stays
    // pending (preview only) until the dialog confirms it.
    val customImageFile = remember { File(context.filesDir, CustomImageFileName) }
    var customImage by remember {
        mutableStateOf(
            runCatching {
                if (customImageFile.isFile) decodeSampled(customImageFile.readBytes()) else null
            }.getOrNull(),
        )
    }
    var pendingImageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingPickCallback by remember { mutableStateOf<((ImageBitmap?) -> Unit)?>(null) }
    val pickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val callback = pendingPickCallback
        pendingPickCallback = null
        if (uri == null) {
            callback?.invoke(null)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val picked = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@runCatching null
                    val bitmap = decodeSampled(bytes) ?: return@runCatching null
                    bytes to bitmap
                }.getOrNull()
            }
            if (picked != null) {
                pendingImageBytes = picked.first
                callback?.invoke(picked.second)
            } else {
                callback?.invoke(null)
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.refreshState()
        vm.refreshCacheSizeIfStale()
    }

    val offLabel = stringResource(Res.string.common_off)
    val dohOptions = remember(offLabel) {
        DohOptions.provider().mapIndexed { index, name -> if (index == 0) offLabel else name }
    }
    val noAppForLink = context.getString(R.string.toast_no_app_for_link)
    val historyLimitOptions = listOf(0, 1, 2).map {
        stringResource(Res.string.settings_history_limit_value, HistoryHelper.getHisNum(it))
    }
    val historyLimitLabel = stringResource(
        Res.string.settings_history_limit_value,
        HistoryHelper.getHisNum(searchSettings.historyNumIndex),
    )

    SettingsPage(
        ui = SettingsPageUi(
            versionName = versionName,
            cacheSizeText = state.cacheSizeText,
            defaultLoadLive = ui.defaultLoadLive,
            historyLimitLabel = historyLimitLabel,
            historyLimitOptions = historyLimitOptions,
            historyNumIndex = searchSettings.historyNumIndex,
            dohOptions = dohOptions,
            dohIndex = ui.dohIndex,
            customImage = customImage,
            customImageEditable = true,
        ),
        actions = SettingsPageActions(
            openConfig = { mode -> ConfigManageActivity.start(context, mode) },
            openTheme = { PageRoute.THEME_SETTINGS.start(context) },
            openPlaySettings = { PageRoute.PLAY_SETTINGS.start(context) },
            openPreference = { PageRoute.PREFERENCE_SETTINGS.start(context) },
            openGithub = {
                SpiderStorageNotice.suppress()
                if (!PlatformNavigator.openUrl(SettingsLinks.GITHUB_REPO)) {
                    PlatformToast.show(noAppForLink)
                }
            },
            setDefaultLoadLive = vm.uiActions.setDefaultLoadLive,
            setHistoryLimit = vm::setHistoryNumIndex,
            setDohIndex = vm.uiActions.setDohIndex,
            clearCache = { onCleared -> vm.clearCache(onCleared) },
            pickCustomImage = { onPicked ->
                pendingPickCallback = onPicked
                pickLauncher.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly,
                    ),
                )
            },
            applyCustomImage = { picked, reset ->
                val bytes = pendingImageBytes
                pendingImageBytes = null
                when {
                    reset -> {
                        customImage = null
                        scope.launch(Dispatchers.IO) {
                            runCatching { customImageFile.delete() }
                        }
                    }
                    picked && bytes != null -> {
                        customImage = decodeSampled(bytes)
                        scope.launch(Dispatchers.IO) {
                            runCatching { customImageFile.writeBytes(bytes) }
                        }
                    }
                }
            },
        ),
        contentPadding = contentPadding,
    )
}
