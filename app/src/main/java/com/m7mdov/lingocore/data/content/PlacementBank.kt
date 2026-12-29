package com.m7mdov.lingocore.data.content

import androidx.compose.runtime.Immutable

enum class Axis(val ar: String) { LEXICON("المفردات"), GRAMMAR("القواعد"), LISTENING("الاستماع"), READING("القراءة"), INTERFERENCE("التداخل العربي") }

/** A calibrated 3PL item. options[0] is always the key; the UI shuffles deterministically. */
@Immutable
data class PlacementItem(
    val id: String,
    val level: String,
    val axis: Axis,
    val a: Double,
    val b: Double,
    val c: Double,
    val promptAr: String,
    val stem: String,
    val audio: String?,
    val options: List<String>,
    val rule: String?,
)

private fun item(
    id: String, level: String, axis: Axis, a: Double, b: Double, promptAr: String, stem: String,
    options: List<String>, rule: String? = null, audio: String? = null, c: Double = 0.2,
) = PlacementItem(id, level, axis, a, b, c, promptAr, stem, audio, options, rule)

object PlacementBank {
    val EN: List<PlacementItem> = listOf(
        item("en-01", "A1.1", Axis.LEXICON, 1.1, -2.8, "ما معنى water؟", "I need some water.", listOf("ماء", "خبز", "طريق", "نافذة")),
        item("en-02", "A1.1", Axis.INTERFERENCE, 1.4, -2.2, "اختر الجملة الصحيحة:", "أخي مهندس.", listOf("My brother is an engineer.", "My brother engineer.", "My brother is engineer.", "Brother my is engineer."), "AR_EN_COPULA_DROP"),
        item("en-03", "A1.2", Axis.LISTENING, 1.3, -1.9, "اسمع: ما الكلمة الأولى بعد Please؟", "", listOf("park", "bark", "mark", "dark"), "AR_EN_PB_CONFUSION", audio = "Please park near the red sign."),
        item("en-04", "A1.2", Axis.GRAMMAR, 1.2, -1.6, "أكمل الفراغ:", "She ___ coffee every morning.", listOf("drinks", "drink", "drinking", "is drink")),
        item("en-05", "A2.1", Axis.INTERFERENCE, 1.5, -1.2, "اختر الصحيح:", "أنا متزوج من طبيبة.", listOf("I am married to a doctor.", "I am married with a doctor.", "I married from a doctor.", "I am marry a doctor."), "AR_EN_LITERAL_PREP"),
        item("en-06", "A2.1", Axis.GRAMMAR, 1.3, -1.0, "أكمل الفراغ:", "They ___ to Alexandria last Friday.", listOf("went", "have gone", "go", "were go")),
        item("en-07", "A2.2", Axis.LISTENING, 1.3, -0.7, "اسمع: أي كلمة نُطقت؟", "", listOf("ferry", "very", "fairy", "berry"), "AR_EN_VF_CONFUSION", audio = "We caught the early ferry at six."),
        item("en-08", "A2.2", Axis.LEXICON, 1.2, -0.5, "ما معنى afford هنا؟", "He couldn't afford the ticket.", listOf("يتحمل تكلفتها ماليًا", "يبحث عنها", "يبيعها", "ينسى موعدها")),
        item("en-09", "B1.1", Axis.GRAMMAR, 1.5, -0.1, "أكمل الفراغ:", "I ___ in this company since 2021.", listOf("have worked", "worked", "am working", "work"), "AR_EN_PRES_PERF"),
        item("en-10", "B1.1", Axis.INTERFERENCE, 1.6, 0.1, "أي جملة سليمة تمامًا؟", "", listOf("Can you give me some advice?", "Can you give me an advice?", "Can you give me advices?", "Can you give me many advice?"), "AR_EN_UNCOUNTABLE"),
        item("en-11", "B1.2", Axis.READING, 1.4, 0.4, "لماذا بقيت الأسعار مستقرة؟", "Although demand soared, the factory maintained steady prices by streamlining delivery routes.", listOf("بسبب تحسين وتبسيط مسارات التوصيل", "لأن الطلب انخفض", "لأن المصنع أُغلق", "بسبب دعم حكومي")),
        item("en-12", "B1.2", Axis.LEXICON, 1.3, 0.6, "أكمل الفراغ:", "She looked forward ___ the new team.", listOf("to meeting", "to meet", "meeting", "for meeting")),
        item("en-13", "B2.1", Axis.GRAMMAR, 1.6, 0.95, "أكمل الفراغ:", "Had I known about the delay, I ___ an earlier train.", listOf("would have taken", "would take", "will take", "had taken")),
        item("en-14", "B2.1", Axis.LISTENING, 1.5, 1.15, "اسمع: ما نبرة المتحدث؟", "", listOf("عتاب لعدم إبلاغه في الوقت المناسب", "طلب تمديد فوري", "تهنئة", "موافقة كاملة"), audio = "You should've told me before the deadline passed."),
        item("en-15", "B2.2", Axis.LEXICON, 1.5, 1.5, "المرادف الأدق لـ compelling:", "The report offers a compelling case for reform.", listOf("مقنع بقوة", "ممل", "عاجل", "مبدئي")),
        item("en-16", "B2.2", Axis.INTERFERENCE, 1.7, 1.7, "أي عبارة أكثر طبيعية في تقرير رسمي؟", "", listOf("Sales rose sharply; however, margins shrank.", "Sales rose sharply and margins shrank and this was bad.", "Sales were risen sharp but margins shrinked.", "Sales rise sharply however margins shrank."), "AR_EN_RUN_ON_WA"),
        item("en-17", "C1.1", Axis.GRAMMAR, 1.7, 2.0, "أكمل الفراغ:", "Not only ___ the flaw, but she also proposed a scalable fix.", listOf("did she spot", "she spotted", "she did spot", "spotted she")),
        item("en-18", "C1.1", Axis.READING, 1.6, 2.25, "ما موقفه؟", "His endorsement was conspicuously tepid, stopping short of committing future funds.", listOf("دعم فاتر وحذر دون التزام مالي", "رفض علني حاد", "حماس مطلق", "تأييد غير مشروط")),
        item("en-19", "C1.2", Axis.LEXICON, 1.8, 2.6, "معنى untenable:", "The proposal proved untenable once hidden maintenance costs surfaced.", listOf("غير قابل للدفاع أو الاستمرار", "غير مرئي", "مجدٍ مؤقتًا", "بالغ التعقيد")),
        item("en-20", "C1.2", Axis.LISTENING, 1.7, 2.85, "اسمع: ما المقصد الحقيقي؟", "", listOf("تشكيك مهذب لكنه حازم في واقعية الجدول الزمني", "إشادة بالخطة", "اعتذار عن التأخير", "عدم اهتمام"), audio = "Far be it from me to cast aspersions, yet the timeline borders on wishful thinking."),
        // Provisional calibration (to be re-estimated from response logs):
        item("en-21", "A1.1", Axis.READING, 1.0, -2.6, "أين تعمل؟", "My name is Sara. I work in a bank.", listOf("في بنك", "في مدرسة", "في مستشفى", "في مطعم")),
        item("en-22", "A1.2", Axis.INTERFERENCE, 1.3, -1.7, "اختر الصحيح:", "أين تسكن؟", listOf("Where do you live?", "Where you live?", "Where you are live?", "Where does you live?"), "AR_EN_DO_SUPPORT"),
        item("en-23", "A2.1", Axis.LISTENING, 1.2, -1.3, "اسمع: كم ساعة استغرقت الرحلة؟", "", listOf("ثلاث ساعات", "ساعة واحدة", "ساعتان", "خمس ساعات"), audio = "The journey took three hours."),
        item("en-24", "A2.2", Axis.READING, 1.3, -0.8, "ماذا اقترحت المديرة؟", "I asked my manager for some advice. She suggested a short lesson every day.", listOf("درسًا قصيرًا كل يوم", "إجازة طويلة", "تغيير العمل", "دروسًا مسائية طويلة")),
        item("en-25", "A2.2", Axis.INTERFERENCE, 1.4, -0.6, "اختر الصحيح:", "الحياة جميلة.", listOf("Life is beautiful.", "The life is beautiful.", "The life beautiful.", "A life is beautiful."), "AR_EN_ARTICLE_OVERUSE"),
        item("en-26", "B1.1", Axis.LEXICON, 1.3, -0.2, "ما معنى reliable؟", "We need a reliable car.", listOf("يُعتمد عليه", "سريع", "رخيص", "قديم")),
        item("en-27", "B2.1", Axis.READING, 1.5, 1.0, "ماذا يحذّر الكتّاب؟", "The authors warn that delays could undermine trust.", listOf("التأخير قد يضعف الثقة", "الثقة ستزيد", "لا يوجد تأخير", "التأخير مفيد")),
        item("en-28", "C1.1", Axis.LEXICON, 1.6, 2.1, "ما معنى ubiquitous؟", "Smartphones have become ubiquitous.", listOf("منتشر في كل مكان", "نادر", "باهظ الثمن", "قديم الطراز")),
    )

    val DE: List<PlacementItem> = listOf(
        item("de-01", "A1.1", Axis.LEXICON, 1.1, -2.8, "ما معنى Entschuldigung!؟", "Entschuldigung!", listOf("عذرًا / لو سمحت", "وداعًا", "شكرًا", "مساء الخير")),
        item("de-02", "A1.1", Axis.INTERFERENCE, 1.4, -2.15, "أي أداة صحيحة لـ Wohnung (شقة)؟", "", listOf("die Wohnung", "der Wohnung", "das Wohnung", "den Wohnung"), "AR_DE_ARTIKEL_SUFFIX"),
        item("de-03", "A1.2", Axis.LISTENING, 1.4, -1.85, "اسمع: أي كلمة نُطقت؟", "", listOf("Tür", "Tour", "Tor", "Tier"), "AR_DE_UMLAUT", audio = "Die Tür ist noch offen."),
        item("de-04", "A1.2", Axis.GRAMMAR, 1.3, -1.55, "أكمل الفراغ:", "Morgen ___ ich nach Berlin.", listOf("fahre", "ich fahre", "fahren", "fährst"), "AR_DE_V2_ORDER"),
        item("de-05", "A2.1", Axis.GRAMMAR, 1.5, -1.15, "أكمل (abfahren):", "Der Zug ___ um 8 Uhr ___.", listOf("fährt … ab", "abfährt … –", "fährt ab … –", "ab … fährt"), "AR_DE_SEPARABLE"),
        item("de-06", "A2.1", Axis.INTERFERENCE, 1.6, -0.95, "أكمل (der Hund):", "Ich habe ___ Hund gesehen.", listOf("einen", "ein", "einem", "einer"), "AR_DE_CASE_AKK"),
        item("de-07", "A2.2", Axis.GRAMMAR, 1.5, -0.65, "أكمل (der Bruder):", "Ich helfe ___ Bruder bei den Hausaufgaben.", listOf("meinem", "meinen", "mein", "meiner"), "AR_DE_DATIV_VERB"),
        item("de-08", "A2.2", Axis.INTERFERENCE, 1.6, -0.4, "أكمل:", "Er bleibt zu Hause, weil ___ .", listOf("er heute krank ist", "er ist heute krank", "ist er heute krank", "krank er heute ist"), "AR_DE_V_END"),
        item("de-09", "B1.1", Axis.GRAMMAR, 1.6, -0.05, "أكمل (مكان ثابت: Wo?):", "Das Buch liegt auf ___ Tisch.", listOf("dem", "den", "der", "des"), "AR_DE_WECHSEL"),
        item("de-10", "B1.1", Axis.LEXICON, 1.3, 0.15, "معنى التركيب:", "Wir warten auf den Bus.", listOf("ننتظر الحافلة", "نسأل عن الحافلة", "نصعد الحافلة", "نلحق الحافلة")),
        item("de-11", "B1.2", Axis.READING, 1.4, 0.45, "ماذا حدث؟", "Trotz des starken Regens fand das Konzert statt, allerdings verspätete sich die Band um zwanzig Minuten.", listOf("أُقيم الحفل رغم المطر بتأخير 20 دقيقة", "أُلغي الحفل", "بدأ مبكرًا", "لم تحضر الفرقة")),
        item("de-12", "B1.2", Axis.LISTENING, 1.4, 0.65, "اسمع: ماذا فعل المتحدث؟", "", listOf("رغب في التأجيل لكن لم يجد موعدًا بديلًا", "ألغى الموعد تمامًا", "نسي الموعد", "حجز موعدين"), audio = "Ich hätte den Termin eigentlich gern verschoben, aber es war nichts mehr frei."),
        item("de-13", "B2.1", Axis.GRAMMAR, 1.6, 0.95, "أكمل (der Kollege):", "Ich suche einen ___ für dieses Projekt.", listOf("erfahrenen Kollegen", "erfahrenen Kollege", "erfahrener Kollegen", "erfahrene Kollege")),
        item("de-14", "B2.1", Axis.GRAMMAR, 1.6, 1.15, "أكمل الفراغ:", "Wenn ich damals besser aufgepasst hätte, ___ mir dieser Fehler nicht passiert.", listOf("wäre", "hätte", "würde", "war")),
        item("de-15", "B2.2", Axis.LEXICON, 1.5, 1.5, "الصياغة الرسمية لـ «يتخذ قرارًا»:", "", listOf("eine Entscheidung treffen", "eine Entscheidung machen", "eine Entscheidung tun", "eine Entscheidung legen")),
        item("de-16", "B2.2", Axis.INTERFERENCE, 1.6, 1.7, "ما جنس Krankenversicherungskarte؟", "", listOf("die", "der", "das", "بدون أداة"), "AR_DE_KOMPOSITA"),
        item("de-17", "C1.1", Axis.GRAMMAR, 1.7, 2.0, "أكمل النعت:", "Die von Experten ___ Studie zeigt klare Ergebnisse.", listOf("veröffentlichte", "veröffentlicht", "veröffentlichende", "veröffentlichten")),
        item("de-18", "C1.1", Axis.READING, 1.6, 2.3, "ما الموقف؟", "Ungeachtet wiederholter Bedenken hielt der Vorstand an dem ambitionierten Zeitplan fest.", listOf("تجاهل المجلس المخاوف وتمسّك بالجدول", "عدّل المجلس الخطة فورًا", "استقال المجلس", "أوقف المشروع")),
        item("de-19", "C1.2", Axis.LEXICON, 1.8, 2.6, "أقرب مقابل لـ in Anspruch nehmen:", "Beratung in Anspruch nehmen", listOf("الاستفادة من / اللجوء إلى الاستشارة", "رفض الاستشارة", "تأجيلها", "كتابتها")),
        item("de-20", "C1.2", Axis.LISTENING, 1.7, 2.85, "اسمع: ما معنى كلام المتحدث؟", "", listOf("يشكك بقوة في حصول المسودة على قبول واسع", "يؤكد نجاحها", "ينتظر التصويت بلا رأي", "يرفض التعليق"), audio = "Dass dieser Entwurf noch auf breite Zustimmung stößt, darf wohl bezweifelt werden."),
        // Provisional calibration (to be re-estimated from response logs):
        item("de-21", "A1.1", Axis.READING, 1.0, -2.6, "من أين هو؟", "Ich heiße Omar. Ich komme aus Ägypten.", listOf("من مصر", "من ألمانيا", "من النمسا", "من سويسرا")),
        item("de-22", "A1.2", Axis.LISTENING, 1.2, -1.7, "اسمع: متى نأكل؟", "", listOf("في السابعة", "في الثامنة", "في السادسة", "في التاسعة"), audio = "Wir essen um sieben."),
        item("de-23", "A2.1", Axis.LEXICON, 1.2, -1.2, "ما معنى vergessen؟", "Ich habe den Namen vergessen.", listOf("نسي", "تذكّر", "كتب", "سأل")),
        item("de-24", "A2.2", Axis.READING, 1.3, -0.7, "لماذا يبقى الزميل في البيت؟", "Mein Kollege bleibt heute zu Hause, weil er krank ist.", listOf("لأنه مريض", "لأنه في إجازة", "لأن الجو ممطر", "لأنه مسافر")),
        item("de-25", "B1.1", Axis.INTERFERENCE, 1.5, -0.25, "أي أداة لـ Meinung؟", "", listOf("die Meinung", "der Meinung", "das Meinung", "den Meinung"), "AR_DE_ARTIKEL_SUFFIX"),
        item("de-26", "B1.2", Axis.LEXICON, 1.4, 0.5, "ما معنى zuverlässig؟", "Er ist sehr zuverlässig.", listOf("موثوق", "متأخر", "كسول", "سريع")),
        item("de-27", "B2.1", Axis.LEXICON, 1.5, 1.0, "ما معنى nachhaltig؟", "Wir brauchen nachhaltige Lösungen.", listOf("مستدام", "مؤقت", "رخيص", "سريع")),
        item("de-28", "C1.1", Axis.LEXICON, 1.6, 2.1, "ما معنى gewährleisten؟", "Wir müssen die Sicherheit gewährleisten.", listOf("يضمن", "يلغي", "يؤجل", "ينتقد")),
    )

    fun bank(lang: Lang) = if (lang == Lang.EN) EN else DE

    /** LexiQuick: 12 real words + 4 pseudo-words (signal detection). Pair = (word, isReal). */
    val LEXI_EN = listOf(
        "house" to true, "happy" to true, "flinter" to false, "borrow" to true, "crowded" to true, "stramp" to false,
        "negotiate" to true, "reliable" to true, "cavilate" to false, "reluctant" to true, "comprehensive" to true,
        "ambiguous" to true, "blormic" to false, "ubiquitous" to true, "pragmatic" to true, "superfluous" to true,
    )
    val LEXI_DE = listOf(
        "das Haus" to true, "trinken" to true, "frengen" to false, "bezahlen" to true, "die Erfahrung" to true,
        "die Plorung" to false, "erklären" to true, "unterscheiden" to true, "verklampen" to false, "zuverlässig" to true,
        "beeinträchtigen" to true, "nachhaltig" to true, "unmösig" to false, "gewährleisten" to true, "unumgänglich" to true,
        "unverhältnismäßig" to true,
    )
    fun lexi(lang: Lang) = if (lang == Lang.EN) LEXI_EN else LEXI_DE
}
