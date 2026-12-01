package com.angon.kakei

import java.time.LocalDate
import java.time.YearMonth

enum class Kind(val label: String) { Expense("Expense"), Income("Income"), Purchase("Card purchase"), Bill("Card bill") }
data class Entry(val id: String, val title: String, val category: String, val yen: Long, val kind: Kind,
    val scheduled: LocalDate, val actual: LocalDate?, val include: Boolean = false) {
    fun complete(day: LocalDate): Entry {
        require(actual == null && kind != Kind.Purchase)
        return copy(actual = day)
    }
}
data class Totals(val received: Long, val paid: Long, val expected: Long, val scheduled: Long,
    val categories: Map<String, Long>) {
    val net get() = received - paid
    val projected get() = net + expected - scheduled
}
fun summarize(entries: List<Entry>, month: YearMonth): Totals {
    val done = entries.filter { it.actual?.let(YearMonth::from) == month }
    val open = entries.filter { it.actual == null && YearMonth.from(it.scheduled) == month }
    val spending = done.filter { it.kind == Kind.Expense || it.kind == Kind.Purchase || (it.kind == Kind.Bill && it.include) }
    return Totals(done.filter { it.kind == Kind.Income }.sumOf { it.yen },
        done.filter { it.kind == Kind.Bill || it.kind == Kind.Expense }.sumOf { it.yen },
        open.filter { it.kind == Kind.Income }.sumOf { it.yen }, open.filter { it.kind != Kind.Income }.sumOf { it.yen },
        spending.groupBy { it.category }.mapValues { (_, rows) -> rows.sumOf { it.yen } })
}
fun samples(today: LocalDate): List<Entry> {
    val first = today.withDayOfMonth(1)
    return listOf(Entry("sample1","Part-time pay","Salary",85000,Kind.Income,first,first),
        Entry("sample2","Groceries","Food",2840,Kind.Purchase,today,today),
        Entry("sample3","Train fare","Transport",620,Kind.Expense,today,today),
        Entry("sample4","Monthly card bill","Card",10000,Kind.Bill,today.plusDays(4),null))
}
