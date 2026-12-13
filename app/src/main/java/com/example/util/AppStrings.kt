package com.example.util

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
data class NanaStrings(
    val isIndonesian: Boolean = true
) {
    fun t(en: String, id: String): String = if (isIndonesian) id else en

    val subtitle = "Perencana Harian & Daftar Tugas"
    val tagline = "Rencanakan Harimu, Rangkai Ceritamu."

    fun greetingForHour(hour: Int): String = when (hour) {
        in 5..10 -> t("Good morning", "Selamat pagi")
        in 11..14 -> t("Happy midday", "Selamat siang")
        in 15..18 -> t("Good afternoon", "Selamat sore")
        else -> t("Cozy night", "Selamat malam")
    }

    fun quoteForDay(epochDay: Long): String {
        val quotesEn = listOf(
            "Small gentle steps today build a story you'll love.",
            "Breathe, prioritize what matters, and bloom at your pace.",
            "Your calm routine is your quiet superpower.",
            "Celebrate tiny wins—every checked box counts!",
            "Make room for joy alongside your goals today."
        )
        val quotesId = listOf(
            "Nggak perlu buru-buru—langkah kecil hari ini tetap bikin ceritamu indah ✨",
            "Tarik napas dulu yuk, pilih yang paling penting, lalu kerjakan pelan-pelan 🌸",
            "Rutinitas yang tenang itu kekuatan rahasiamu tiap hari 💫",
            "Jangan lupa rayakan progres kecil—satu centang hari ini sudah keren banget!",
            "Sisihkan waktu buat diri sendiri di sela-sela targetmu hari ini ya ☁️"
        )
        val idx = ((epochDay % quotesId.size) + quotesId.size).toInt() % quotesId.size
        return if (isIndonesian) quotesId[idx] else quotesEn[idx]
    }

    fun priorityLabel(priority: String): String = when (priority.uppercase()) {
        "URGENT" -> t("Urgent", "Mendesak")
        "HIGH", "IMPORTANT" -> t("High", "Tinggi")
        "MEDIUM", "NORMAL" -> t("Medium", "Sedang")
        "LOW" -> t("Low", "Rendah")
        else -> priority
    }

    fun recurrenceLabel(rec: String): String = when (rec.uppercase()) {
        "DAILY" -> t("Daily", "Setiap Hari")
        "WEEKDAYS" -> t("Weekdays", "Hari Kerja")
        "WEEKLY" -> t("Weekly", "Mingguan")
        "MONTHLY" -> t("Monthly", "Bulanan")
        else -> t("Once", "Sekali Saja")
    }

    fun categoryLabel(cat: String): String = if (!isIndonesian) cat else when (cat) {
        "Routine" -> "Rutinitas"
        "Personal" -> "Pribadi"
        "Work" -> "Kerja"
        "Study" -> "Belajar"
        "Health" -> "Kesehatan"
        "Wellness" -> "Kebugaran"
        "Home" -> "Rumah"
        "Creative" -> "Kreatif"
        "Errands" -> "Belanja & Urusan"
        "Focus" -> "Fokus"
        "Meeting" -> "Rapat"
        "Social" -> "Sosial"
        "Travel" -> "Perjalanan"
        "Ideas" -> "Ide"
        "Wishlist" -> "Wishlist"
        "Reference" -> "Referensi"
        "General" -> "Umum"
        else -> cat
    }

    fun moodLabel(raw: String): String = if (!isIndonesian) raw else when (raw) {
        "Happy" -> "Senang"
        "Grateful" -> "Bersyukur"
        "Calm" -> "Tenang"
        "Inspired" -> "Terinspirasi"
        "Motivated" -> "Semangat"
        "Tired" -> "Lelah"
        "Reflective" -> "Melankolis"
        "Blue" -> "Sedih"
        else -> raw
    }
}

val LocalNanaStrings = staticCompositionLocalOf { NanaStrings(true) }
