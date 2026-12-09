package com.tkb.timetable

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class Subject(
    val code: String,
    val name: String,
    val credits: String,
    val colorLight: Int,
    val colorDark: Int,
)

/** dayOfWeek: 1 = Thứ 2 ... 6 = Thứ 7, 7 = Chủ nhật */
data class Session(
    val subject: Subject,
    val dayOfWeek: Int,
    val startPeriod: Int,
    val endPeriod: Int,
    val room: String,
    val group: String,
    val isExercise: Boolean,
    val weeks: Set<Int>,
)

data class Occurrence(
    val session: Session,
    val date: LocalDate,
    val start: LocalDateTime,
    val end: LocalDateTime,
) {
    fun timeRange(): String = "%02d:%02d – %02d:%02d".format(start.hour, start.minute, end.hour, end.minute)
}

object Schedule {
    /** Ngày bắt đầu tuần học 1. Đổi ở đây nếu lịch thực tế khác. */
    val FIRST_DAY: LocalDate = LocalDate.of(2027, 2, 11)

    /** Thứ 2 của tuần chứa FIRST_DAY (các ngày trước FIRST_DAY sẽ không có lịch). */
    val WEEK1_MONDAY: LocalDate = FIRST_DAY.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private const val STD = "123-----9012-45678901---------"
    private const val ME_BT = "--3-----9-1---5-7-9-1---------"
    private const val AS_BT = "-23-----9012-456789-----------"
    private const val GDQP_W = "-----678----------------------"

    private fun weeks(p: String): Set<Int> {
        val s = HashSet<Int>()
        for (i in p.indices) if (p[i] != '-') s.add(i + 1)
        return s
    }

    private fun c(v: Long): Int = v.toInt()

    val giaiTich = Subject("MT1005", "Giải tích 2", "4", c(0xFF1E88E5), c(0xFF64B5F6))
    val vatLyDienTu = Subject("ME1021", "Vật lý điện từ", "4", c(0xFFE53935), c(0xFFFF8A80))
    val thiNghiemVL = Subject("PH1007", "Thí nghiệm vật lý", "1", c(0xFF8E24AA), c(0xFFCE93D8))
    val boi = Subject("PE1043", "Bơi (học phần 2)", "0", c(0xFF6D4C41), c(0xFFBCAAA4))
    val gdqp = Subject("MI1003", "Giáo dục quốc phòng", "0", c(0xFF558B2F), c(0xFFAED581))
    val coHoc = Subject("AS1021", "Cơ học kỹ thuật", "3", c(0xFFF4511E), c(0xFFFFAB91))
    val phapLuat = Subject("SP1073", "Pháp luật đại cương", "3", c(0xFFF9A825), c(0xFFFFD54F))
    val daiSo = Subject("MT1007", "Đại số tuyến tính", "3", c(0xFF00897B), c(0xFF4DB6AC))

    val subjects = listOf(giaiTich, vatLyDienTu, thiNghiemVL, boi, gdqp, coHoc, phapLuat, daiSo)

    val sessions: List<Session> = buildList {
        add(Session(giaiTich, 3, 7, 9, "BK.B1-GDBK.B1", "L10", false, weeks(STD)))
        add(Session(vatLyDienTu, 2, 8, 9, "BK.B3-206", "L02", true, weeks(ME_BT)))
        add(Session(vatLyDienTu, 4, 10, 12, "BK.B6-208", "L01", false, weeks(STD)))
        add(Session(thiNghiemVL, 3, 2, 3, "BK.B1-602", "L10", false, weeks(STD)))
        add(Session(boi, 2, 2, 4, "HOBOI KV THU DUC", "L01", false, weeks(STD)))
        for (d in 1..7) {
            for ((a, b) in listOf(1 to 5, 7 to 12, 13 to 15)) {
                add(Session(gdqp, d, a, b, "TTGDQP", "A01", false, weeks(GDQP_W)))
            }
        }
        add(Session(coHoc, 3, 10, 11, "BK.B6-506", "L04", false, weeks(STD)))
        add(Session(coHoc, 4, 8, 9, "BK.B3-206", "L07", true, weeks(AS_BT)))
        add(Session(phapLuat, 3, 4, 5, "BK.B1-GDBK.B1", "L03", false, weeks(STD)))
        add(Session(daiSo, 4, 2, 3, "BK.B6-GDBK.B6", "L03", false, weeks(STD)))
    }

    val maxWeek: Int = sessions.maxOf { s -> s.weeks.max() }

    fun weekMonday(week: Int): LocalDate = WEEK1_MONDAY.plusWeeks((week - 1).toLong())

    fun weekOf(date: LocalDate): Int {
        val days = ChronoUnit.DAYS.between(WEEK1_MONDAY, date)
        return Math.floorDiv(days, 7L).toInt() + 1
    }

    /** Tiết t bắt đầu lúc (t + 5) giờ; mỗi tiết 1 giờ, buổi học kết thúc sớm 10 phút. */
    private fun occurrence(s: Session, week: Int): Occurrence? {
        val date = weekMonday(week).plusDays((s.dayOfWeek - 1).toLong())
        if (date.isBefore(FIRST_DAY)) return null
        val start = LocalDateTime.of(date, LocalTime.of(s.startPeriod + 5, 0))
        val end = LocalDateTime.of(date, LocalTime.of(s.endPeriod + 5, 50))
        return Occurrence(s, date, start, end)
    }

    fun occurrencesInWeek(week: Int): List<Occurrence> =
        sessions.filter { week in it.weeks }
            .mapNotNull { occurrence(it, week) }
            .sortedBy { it.start }

    fun allOccurrences(): List<Occurrence> =
        (1..maxWeek).flatMap { occurrencesInWeek(it) }.sortedBy { it.start }
}
