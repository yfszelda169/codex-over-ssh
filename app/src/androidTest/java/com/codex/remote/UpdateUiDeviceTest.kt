package com.codex.remote

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.codex.remote.domain.AppThemeMode
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.AppUpdateInfo
import com.codex.remote.i18n.AppLanguage
import com.codex.remote.i18n.ProvideAppLanguage
import com.codex.remote.ui.screens.SettingsScreen
import com.codex.remote.ui.screens.UpdateDialog
import com.codex.remote.ui.theme.CodexRemoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateUiDeviceTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun settingsExposesUpdateCheckInEnglish() {
        var clicks = 0
        composeRule.setContent {
            CodexRemoteTheme(themeMode = AppThemeMode.LIGHT) {
                ProvideAppLanguage(AppLanguage.ENGLISH) {
                    SettingsScreen(
                        state = AppUiState(
                            lastUpdateCheckAt = 1_797_200_000_000L,
                        ),
                        onBack = {},
                        onOpenConnections = {},
                        onOpenRootPicker = {},
                        onNavigateRootPicker = {},
                        onChooseRoot = {},
                        onCloseRootPicker = {},
                        onOpenRemoteSettings = {},
                        onCheckUpdate = { clicks += 1 },
                        onSaveFontSettings = {},
                        onSetThemeMode = {},
                        onSetDataSaverMode = {},
                        onSetSshKeepAliveSeconds = {},
                        onSetNotificationsEnabled = {},
                        onSaveCustomDataSaverSettings = {},
                        onSetPermissionMode = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Check for updates")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun updateDialogShowsVersionNotesAndInstallAction() {
        var installs = 0
        composeRule.setContent {
            CodexRemoteTheme(themeMode = AppThemeMode.LIGHT) {
                ProvideAppLanguage(AppLanguage.ENGLISH) {
                    UpdateDialog(
                        update = AppUpdateInfo(
                            versionName = "0.5.9",
                            downloadUrl = "https://github.com/yfszelda169/codex-over-ssh/releases/download/v0.5.9/codex-0.5.9-release.apk",
                            releaseNotes = "Bug fixes",
                            assetSizeBytes = 4_600_000,
                        ),
                        currentVersion = "0.5.8",
                        downloading = false,
                        progress = null,
                        readyToInstall = false,
                        error = null,
                        onDismiss = {},
                        onDownloadOrInstall = { installs += 1 },
                        onCancelDownload = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("New version 0.5.9 available").assertIsDisplayed()
        composeRule.onNodeWithText("Bug fixes").assertIsDisplayed()
        composeRule.onNodeWithText("Download and install").assertIsDisplayed().performClick()
        assertEquals(1, installs)
    }
}
