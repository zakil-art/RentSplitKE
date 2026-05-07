package com.example.rentsplitke.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rentsplitke.model.Expense
import com.example.rentsplitke.ui.RentSplitViewModel
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: RentSplitViewModel, onAddExpenseClick: () -> Unit) {
    val house by viewModel.house.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val debts by viewModel.debts.collectAsState()
    val user by viewModel.user.collectAsState()
    val payments by viewModel.payments.collectAsState()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RentSplit KE", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (house != null) {
                            Text(house?.name ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddExpenseClick,
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Add Bill") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            if (house == null) {
                NoHouseView(viewModel)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    item {
                        RentReminderCard()
                    }
                    
                    item {
                        SummaryCard(debts, user?.uid ?: "")
                    }
                    
                    item {
                        InviteCard(house?.inviteCode ?: "")
                    }
                    
                    item {
                        Text("Active Settlements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    if (debts.isEmpty()) {
                        item {
                            EmptyStateCard("All settled up! 🤝")
                        }
                    } else {
                        items(debts) { debt ->
                            DebtItem(debt, user?.uid ?: "", viewModel)
                        }
                    }

                    item {
                        Text("House Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    val combinedFeed = (expenses.map { it to "expense" } + payments.map { it to "payment" })
                        .sortedByDescending { 
                            if (it.first is Expense) (it.first as Expense).timestamp 
                            else (it.first as com.example.rentsplitke.model.Payment).timestamp 
                        }

                    if (combinedFeed.isEmpty()) {
                        item { EmptyStateCard("No activity yet. Start by adding a bill!") }
                    } else {
                        items(combinedFeed.take(15)) { (item, type) ->
                            val membersMap by viewModel.houseMembers.collectAsState()
                            if (type == "expense") {
                                ActivityExpenseItem(item as Expense, membersMap)
                            } else {
                                ActivityPaymentItem(item as com.example.rentsplitke.model.Payment, membersMap)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityExpenseItem(expense: Expense, members: Map<String, com.example.rentsplitke.model.User>) {
    val payerName = members[expense.paidBy]?.name ?: "Roommate"
    var showBillDetails by remember { mutableStateOf(false) }

    Column {
        ListItem(
            headlineContent = { Text("$payerName added ${expense.title}") },
            supportingContent = { 
                Column {
                    Text("Total: KES ${String.format("%.0f", expense.amount)}")
                    if (expense.billNumber != null || expense.tillNumber != null) {
                        Text("Tap to view payment details", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            leadingContent = {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.ReceiptLong, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            trailingContent = { Text(expense.category, style = MaterialTheme.typography.bodySmall) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.clickable(enabled = expense.billNumber != null || expense.tillNumber != null) {
                showBillDetails = true
            }
        )
        
        if (showBillDetails) {
            BillDetailsDialog(expense, onDismiss = { showBillDetails = false })
        }
    }
}

@Composable
fun BillDetailsDialog(expense: Expense, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(expense.title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (expense.billNumber != null) {
                    DetailRow("Paybill / Account", expense.billNumber)
                }
                if (expense.tillNumber != null) {
                    DetailRow("Till Number", expense.tillNumber)
                }
                Spacer(Modifier.height(8.dp))
                Text("Use these details to settle the bill directly.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Got it") }
        }
    )
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun ActivityPaymentItem(payment: com.example.rentsplitke.model.Payment, members: Map<String, com.example.rentsplitke.model.User>) {
    val fromName = members[payment.from]?.name ?: "Roommate"
    val toName = members[payment.to]?.name ?: "Roommate"
    ListItem(
        headlineContent = { Text("$fromName paid $toName") },
        supportingContent = { Text("Settlement: KES ${String.format("%.0f", payment.amount)}") },
        leadingContent = {
            Surface(shape = CircleShape, color = Color(0xFFE8F5E9), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(20.dp), tint = Color(0xFF2E7D32))
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
fun SummaryCard(debts: List<com.example.rentsplitke.logic.Debt>, currentUserId: String) {
    val totalOwedToMe = debts.filter { it.to == currentUserId }.sumOf { it.amount }
    val totalIOwe = debts.filter { it.from == currentUserId }.sumOf { it.amount }
    val netBalance = totalOwedToMe - totalIOwe

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (netBalance >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Your Balance", color = Color.White.copy(alpha = 0.8f))
            Text(
                "KES ${String.format("%.2f", netBalance)}",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                BalanceInfoItem("Owed", totalOwedToMe, Modifier.weight(1f))
                VerticalDivider(Modifier.height(40.dp).padding(horizontal = 16.dp), color = Color.White.copy(alpha = 0.3f))
                BalanceInfoItem("You Owe", totalIOwe, Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun BalanceInfoItem(label: String, amount: Double, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
        Text("KES ${String.format("%.0f", amount)}", fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun InviteCard(code: String) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Invite Roommates", style = MaterialTheme.typography.bodySmall)
                Text(code, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { /* Copy */ }) {
                Icon(Icons.Default.ContentCopy, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun EmptyStateCard(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
    }
}

@Composable
fun ExpenseItem(expense: Expense) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
    ) {
        ListItem(
            headlineContent = { Text(expense.title, fontWeight = FontWeight.Bold) },
            supportingContent = { Text(expense.category, style = MaterialTheme.typography.bodySmall) },
            trailingContent = {
                Text(
                    "KES ${String.format("%.0f", expense.amount)}",
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            leadingContent = {
                val icon = when {
                    expense.category.contains("Rent") -> Icons.Default.Home
                    expense.category.contains("WiFi") -> Icons.Default.Wifi
                    expense.category.contains("Tokens") -> Icons.Default.Bolt
                    expense.category.contains("Shopping") -> Icons.Default.ShoppingCart
                    else -> Icons.Default.Category
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
fun RentReminderCard() {
    val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    if (day >= 25 || day <= 5) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.NotificationsActive, null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Rent Period", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                    Text("Time to settle the monthly dues!", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun DebtItem(debt: com.example.rentsplitke.logic.Debt, currentUserId: String, viewModel: RentSplitViewModel) {
    val members by viewModel.houseMembers.collectAsState()
    val isIowe = debt.from == currentUserId
    val otherUserId = if (isIowe) debt.to else debt.from
    val otherName = members[otherUserId]?.name ?: "Roommate"
    var showMpesa by remember { mutableStateOf(false) }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isIowe) MaterialTheme.colorScheme.error.copy(0.2f) else MaterialTheme.colorScheme.primary.copy(0.2f))
    ) {
        ListItem(
            headlineContent = { Text(if (isIowe) "You owe $otherName" else "$otherName owes you") },
            trailingContent = {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "KES ${String.format("%.0f", debt.amount)}",
                        fontWeight = FontWeight.Bold,
                        color = if (isIowe) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    if (isIowe) {
                        TextButton(onClick = { showMpesa = true }) {
                            Text("Pay via M-Pesa", fontSize = 12.sp)
                        }
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }

    if (showMpesa) {
        MpesaSimulationDialog(onDismiss = { showMpesa = false }) {
            viewModel.settleDebt(debt.to, debt.amount)
            showMpesa = false
        }
    }
}

@Composable
fun MpesaSimulationDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    var loading by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("M-PESA Checkout") },
        text = {
            Column {
                Text("Confirm payment of shared expense?")
                if (loading) {
                    Spacer(Modifier.height(16.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                loading = true
                onConfirm()
            }) { Text("Confirm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun NoHouseView(viewModel: RentSplitViewModel) {
    var houseName by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(100.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.HomeWork, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        
        Spacer(Modifier.height(24.dp))
        Text("Welcome Home!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Join or create a house to start splitting.", color = Color.Gray)
        
        Spacer(Modifier.height(32.dp))
        
        if (loading) {
            CircularProgressIndicator()
        } else {
            ElevatedCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(24.dp)) {
                    OutlinedTextField(
                        value = houseName,
                        onValueChange = { houseName = it },
                        label = { Text("House Name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = { loading = true; viewModel.createHouse(houseName) },
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        enabled = houseName.isNotBlank()
                    ) { Text("Create House") }
                    
                    Divider(Modifier.padding(vertical = 16.dp))
                    
                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = { inviteCode = it },
                        label = { Text("Invite Code") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedButton(
                        onClick = { loading = true; viewModel.joinHouse(inviteCode) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        enabled = inviteCode.length == 6
                    ) { Text("Join House") }
                }
            }
        }
    }
}
