package com.angon.kakei

import android.os.Bundle
import android.app.DatePickerDialog
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val sage = Color(0xff246752)
private fun money(value: Long) = NumberFormat.getCurrencyInstance(Locale.JAPAN).format(value)
private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = sage, background = Color(0xfffaf9f4),
                surface = Color(0xfffaf9f4), primaryContainer = Color(0xffd7ecd8))) {
                val session: Session = viewModel()
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding()) {
                        key(session.account) {
                            if (session.account == null) Login(session) else Book(session)
                        }
                        if (session.message.isNotBlank()) AlertDialog(onDismissRequest = { session.message = "" },
                            text = { Text(session.message) }, confirmButton = { TextButton({ session.message = "" }) { Text("Close") } })
                    }
                }
            }
        }
    }
}
@Composable private fun Login(s: Session) {
    var email by rememberSaveable { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var create by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Kakei", style = MaterialTheme.typography.displayMedium, color = sage)
        Text("Your personal ledger", style = MaterialTheme.typography.titleLarge)
        if (s.configured) {
            OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            OutlinedTextField(pass, { pass = it }, label = { Text("Password") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            Button({ s.signIn(email, pass, create) }, enabled = !s.busy && email.isNotBlank() && pass.isNotEmpty()) {
                Text(if (s.busy) "Please wait…" else if (create) "Create account" else "Sign in") }
            TextButton({ create = !create }) { Text(if (create) "Use existing account" else "Create a new account") }
        } else Text("Your personal ledger is saved on this device. You can also explore a separate sample ledger.")
        Button(s::enterPersonal, enabled = !s.busy) { Text("Open my device ledger") }
        OutlinedButton(s::enterDemo, enabled = !s.busy) { Text("Open sample ledger") }
    }
}
@Composable private fun Book(s: Session) {
    var summary by rememberSaveable { mutableStateOf(true) }
    var period by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month = YearMonth.parse(period)
    var editing by rememberSaveable { mutableStateOf(false) }
    if (editing) { Editor({ editing = false }) { s.add(it); editing = false }; return }
    val totals = summarize(s.rows, month)
    val monthly = s.rows.filter { YearMonth.from(it.actual ?: it.scheduled) == month }.sortedByDescending { it.actual ?: it.scheduled }
    val open = s.rows.filter { it.actual == null }.sortedBy { it.scheduled }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Kakei", style = MaterialTheme.typography.headlineMedium, color = sage)
            TextButton(s::leave) { Text(when (s.account) { "demo" -> "Leave sample"; "local" -> "Close ledger"; else -> "Sign out" }) }
        }
        Text(s.label + " · " + s.sync, style = MaterialTheme.typography.bodySmall)
        TabRow(selectedTabIndex = if (summary) 0 else 1) {
            Tab(summary, { summary = true }, text = { Text("Summary") })
            Tab(!summary, { summary = false }, text = { Text("Entries") })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton({ period = month.minusMonths(1).toString() }) { Text("‹ Prev") }
            Text(month.format(monthFormat), fontWeight = FontWeight.Bold)
            TextButton({ period = month.plusMonths(1).toString() }) { Text("Next ›") }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            if (summary) {
                item { Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) { Text("Net cash flow"); Text(money(totals.net), style = MaterialTheme.typography.displaySmall)
                        Text("Projected   " + money(totals.projected)) }
                } }
                item { AmountRow("Money received", totals.received); AmountRow("Money paid out", totals.paid)
                    AmountRow("Expected income", totals.expected); AmountRow("Scheduled payments", totals.scheduled) }
                item { Heading("Spending by category"); AmountRow("Total spending", totals.categories.values.sum())
                    totals.categories.entries.sortedByDescending { it.value }.forEach { AmountRow(it.key, it.value) } }
                item { Heading("Upcoming and overdue"); Text("Open entries across all months", style = MaterialTheme.typography.bodySmall) }
                if (open.isEmpty()) item { Text("All caught up.") }
                items(open, key = { it.id }) { EntryRow(it, s) }
            } else {
                if (monthly.isEmpty()) item { Text("No entries for this month.", Modifier.padding(vertical = 24.dp)) }
                items(monthly, key = { it.id }) { EntryRow(it, s) }
            }
        }
        Button({ editing = true }, Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text("＋  Add entry") }
    }
}
@Composable private fun Heading(text: String) { Text(text, Modifier.padding(top = 14.dp, bottom = 4.dp), style = MaterialTheme.typography.titleMedium) }
@Composable private fun AmountRow(label: String, amount: Long) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f)); Text(money(amount), fontWeight = FontWeight.Medium)
    }
}
@Composable private fun EntryRow(e: Entry, s: Session) {
    var deleting by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val today = LocalDate.now()
    val status = when {
        e.actual == null && e.scheduled < today -> "Overdue"
        e.actual == null && e.scheduled == today -> "Due today"
        e.actual == null -> "Scheduled"
        e.kind == Kind.Income -> "Received"
        e.kind == Kind.Purchase -> "Purchased"
        else -> "Paid"
    }
    Card { Column(Modifier.fillMaxWidth().padding(14.dp)) {
        AmountRow(e.title, e.yen)
        Text(e.kind.label + " · " + e.category, style = MaterialTheme.typography.bodySmall)
        Text(status + " · " + (e.actual ?: e.scheduled))
        if (e.actual != null && e.actual != e.scheduled) Text("Originally scheduled " + e.scheduled)
        Row {
            if (e.actual == null) TextButton({ pickDay(context, today, true) { s.finish(e, it) } }) {
                Text(if (e.kind == Kind.Income) "Mark received" else "Mark paid") }
            TextButton({ deleting = true }) { Text("Delete") }
        }
    } }
    if (deleting) AlertDialog(onDismissRequest = { deleting = false }, title = { Text("Delete this entry?") },
        text = { Text(e.title + " · " + money(e.yen)) }, confirmButton = { TextButton({ deleting = false; s.remove(e) }) { Text("Delete") } },
        dismissButton = { TextButton({ deleting = false }) { Text("Cancel") } })
}
private fun pickDay(context: android.content.Context, date: LocalDate, pastOnly: Boolean, select: (LocalDate) -> Unit) {
    DatePickerDialog(context, { _, y, m, d -> select(LocalDate.of(y, m + 1, d)) }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
        if (pastOnly) datePicker.maxDate = System.currentTimeMillis()
    }.show()
}
@Composable private fun Editor(close: () -> Unit, save: (Entry) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var cat by rememberSaveable { mutableStateOf("") }
    var yen by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(Kind.Expense) }
    var open by rememberSaveable { mutableStateOf(false) }
    var include by rememberSaveable { mutableStateOf(false) }
    var day by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var menu by remember { mutableStateOf(false) }
    val scheduled = open && kind != Kind.Purchase
    val date = LocalDate.parse(day)
    val amount = yen.toLongOrNull()
    val context = LocalContext.current
    BackHandler(onBack = close)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(close) { Text("‹ Back") }; Heading("New entry")
        Box {
            OutlinedButton({ menu = true }) { Text(kind.label + "  ▾") }
            DropdownMenu(menu, { menu = false }) { Kind.entries.forEach { DropdownMenuItem(text = { Text(it.label) }, onClick = { kind = it; menu = false }) } }
        }
        OutlinedTextField(title, { title = it.take(100) }, label = { Text("Description") }, singleLine = true)
        OutlinedTextField(yen, { if (it.length <= 12 && it.all { c -> c in '0'..'9' }) yen = it }, label = { Text("Amount (JPY)") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        OutlinedTextField(cat, { cat = it.take(60) }, label = { Text("Category") }, singleLine = true)
        if (kind != Kind.Purchase) Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(open, { open = it }); Text(if (kind == Kind.Income) "  Expected income" else "  Scheduled payment") }
        OutlinedButton({ pickDay(context, if (!scheduled && date > LocalDate.now()) LocalDate.now() else date, !scheduled) { day = it.toString() } }) {
            Text((if (scheduled) "Scheduled date" else if (kind == Kind.Purchase) "Purchase date" else "Actual date") + " · " + day) }
        if (kind == Kind.Bill) {
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(include, { include = it }); Text("Include in spending") }
            Text("Use for a statement whose purchases you haven’t entered individually.", style = MaterialTheme.typography.bodySmall)
        }
        Button({ save(Entry(UUID.randomUUID().toString(), title.trim(), cat.trim(), amount!!, kind, date,
            if (scheduled) null else date, kind == Kind.Bill && include)) },
            enabled = title.isNotBlank() && cat.isNotBlank() && amount != null && amount > 0 && (scheduled || date <= LocalDate.now())) { Text("Save entry") }
    }
}

