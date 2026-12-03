package com.rietalgharib.ordernest.ui.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.data.*
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogManagementDialog(
    items: List<CatalogItem>, currencyCode: String,
    onSave: (CatalogItem) -> Unit, onToggle: (CatalogItem, Boolean) -> Unit,
    onMove: (CatalogItem, Int) -> Unit,
    onDelete: (CatalogItem) -> Unit, onDismiss: () -> Unit,
) {
    var editing by remember { mutableStateOf<CatalogItem?>(null) }
    var creating by remember { mutableStateOf(false) }
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.catalog), style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
                }
                Text(stringResource(R.string.catalog_description), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                if (items.isEmpty()) Text(stringResource(R.string.catalog_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                items.forEachIndexed { index, item ->
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(item.englishName.ifBlank { item.arabicName }, style = MaterialTheme.typography.titleMedium)
                            Text("${item.basePriceCents / 100.0} ${item.currencyCode}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { editing = item }) { Text(stringResource(R.string.edit)) }
                        }
                        Switch(item.active, { onToggle(item, it) })
                        Column { IconButton(onClick = { onMove(item, -1) }, enabled = index > 0) { Icon(Icons.Default.KeyboardArrowUp, stringResource(R.string.move_up)) }; IconButton(onClick = { onMove(item, 1) }, enabled = index < items.lastIndex) { Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.move_down)) } }
                        IconButton(onClick = { onDelete(item) }) { Icon(Icons.Default.Delete, stringResource(R.string.delete)) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = { creating = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.add_catalog_item))
                }
            }
        }
    }
    val target = editing ?: if (creating) CatalogItem(currencyCode = currencyCode, sortOrder = items.size) else null
    target?.let { item -> CatalogItemEditor(item, currencyCode, { saved -> onSave(saved); editing = null; creating = false }, { editing = null; creating = false }) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogItemEditor(initial: CatalogItem, fallbackCurrency: String, onSave: (CatalogItem) -> Unit, onDismiss: () -> Unit) {
    var item by remember(initial) { mutableStateOf(initial) }
    var price by remember(initial) { mutableStateOf(if (initial.basePriceCents == 0L) "" else "%.2f".format(initial.basePriceCents / 100.0)) }
    var advanced by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Text(stringResource(if (initial.id.isBlank()) R.string.add_catalog_item else R.string.edit_catalog_item), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                CatalogField(item.englishName, { item = item.copy(englishName = it) }, stringResource(R.string.name_english))
                CatalogField(item.arabicName, { item = item.copy(arabicName = it) }, stringResource(R.string.name_arabic))
                CatalogField(item.englishDescription, { item = item.copy(englishDescription = it) }, stringResource(R.string.description_english))
                CatalogField(item.arabicDescription, { item = item.copy(arabicDescription = it) }, stringResource(R.string.description_arabic))
                CatalogField(price, { price = it }, stringResource(R.string.base_price), KeyboardType.Decimal)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(stringResource(R.string.catalog_active)); Switch(item.active, { item = item.copy(active = it) }) }
                TextButton(onClick = { advanced = !advanced }) { Text(stringResource(if (advanced) R.string.hide_advanced else R.string.advanced_options)) }
                if (advanced) {
                    CatalogField(item.preparationDays?.toString().orEmpty(), { item = item.copy(preparationDays = it.toIntOrNull()) }, stringResource(R.string.preparation_days), KeyboardType.Number)
                    CatalogField(item.minimumQuantity.toString(), { item = item.copy(minimumQuantity = it.toIntOrNull() ?: 1) }, stringResource(R.string.minimum_quantity), KeyboardType.Number)
                    CatalogField(item.maximumQuantity?.toString().orEmpty(), { item = item.copy(maximumQuantity = it.toIntOrNull()) }, stringResource(R.string.maximum_quantity), KeyboardType.Number)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(stringResource(R.string.requires_approval)); Switch(item.alwaysRequiresApproval, { item = item.copy(alwaysRequiresApproval = it) }) }
                    Text(stringResource(R.string.deposit_rule), style = MaterialTheme.typography.titleSmall)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        DepositType.entries.forEachIndexed { index, type -> SegmentedButton(item.depositRule.type == type.name, { item = item.copy(depositRule = item.depositRule.copy(type = type.name)) }, SegmentedButtonDefaults.itemShape(index, DepositType.entries.size)) { Text(type.name) } }
                    }
                    if (item.depositRule.type != DepositType.None.name) CatalogField(item.depositRule.value.toString(), { item = item.copy(depositRule = item.depositRule.copy(value = it.toLongOrNull() ?: 0)) }, stringResource(if (item.depositRule.type == DepositType.Fixed.name) R.string.deposit_amount_minor else R.string.deposit_percentage_basis_points), KeyboardType.Number)
                    Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.catalog_options), style = MaterialTheme.typography.titleMedium)
                    item.optionGroups.forEachIndexed { index, group -> OptionGroupEditor(group, { changed -> item = item.copy(optionGroups = item.optionGroups.toMutableList().also { it[index] = changed }) }, { item = item.copy(optionGroups = item.optionGroups - group) }) }
                    OutlinedButton(onClick = { item = item.copy(optionGroups = item.optionGroups + CatalogOptionGroup(key = UUID.randomUUID().toString(), sortOrder = item.optionGroups.size)) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.add_option_group)) }
                }
                if (error) Text(stringResource(R.string.catalog_validation_error), color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(16.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    Button(onClick = {
                        val cents = parseMinorUnits(price.ifBlank { "0" })
                        val saved = item.copy(basePriceCents = cents ?: -1, currencyCode = initial.currencyCode.ifBlank { fallbackCurrency })
                        if (saved.validationErrors().isEmpty()) onSave(saved) else error = true
                    }) { Text(stringResource(R.string.save)) }
                }
            }
        }
    }
}

@Composable private fun OptionGroupEditor(group: CatalogOptionGroup, onChange: (CatalogOptionGroup) -> Unit, onDelete: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { Column(Modifier.padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(stringResource(R.string.option_group), style = MaterialTheme.typography.titleSmall); IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, stringResource(R.string.delete)) } }
        CatalogField(group.englishLabel, { onChange(group.copy(englishLabel = it)) }, stringResource(R.string.name_english))
        CatalogField(group.arabicLabel, { onChange(group.copy(arabicLabel = it)) }, stringResource(R.string.name_arabic))
        OutlinedButton(onClick = {
            val types = CatalogOptionType.entries
            val next = types[(types.indexOfFirst { it.name == group.type }.coerceAtLeast(0) + 1) % types.size]
            onChange(group.copy(type = next.name))
        }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.option_type_value, group.type)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(stringResource(R.string.required)); Switch(group.required, { onChange(group.copy(required = it)) }) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(stringResource(R.string.requires_review)); Switch(group.requiresMerchantReview, { onChange(group.copy(requiresMerchantReview = it)) }) }
        group.choices.forEachIndexed { index, choice -> ElevatedCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Column(Modifier.padding(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(stringResource(R.string.option_choice)); IconButton(onClick = { onChange(group.copy(choices = group.choices - choice)) }) { Icon(Icons.Default.Delete, null) } }
            CatalogField(choice.englishLabel, { v -> onChange(group.copy(choices = group.choices.toMutableList().also { it[index] = choice.copy(englishLabel = v) })) }, stringResource(R.string.name_english))
            CatalogField(choice.arabicLabel, { v -> onChange(group.copy(choices = group.choices.toMutableList().also { it[index] = choice.copy(arabicLabel = v) })) }, stringResource(R.string.name_arabic))
            CatalogField(if (choice.priceAdjustmentCents == 0L) "" else "%.2f".format(choice.priceAdjustmentCents / 100.0), { v -> onChange(group.copy(choices = group.choices.toMutableList().also { it[index] = choice.copy(priceAdjustmentCents = parseMinorUnits(v.ifBlank { "0" }) ?: 0) })) }, stringResource(R.string.price_adjustment), KeyboardType.Decimal)
        } } }
        TextButton(onClick = { onChange(group.copy(choices = group.choices + CatalogOptionChoice(key = UUID.randomUUID().toString(), sortOrder = group.choices.size))) }) { Text(stringResource(R.string.add_choice)) }
    } }
}

@Composable private fun CatalogField(value: String, onValueChange: (String) -> Unit, label: String, keyboardType: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(value, onValueChange, label = { Text(label) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = keyboardType), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
}
