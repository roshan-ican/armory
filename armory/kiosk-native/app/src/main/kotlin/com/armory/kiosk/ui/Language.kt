package com.armory.kiosk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Language {
    var arabic by mutableStateOf(false)

    fun toggle() {
        arabic = !arabic
    }

    fun reset() {
        arabic = false
    }
}

fun tr(en: String, ar: String): String = if (Language.arabic) ar else en

private val arabicLines = mapOf(
    "Look straight at the camera." to "انظر مباشرة إلى الكاميرا.",
    "Turn your head a little to one side." to "أدر رأسك قليلاً إلى جانب واحد.",
    "Now turn a little to the other side." to "الآن أدر رأسك قليلاً إلى الجانب الآخر.",
    "Move a little closer." to "اقترب قليلاً.",
    "Give a small smile." to "ابتسم ابتسامة خفيفة.",
    "Relax and look straight again." to "استرخِ وانظر مباشرة مرة أخرى.",
    "Change your glasses: take them off, or put them on." to "غيّر وضع نظارتك: انزعها أو ضعها.",
    "Blink your eyes" to "رمّش بعينيك",
    "Turn your head to either side, then look back" to "أدر رأسك إلى أي جانب، ثم انظر مجدداً",
    "Give a smile" to "ابتسم",
    "Blink, smile or turn your head" to "رمّش أو ابتسم أو أدر رأسك",
    "Turn your head to your left, then look back" to "أدر رأسك إلى اليسار، ثم انظر مجدداً",
    "Turn your head to your right, then look back" to "أدر رأسك إلى اليمين، ثم انظر مجدداً",
    "Move closer to the camera." to "اقترب من الكاميرا.",
    "Keep your eyes open." to "أبقِ عينيك مفتوحتين.",
    "We don't recognise you yet." to "لم نتعرف عليك بعد.",
    "The server needs to be updated for maintenance." to "يجب تحديث الخادم لدعم الصيانة.",
)

fun line(en: String): String = if (Language.arabic) arabicLines[en] ?: en else en

fun kindWord(kind: String, plural: Boolean = false): String = when {
    !Language.arabic -> if (plural) "${kind}s" else kind
    kind == "pistol" -> if (plural) "مسدسات" else "مسدس"
    kind == "rifle" -> if (plural) "بنادق" else "بندقية"
    else -> kind
}

@Composable
fun LanguageToggle() {
    Box(
        Modifier.height(38.dp).clip(CircleShape).background(Palette.Fill).clickable { Language.toggle() }.padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (Language.arabic) "English" else "عربي", color = Palette.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}
