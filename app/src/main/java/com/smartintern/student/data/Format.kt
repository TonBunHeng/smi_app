package com.smartintern.student.data

import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Dates as the institution shows them: Cambodia time, Khmer month names. */
object Fmt {
    val zone: ZoneId = ZoneId.of("Asia/Phnom_Penh")
    private val months = listOf("មករា", "កុម្ភៈ", "មីនា", "មេសា", "ឧសភា", "មិថុនា", "កក្កដា", "សីហា", "កញ្ញា", "តុលា", "វិច្ឆិកា", "ធ្នូ")
    private val hm = DateTimeFormatter.ofPattern("HH:mm")

    fun instant(iso: String?): OffsetDateTime? = iso?.let { runCatching { OffsetDateTime.parse(it).atZoneSameInstant(zone).toOffsetDateTime() }.getOrNull() }
    fun day(ymd: String?): LocalDate? = ymd?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }

    fun date(d: LocalDate?): String = d?.let { "${it.dayOfMonth} ${months[it.monthValue - 1]} ${it.year}" } ?: "—"
    fun date(ymd: String?): String = date(day(ymd))
    fun time(iso: String?): String = instant(iso)?.format(hm) ?: "—"
    fun dateTime(iso: String?): String = instant(iso)?.let { "${date(it.toLocalDate())}, ${it.format(hm)}" } ?: "—"
    fun month(m: Int): String = months[m - 1]

    /** "YYYY-MM-DDTHH:MM", the form the schedule endpoint expects. */
    fun localStamp(d: LocalDate, hour: Int, minute: Int): String = "%sT%02d:%02d".format(d, hour, minute)
    fun today(): LocalDate = LocalDate.now(zone)
}
