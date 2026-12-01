package com.angon.kakei

import java.time.LocalDate
import java.time.YearMonth

fun main() {
    val dec = YearMonth.of(2026, 12)
    val jan = dec.plusMonths(1)
    val bill = Entry("bill", "Statement", "Card", 10000, Kind.Bill, dec.atDay(20), null)
    val open = summarize(listOf(bill), dec)
    check(open.scheduled == 10000L && open.paid == 0L && open.projected == -10000L)
    val paid = bill.complete(jan.atDay(3))
    check(paid.scheduled == dec.atDay(20) && paid.actual == jan.atDay(3))
    check(summarize(listOf(paid), dec).scheduled == 0L)
    check(summarize(listOf(paid), jan).paid == 10000L)
    println("PASS: scheduled bill, actual payment month and retained due date")
    val purchase = Entry("p", "Shop", "Food", 10000, Kind.Purchase, dec.atDay(5), dec.atDay(5))
    check(summarize(listOf(purchase, paid), dec).let { it.categories["Food"] == 10000L && it.paid == 0L })
    check(summarize(listOf(purchase, paid), jan).categories.isEmpty())
    check(summarize(listOf(paid.copy(include = true)), jan).categories["Card"] == 10000L)
    println("PASS: card purchase date, bill cash flow and statement inclusion")
    val expected = bill.copy(kind = Kind.Income, yen = 15000)
    check(summarize(listOf(expected, bill), dec).let { it.expected == 15000L && it.projected == 5000L })
    val received = expected.complete(jan.atDay(2))
    check(summarize(listOf(received, paid), jan).let { it.received == 15000L && it.net == 5000L && it.expected == 0L })
    println("PASS: expected income, actual income and net cash flow")
}
