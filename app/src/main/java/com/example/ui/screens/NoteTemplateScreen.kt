package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SubtaskItem
import com.example.ui.components.colorForTagKey
import com.example.ui.theme.LocalNanaPalette
import com.example.util.LocalNanaStrings
import java.util.UUID

/**
 * Template catatan siap pakai. Isi (content) memakai sintaks editor NanaDay:
 * "# " judul, "## " subjudul, "> " kutipan, "- " poin, **tebal**, ==sorot==.
 */
data class NoteTemplate(
    val id: String,
    val emoji: String,
    val nameEn: String,
    val nameId: String,
    val descEn: String,
    val descId: String,
    val colorKey: String,
    val coverStyle: String,
    val layoutMode: String,
    val category: String,
    val folder: String,
    val paper: String, // LINES, DOTS, GRID, PLAIN (hanya untuk pratinjau kartu)
    val titleEn: String,
    val titleId: String,
    val contentEn: String,
    val contentId: String,
    val checklistEn: List<String> = emptyList(),
    val checklistId: List<String> = emptyList(),
    val tags: List<String> = emptyList()
) {
    fun name(isId: Boolean): String = if (isId) nameId else nameEn
    fun description(isId: Boolean): String = if (isId) descId else descEn
    fun title(isId: Boolean): String = if (isId) titleId else titleEn
    fun content(isId: Boolean): String = if (isId) contentId else contentEn

    fun buildChecklist(isId: Boolean): List<SubtaskItem> =
        (if (isId) checklistId else checklistEn).map {
            SubtaskItem(UUID.randomUUID().toString(), it, false)
        }
}

object NoteTemplates {
    fun find(id: String): NoteTemplate? = all.firstOrNull { it.id == id }

    val all: List<NoteTemplate> = listOf(
        NoteTemplate(
            id = "daily_planner",
            emoji = "🌸",
            nameEn = "Daily Planner",
            nameId = "Planner Harian",
            descEn = "Focus, time blocks, self-care and a quick reflection.",
            descId = "Fokus, jadwal per jam, self-care, dan refleksi singkat.",
            colorKey = "pink",
            coverStyle = "PASTEL_BAND",
            layoutMode = "STANDARD",
            category = "Personal",
            folder = "Personal",
            paper = "LINES",
            titleEn = "My Day",
            titleId = "Hariku",
            contentEn = """
# 🌸 Today's Plan

> One small step today still counts ✨

## 🎯 Main Focus
- 

## ⏰ Schedule
- 06:00 – 
- 09:00 – 
- 13:00 – 
- 19:00 – 

## 💧 Self-care
- Drink 8 glasses of water
- Move a little / take a walk
- Sleep before 10 PM

## 🌙 Reflection
Good thing today: 
""".trimIndent(),
            contentId = """
# 🌸 Rencana Hari Ini

> Satu langkah kecil hari ini tetap berarti ✨

## 🎯 Fokus Utama
- 

## ⏰ Jadwal
- 06.00 – 
- 09.00 – 
- 13.00 – 
- 19.00 – 

## 💧 Self-care
- Minum air 8 gelas
- Gerak sedikit / jalan santai
- Tidur sebelum jam 10

## 🌙 Refleksi
Hal baik hari ini: 
""".trimIndent(),
            checklistEn = listOf("Top priority task", "Second task", "Third task"),
            checklistId = listOf("Tugas paling penting", "Tugas kedua", "Tugas ketiga"),
            tags = listOf("planner", "harian")
        ),
        NoteTemplate(
            id = "bullet_journal",
            emoji = "📓",
            nameEn = "Bullet Journal",
            nameId = "Bullet Journal",
            descEn = "Key legend, daily log and collections on a dotted page.",
            descId = "Legenda simbol, log harian, dan koleksi di halaman bertitik.",
            colorKey = "lavender",
            coverStyle = "DOT_GRID",
            layoutMode = "STANDARD",
            category = "Personal",
            folder = "Creative",
            paper = "DOTS",
            titleEn = "Bullet Journal",
            titleId = "Bullet Journal",
            contentEn = """
# 📓 Bullet Journal

## 🔑 Key
- Task = a dot
- Event = a circle
- Note = a dash
- ==Important== = highlight it

## 🗓 Daily Log
- Task: 
- Event: 
- Note: 

## 📚 Collections
- Books to read
- Project ideas
- Places to visit

## 🔁 Migration
> Move unfinished tasks to tomorrow, or let them go 🌿
""".trimIndent(),
            contentId = """
# 📓 Bullet Journal

## 🔑 Legenda
- Tugas = titik
- Acara = lingkaran
- Catatan = garis
- ==Penting== = beri sorotan

## 🗓 Log Harian
- Tugas: 
- Acara: 
- Catatan: 

## 📚 Koleksi
- Buku yang ingin dibaca
- Ide proyek
- Tempat yang ingin dikunjungi

## 🔁 Pindahan
> Pindahkan tugas yang belum selesai ke besok, atau lepaskan saja 🌿
""".trimIndent(),
            tags = listOf("bujo")
        ),
        NoteTemplate(
            id = "weekly_schedule",
            emoji = "📅",
            nameEn = "Weekly Schedule",
            nameId = "Jadwal Mingguan",
            descEn = "Plan the whole week, day by day.",
            descId = "Rencanakan satu minggu penuh, hari demi hari.",
            colorKey = "blue",
            coverStyle = "PASTEL_BAND",
            layoutMode = "STANDARD",
            category = "Work",
            folder = "Work",
            paper = "GRID",
            titleEn = "This Week",
            titleId = "Minggu Ini",
            contentEn = """
# 📅 Weekly Schedule

> Top goal this week: 

## Monday
- 
## Tuesday
- 
## Wednesday
- 
## Thursday
- 
## Friday
- 
## Weekend 🌿
- 
""".trimIndent(),
            contentId = """
# 📅 Jadwal Mingguan

> Target utama minggu ini: 

## Senin
- 
## Selasa
- 
## Rabu
- 
## Kamis
- 
## Jumat
- 
## Akhir Pekan 🌿
- 
""".trimIndent(),
            tags = listOf("mingguan")
        ),
        NoteTemplate(
            id = "habit_tracker",
            emoji = "🌱",
            nameEn = "Habit Tracker",
            nameId = "Pelacak Kebiasaan",
            descEn = "Seven boxes per habit. Swap ⬜ for ✅ as you go.",
            descId = "Tujuh kotak per kebiasaan. Ganti ⬜ jadi ✅ setiap hari.",
            colorKey = "sage",
            coverStyle = "KAWAII_HEADER",
            layoutMode = "STANDARD",
            category = "Personal",
            folder = "Personal",
            paper = "GRID",
            titleEn = "Habit Tracker",
            titleId = "Pelacak Kebiasaan",
            contentEn = """
# 🌱 Habit Tracker

> Mon to Sun, one box per day. Swap ⬜ for ✅

## This Week
- 💧 Drink water: ⬜⬜⬜⬜⬜⬜⬜
- 🏃 Move your body: ⬜⬜⬜⬜⬜⬜⬜
- 📖 Read 10 pages: ⬜⬜⬜⬜⬜⬜⬜
- 😴 Sleep on time: ⬜⬜⬜⬜⬜⬜⬜

## 🌟 Wins
- 
""".trimIndent(),
            contentId = """
# 🌱 Pelacak Kebiasaan

> Senin sampai Minggu, satu kotak per hari. Ganti ⬜ jadi ✅

## Minggu Ini
- 💧 Minum air: ⬜⬜⬜⬜⬜⬜⬜
- 🏃 Gerak badan: ⬜⬜⬜⬜⬜⬜⬜
- 📖 Baca 10 halaman: ⬜⬜⬜⬜⬜⬜⬜
- 😴 Tidur tepat waktu: ⬜⬜⬜⬜⬜⬜⬜

## 🌟 Pencapaian
- 
""".trimIndent(),
            tags = listOf("habit")
        ),
        NoteTemplate(
            id = "night_reflection",
            emoji = "🌙",
            nameEn = "Night Reflection",
            nameId = "Refleksi Malam",
            descEn = "Wind down: wins, lessons and tomorrow's intention.",
            descId = "Tutup hari dengan tenang: pencapaian, pelajaran, dan niat besok.",
            colorKey = "lavender",
            coverStyle = "KAWAII_HEADER",
            layoutMode = "STANDARD",
            category = "Personal",
            folder = "Personal",
            paper = "LINES",
            titleEn = "Night Reflection",
            titleId = "Refleksi Malam",
            contentEn = """
# 🌙 Night Reflection

## 😊 How I feel
- 

## 🏆 Today's wins
- 

## 📖 What I learned
- 

## 🌧 What was hard
- 

## ☀️ Tomorrow I will
- 
""".trimIndent(),
            contentId = """
# 🌙 Refleksi Malam

## 😊 Perasaanku
- 

## 🏆 Pencapaian hari ini
- 

## 📖 Yang kupelajari
- 

## 🌧 Yang terasa berat
- 

## ☀️ Besok aku akan
- 
""".trimIndent(),
            tags = listOf("refleksi")
        ),
        NoteTemplate(
            id = "gratitude",
            emoji = "💛",
            nameEn = "Gratitude Journal",
            nameId = "Jurnal Syukur",
            descEn = "Three good things, one kind thought.",
            descId = "Tiga hal baik, satu pikiran hangat.",
            colorKey = "cream",
            coverStyle = "KAWAII_HEADER",
            layoutMode = "STANDARD",
            category = "Personal",
            folder = "Personal",
            paper = "PLAIN",
            titleEn = "Gratitude",
            titleId = "Syukur Hari Ini",
            contentEn = """
# 💛 Gratitude

> Noticing the good makes more room for it ✨

## Three good things
- 1. 
- 2. 
- 3. 

## Someone I'm thankful for
- 

## A kind note to myself
- 
""".trimIndent(),
            contentId = """
# 💛 Syukur Hari Ini

> Menyadari hal baik membuatnya makin terasa ✨

## Tiga hal baik
- 1. 
- 2. 
- 3. 

## Orang yang kusyukuri
- 

## Pesan hangat untuk diriku
- 
""".trimIndent(),
            tags = listOf("syukur")
        ),
        NoteTemplate(
            id = "study_cornell",
            emoji = "📚",
            nameEn = "Study Notes (Cornell)",
            nameId = "Catatan Belajar (Cornell)",
            descEn = "Key questions, notes and a summary at the bottom.",
            descId = "Pertanyaan kunci, catatan, dan rangkuman di bagian bawah.",
            colorKey = "blue",
            coverStyle = "DOT_GRID",
            layoutMode = "CORNELL",
            category = "Study",
            folder = "Study",
            paper = "LINES",
            titleEn = "Study Notes",
            titleId = "Catatan Belajar",
            contentEn = """
# 📚 Topic

## ❓ Key questions
- 

## 📝 Notes
- 

## 🧠 Summary
> Explain it in two sentences: 

## 🔁 Review on
- Tomorrow
- In 3 days
- In 1 week
""".trimIndent(),
            contentId = """
# 📚 Topik

## ❓ Pertanyaan kunci
- 

## 📝 Catatan
- 

## 🧠 Rangkuman
> Jelaskan dalam dua kalimat: 

## 🔁 Ulangi pada
- Besok
- 3 hari lagi
- 1 minggu lagi
""".trimIndent(),
            tags = listOf("belajar")
        ),
        NoteTemplate(
            id = "shopping_list",
            emoji = "🛒",
            nameEn = "Shopping List",
            nameId = "Daftar Belanja",
            descEn = "A tick-off list you can add to as you go.",
            descId = "Daftar centang yang bisa ditambah kapan saja.",
            colorKey = "peach",
            coverStyle = "PASTEL_BAND",
            layoutMode = "CHECKLIST",
            category = "Personal",
            folder = "Personal",
            paper = "LINES",
            titleEn = "Shopping List",
            titleId = "Daftar Belanja",
            contentEn = """
# 🛒 Shopping List

> Budget: 

## Notes
- 
""".trimIndent(),
            contentId = """
# 🛒 Daftar Belanja

> Anggaran: 

## Catatan
- 
""".trimIndent(),
            checklistEn = listOf("Vegetables", "Fruit", "Eggs & milk", "Rice / noodles", "Snacks"),
            checklistId = listOf("Sayur", "Buah", "Telur & susu", "Beras / mi", "Camilan"),
            tags = listOf("belanja")
        )
    )
}

@Composable
fun NoteTemplateGalleryScreen(
    onPickTemplate: (String) -> Unit,
    onBlank: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val isId = strings.isIndonesian

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("tpl_back")) {
                Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = strings.t("Back", "Kembali"))
            }
            Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(
                    strings.t("Choose a template", "Pilih template"),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    strings.t("Start pretty, or start blank.", "Mulai dengan cantik, atau mulai kosong."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                BlankTemplateCard(onClick = onBlank)
            }
            itemsIndexed(NoteTemplates.all) { index, template ->
                TemplateCard(
                    template = template,
                    isId = isId,
                    index = index,
                    onClick = { onPickTemplate(template.id) }
                )
            }
        }
    }
}

@Composable
private fun BlankTemplateCard(onClick: () -> Unit) {
    val palette = LocalNanaPalette.current
    val strings = LocalNanaStrings.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        border = BorderStroke(1.5.dp, palette.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("tpl_blank")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("✏️", style = MaterialTheme.typography.headlineMedium)
            Column(modifier = Modifier.padding(start = 14.dp)) {
                Text(
                    strings.t("Blank note", "Catatan kosong"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    strings.t("A clean page, your own way.", "Halaman bersih, bebas sesukamu."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: NoteTemplate,
    isId: Boolean,
    index: Int,
    onClick: () -> Unit
) {
    val palette = LocalNanaPalette.current
    val tint = colorForTagKey(template.colorKey)
    val tilt = if (index % 2 == 0) -1.2f else 1.2f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .rotate(tilt)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = tint.copy(alpha = 0.38f),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.85f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
                .testTag("tpl_${template.id}")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface)
                ) {
                    PaperPreview(
                        paper = template.paper,
                        ink = palette.onBackground,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        template.emoji,
                        style = MaterialTheme.typography.displaySmall,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    template.name(isId),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    template.description(isId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // Washi tape di atas kartu
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .size(width = 48.dp, height = 14.dp)
                .rotate(-4f)
                .background(tint.copy(alpha = 0.95f), RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun PaperPreview(paper: String, ink: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val left = 18.dp.toPx()
        val right = w - 10.dp.toPx()
        val step = 14.dp.toPx()
        val faint = ink.copy(alpha = 0.14f)

        when (paper) {
            "LINES" -> {
                var y = 26.dp.toPx()
                while (y < h - 6.dp.toPx()) {
                    drawLine(faint, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
                    y += step
                }
            }
            "DOTS" -> {
                var y = 16.dp.toPx()
                while (y < h - 6.dp.toPx()) {
                    var x = left
                    while (x < right) {
                        drawCircle(ink.copy(alpha = 0.22f), radius = 1.2.dp.toPx(), center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
            "GRID" -> {
                var y = 16.dp.toPx()
                while (y < h - 6.dp.toPx()) {
                    drawLine(faint, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
                    y += step
                }
                var x = left
                while (x < right) {
                    drawLine(faint, Offset(x, 8.dp.toPx()), Offset(x, h - 8.dp.toPx()), strokeWidth = 1.dp.toPx())
                    x += step
                }
            }
            else -> Unit
        }

        // Cincin spiral di sisi kiri
        var cy = 12.dp.toPx()
        while (cy < h - 6.dp.toPx()) {
            drawCircle(
                color = ink.copy(alpha = 0.45f),
                radius = 3.dp.toPx(),
                center = Offset(7.dp.toPx(), cy),
                style = Stroke(width = 1.5.dp.toPx())
            )
            cy += step
        }
    }
}
