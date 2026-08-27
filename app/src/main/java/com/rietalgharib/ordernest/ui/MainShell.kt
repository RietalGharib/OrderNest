package com.rietalgharib.ordernest.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import java.text.NumberFormat

private data class Destination(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(userId: String, email: String, onSignOut: () -> Unit) {
    val model: BusinessViewModel = viewModel(factory = BusinessViewModel.factory(userId))
    val state by model.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val destinations = listOf(
        Destination("Dashboard", Icons.Default.Home),
        Destination("Orders", Icons.AutoMirrored.Filled.List),
        Destination("Customers", Icons.Default.Person),
    )
    var selected by remember { mutableIntStateOf(0) }
    var showCustomerDialog by remember { mutableStateOf(false) }
    var showOrderDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); model.clearMessage() }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { TopAppBar(
            title = { Text(destinations[selected].label, fontWeight = FontWeight.Bold) },
            actions = { IconButton(onClick = onSignOut) { Icon(Icons.Default.Person, "Sign out") } },
        ) },
        bottomBar = { NavigationBar {
            destinations.forEachIndexed { index, destination -> NavigationBarItem(
                selected = selected == index,
                onClick = { selected = index },
                icon = { Icon(destination.icon, null) },
                label = { Text(destination.label) },
            ) }
        } },
        floatingActionButton = {
            if (selected != 0) FloatingActionButton(onClick = {
                if (selected == 1) showOrderDialog = true else showCustomerDialog = true
            }) { Icon(Icons.Default.Add, if (selected == 1) "New order" else "New customer") }
        },
    ) { padding -> when (selected) {
        0 -> DashboardScreen(email, state.orders, state.customers, Modifier.padding(padding))
        1 -> OrdersScreen(state.orders, model::advanceStatus, Modifier.padding(padding))
        else -> CustomersScreen(state.customers, Modifier.padding(padding))
    } }

    if (showCustomerDialog) CustomerDialog(
        onDismiss = { showCustomerDialog = false },
        onSave = { name, customerEmail, phone ->
            model.addCustomer(name, customerEmail, phone); showCustomerDialog = false
        },
    )
    if (showOrderDialog) OrderDialog(
        customers = state.customers,
        onDismiss = { showOrderDialog = false },
        onSave = { title, customer, amount, notes ->
            model.addOrder(title, customer, amount, notes); showOrderDialog = false
        },
    )
}

@Composable
private fun DashboardScreen(email: String, orders: List<Order>, customers: List<Customer>, modifier: Modifier) {
    val openOrders = orders.count { it.status != OrderStatus.Completed.name }
    val revenue = orders.filter { it.status == OrderStatus.Completed.name }.sumOf { it.amountCents }
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("Good to see you", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(email, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Open orders", openOrders.toString(), Modifier.weight(1f))
            StatCard("Customers", customers.size.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        StatCard("Completed revenue", money(revenue), Modifier.fillMaxWidth())
        Spacer(Modifier.height(28.dp))
        Text("Recent activity", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (orders.isEmpty()) Text("Add your first customer, then create an order.")
        else orders.take(3).forEach { Text("${it.title} · ${it.customerName}", Modifier.padding(vertical = 5.dp)) }
    }
}

@Composable
private fun OrdersScreen(orders: List<Order>, onAdvance: (Order) -> Unit, modifier: Modifier) {
    var query by remember { mutableStateOf("") }
    val filtered = orders.filter { it.title.contains(query, true) || it.customerName.contains(query, true) }
    Column(modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(query, { query = it }, label = { Text("Search orders") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) EmptyMessage("No orders yet", "Tap + after adding a customer.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { order -> OrderCard(order, onAdvance) }
        }
    }
}

@Composable
private fun CustomersScreen(customers: List<Customer>, modifier: Modifier) {
    var query by remember { mutableStateOf("") }
    val filtered = customers.filter { it.name.contains(query, true) || it.email.contains(query, true) }
    Column(modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(query, { query = it }, label = { Text("Search customers") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) EmptyMessage("No customers yet", "Tap + to add your first customer.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { customer -> Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(customer.name, fontWeight = FontWeight.Bold)
                    if (customer.email.isNotBlank()) Text(customer.email)
                    if (customer.phone.isNotBlank()) Text(customer.phone)
                }
            } }
        }
    }
}

@Composable
private fun OrderCard(order: Order, onAdvance: (Order) -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { onAdvance(order) }) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.title, fontWeight = FontWeight.Bold)
                Text(money(order.amountCents), color = MaterialTheme.colorScheme.primary)
            }
            Text(order.customerName, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(statusLabel(order.status), style = MaterialTheme.typography.labelMedium)
            Text("Tap to advance status", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun CustomerDialog(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("New customer") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Name") })
            OutlinedTextField(email, { email = it }, label = { Text("Email") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        } },
        confirmButton = { Button(onClick = { onSave(name, email, phone) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun OrderDialog(customers: List<Customer>, onDismiss: () -> Unit, onSave: (String, Customer?, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }; var notes by remember { mutableStateOf("") }
    var customer by remember { mutableStateOf<Customer?>(customers.firstOrNull()) }; var expanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("New order") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text("Order title") })
            TextButton(onClick = { expanded = true }) { Text(customer?.name ?: "Choose customer") }
            DropdownMenu(expanded, { expanded = false }) { customers.forEach { option ->
                DropdownMenuItem({ Text(option.name) }, { customer = option; expanded = false })
            } }
            OutlinedTextField(amount, { amount = it }, label = { Text("Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") })
        } },
        confirmButton = { Button(onClick = { onSave(title, customer, amount, notes) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable private fun StatCard(label: String, value: String, modifier: Modifier) { Card(modifier) { Column(Modifier.padding(18.dp)) {
    Text(label); Spacer(Modifier.height(8.dp)); Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
} } }

@Composable private fun EmptyMessage(title: String, subtitle: String) { Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
} }

private fun money(cents: Long) = NumberFormat.getCurrencyInstance().format(cents / 100.0)
private fun statusLabel(status: String) = when (status) { OrderStatus.InProgress.name -> "In progress"; OrderStatus.Completed.name -> "Completed"; else -> "Pending" }
