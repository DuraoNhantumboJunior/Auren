package com.duraojnr.auren.feature.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.BuildConfig
import com.duraojnr.auren.R
import com.duraojnr.auren.playback.PlaybackViewModel
import com.duraojnr.auren.ui.designsystem.GroupedRow
import com.duraojnr.auren.ui.designsystem.InsetGroupedSection
import com.duraojnr.auren.ui.designsystem.RowAccessory
import com.duraojnr.auren.ui.designsystem.ScreenScaffold
import com.duraojnr.auren.ui.designsystem.floatingListPadding
import com.duraojnr.auren.ui.designsystem.largeTitle
import com.duraojnr.auren.ui.designsystem.rememberCollapsed
import com.duraojnr.auren.ui.navigation.LocalNavigator

/** Settings as an iOS inset-grouped list: one section per topic. */
@Composable
fun SettingsScreen() {
    val playback: PlaybackViewModel = viewModel()
    val state by playback.uiState.collectAsState()
    val navigator = LocalNavigator.current
    val listState = rememberLazyListState()
    val title = stringResource(R.string.nav_settings)

    ScreenScaffold(title = title, collapsed = rememberCollapsed(listState), onBack = { navigator.pop() }) { padding ->
        LazyColumn(state = listState, contentPadding = floatingListPadding(top = padding.calculateTopPadding())) {
            largeTitle(title)
            item(key = "output") {
                InsetGroupedSection(
                    header = stringResource(R.string.settings_output_section),
                    footer = stringResource(R.string.settings_output_footer),
                    modifier = Modifier.padding(bottom = 24.dp),
                ) {
                    state.availableOutputs.forEachIndexed { index, output ->
                        GroupedRow(
                            title = output.label,
                            onClick = { playback.selectOutput(output) },
                            accessory = if (output == state.selectedOutput) RowAccessory.Checkmark else RowAccessory.None,
                            role = Role.RadioButton,
                            showDivider = index < state.availableOutputs.lastIndex,
                        )
                    }
                }
            }
            item(key = "about") {
                InsetGroupedSection(header = stringResource(R.string.settings_about)) {
                    GroupedRow(
                        title = stringResource(R.string.settings_version),
                        onClick = null,
                        value = BuildConfig.VERSION_NAME,
                        accessory = RowAccessory.None,
                    )
                }
            }
        }
    }
}
