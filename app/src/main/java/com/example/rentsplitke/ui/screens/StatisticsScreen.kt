package com.example.rentsplitke.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rentsplitke.ui.RentSplitViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(viewModel: RentSplitViewModel) {
    val expenses by viewModel.expenses.collectAsState()
    val members by viewModel.houseMembers.collectAsState()

    Scaffold(
        topBar = { 
            CenterAlignedTopAppBar(
                title = { Text("Analytics", fontWeight = FontWeight.Bold) }
            ) 
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("Spending by Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            val categoryTotals = expenses.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amount } }
            
            if (categoryTotals.isEmpty()) {
                item { Text("No data to display", color = Color.Gray) }
            } else {
                items(categoryTotals.toList().sortedByDescending { it.second }) { (category, total) ->
                    CategoryStatCard(category, total, categoryTotals.values.maxOrNull() ?: 1.0)
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text("Roommate Contributions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            val userTotals = expenses.groupBy { it.paidBy }.mapValues { entry -> entry.value.sumOf { it.amount } }
            
            items(userTotals.toList().sortedByDescending { it.second }) { (userId, total) ->
                val userName = members[userId]?.name ?: "Roommate"
                ContributionCard(userName, total)
            }
        }
    }
}

@Composable
fun CategoryStatCard(category: String, amount: Double, maxAmount: Double) {
    val progress = (amount / maxAmount).toFloat()
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(category, fontWeight = FontWeight.Medium)
                Text("KES ${String.format("%.0f", amount)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
fun ContributionCard(name: String, amount: Double) {
    ListItem(
        headlineContent = { Text(name, fontWeight = FontWeight.Bold) },
        trailingContent = { Text("KES ${String.format("%.0f", amount)}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary) },
        supportingContent = { Text("Total Contributions") },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        modifier = Modifier.padding(vertical = 4.dp).background(Color.Transparent, RoundedCornerShape(12.dp))
    )
}
