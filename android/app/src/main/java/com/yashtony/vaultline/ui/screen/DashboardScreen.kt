package com.yashtony.vaultline.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.yashtony.vaultline.domain.model.Account
import com.yashtony.vaultline.domain.model.Transaction
import com.yashtony.vaultline.ui.viewmodel.AuthViewModel
import com.yashtony.vaultline.ui.viewmodel.DashboardViewModel
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onTransfer: () -> Unit,
    onSignedOut: () -> Unit,
    dashboardVm: DashboardViewModel = hiltViewModel(),
    authVm: AuthViewModel = hiltViewModel()
) {
    val s by dashboardVm.state.collectAsState()
    val primary = s.accounts.firstOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Vaultline") },
                actions = {
                    IconButton(onClick = { authVm.logout(); onSignedOut() }) {
                        Icon(Icons.Default.Logout, contentDescription = "Sign out")
                    }
                }
            )
        },
        floatingActionButton = {
            if (primary != null) {
                ExtendedFloatingActionButton(onClick = onTransfer) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Transfer")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            if (s.isLoading && primary == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                return@Scaffold
            }

            s.error?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) { Text(err, modifier = Modifier.padding(12.dp)) }
            }

            primary?.let { acct ->
                AccountCard(acct)
                Spacer(Modifier.height(16.dp))
                Text(
                    "Recent activity",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                if (s.transactions.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No transactions yet", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(s.transactions) { tx -> TransactionRow(tx) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountCard(a: Account) {
    val fmt = remember(a.currency) {
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            currency = runCatching { Currency.getInstance(a.currency) }.getOrNull() ?: this.currency
        }
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor   = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(a.type, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            Text(fmt.format(a.balance), style = MaterialTheme.typography.headlineLarge,
                 fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(a.accountNumber, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun TransactionRow(t: Transaction) {
    val isDebit = t.type == "DEBIT"
    val sign    = if (isDebit) "-" else "+"
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t.description ?: t.category ?: "Transaction",
                     style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(t.createdAt.take(10),
                     style = MaterialTheme.typography.bodyMedium,
                     color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            Text(
                "$sign${t.currency} ${t.amount}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isDebit) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
            )
        }
    }
}
