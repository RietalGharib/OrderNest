package com.rietalgharib.ordernest.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.ThemeMode
import com.rietalgharib.ordernest.data.BusinessSettings
import com.rietalgharib.ordernest.ui.components.DialogField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(
    email: String,
    language: String,
    onLanguageChange: (String) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    settings: BusinessSettings,
    onSettingsSave: (BusinessSettings) -> Unit,
    onCatalog: () -> Unit,
    onConversations: () -> Unit,
    onGuidedTour: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    var businessName by remember(settings) { mutableStateOf(settings.businessName) }
    var currencyCode by remember(settings) { mutableStateOf(settings.currencyCode) }
    var currencyExpanded by remember { mutableStateOf(false) }
    val currencies = listOf("USD", "EGP", "EUR", "GBP", "SAR", "AED")
    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Text(stringResource(R.string.account), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp)); Text(stringResource(R.string.signed_in_as), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(email, style = MaterialTheme.typography.bodyLarge)
            HorizontalDivider(Modifier.padding(vertical = 20.dp)); Text(stringResource(R.string.business_settings), style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(10.dp))
            DialogField(businessName, { businessName = it }, R.string.business_name); Spacer(Modifier.height(10.dp))
            Box { OutlinedButton({ currencyExpanded = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) { Text(stringResource(R.string.currency), Modifier.weight(1f)); Text(currencyCode, color = MaterialTheme.colorScheme.primary); Icon(Icons.Default.ArrowDropDown, null) }; DropdownMenu(currencyExpanded, { currencyExpanded = false }) { currencies.forEach { code -> DropdownMenuItem({ Text(code) }, { currencyCode = code; currencyExpanded = false }) } } }
            Spacer(Modifier.height(10.dp)); Button({ onSettingsSave(BusinessSettings(businessName, currencyCode)) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.save_settings)) }
            Spacer(Modifier.height(10.dp)); OutlinedButton(onCatalog, Modifier.fillMaxWidth()) { Text(stringResource(R.string.manage_catalog)) }
            Spacer(Modifier.height(10.dp)); OutlinedButton(onConversations, Modifier.fillMaxWidth()) { Text(stringResource(R.string.manage_conversations)) }
            HorizontalDivider(Modifier.padding(vertical = 20.dp)); Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) { SegmentedButton(language == "en", { onLanguageChange("en") }, SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.english)) }; SegmentedButton(language == "ar", { onLanguageChange("ar") }, SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.arabic)) } }
            HorizontalDivider(Modifier.padding(vertical = 20.dp)); Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) { SegmentedButton(themeMode == ThemeMode.System, { onThemeModeChange(ThemeMode.System) }, SegmentedButtonDefaults.itemShape(0, 3)) { Text(stringResource(R.string.theme_system)) }; SegmentedButton(themeMode == ThemeMode.Light, { onThemeModeChange(ThemeMode.Light) }, SegmentedButtonDefaults.itemShape(1, 3)) { Text(stringResource(R.string.theme_light)) }; SegmentedButton(themeMode == ThemeMode.Dark, { onThemeModeChange(ThemeMode.Dark) }, SegmentedButtonDefaults.itemShape(2, 3)) { Text(stringResource(R.string.theme_dark)) } }
            HorizontalDivider(Modifier.padding(vertical = 20.dp)); Text(stringResource(R.string.help), style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(10.dp))
            OutlinedButton(onGuidedTour, Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(10.dp)) { Icon(Icons.Default.Info, null); Spacer(Modifier.padding(4.dp)); Text(stringResource(R.string.show_me_around)) }
            Spacer(Modifier.height(20.dp)); OutlinedButton(onSignOut, Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(10.dp)) { Icon(Icons.AutoMirrored.Filled.ExitToApp, null); Spacer(Modifier.padding(4.dp)); Text(stringResource(R.string.sign_out)) }
        }
    }
}
