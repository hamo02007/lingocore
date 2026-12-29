package com.m7mdov.lingocore.data.content

object DeContent {
    // [der|die|das|die*] word|ar|level|pos|example|exampleAr|ruleTag
    const val VOCAB = """
das Haus|بيت|A1.1|n|Das Haus ist sehr alt.|البيت قديم جدًا.
der Tisch|طاولة|A1.1|n|Der Tisch ist neu.|الطاولة جديدة.
die Tür|باب|A1.1|n|Die Tür ist noch offen.|الباب ما زال مفتوحًا.|AR_DE_UMLAUT
das Wasser|ماء|A1.1|n|Ich trinke gern Wasser.|أحب شرب الماء.
der Kaffee|قهوة|A1.1|n|Der Kaffee ist heiß.|القهوة ساخنة.
die Frau|امرأة / زوجة|A1.1|n|Die Frau arbeitet hier.|المرأة تعمل هنا.
der Mann|رجل / زوج|A1.1|n|Der Mann liest ein Buch.|الرجل يقرأ كتابًا.
das Kind|طفل|A1.1|n|Das Kind spielt im Garten.|الطفل يلعب في الحديقة.
das Buch|كتاب|A1.1|n|Das Buch liegt auf dem Tisch.|الكتاب على الطاولة.|AR_DE_WECHSEL
die Stadt|مدينة|A1.1|n|Berlin ist eine große Stadt.|برلين مدينة كبيرة.
der Tag|يوم|A1.1|n|Heute ist ein schöner Tag.|اليوم يوم جميل.
die Zeit|وقت|A1.1|n|Ich habe keine Zeit.|ليس عندي وقت.
das Brot|خبز|A1.1|n|Das Brot ist frisch.|الخبز طازج.
die Wohnung|شقة|A1.1|n|Die Wohnung ist klein.|الشقة صغيرة.|AR_DE_ARTIKEL_SUFFIX
trinken|يشرب|A1.1|v|Ich trinke morgens Tee.|أشرب الشاي صباحًا.
essen|يأكل|A1.1|v|Wir essen um sieben.|نأكل في السابعة.
wohnen|يسكن|A1.1|v|Ich wohne in Kairo.|أسكن في القاهرة.
kommen|يأتي|A1.1|v|Ich komme aus Ägypten.|أنا من مصر.
gehen|يذهب / يمشي|A1.1|v|Wir gehen nach Hause.|نذهب إلى البيت.
heute|اليوم|A1.1|adv|Heute ist es kalt.|الجو بارد اليوم.
morgen|غدًا|A1.1|adv|Morgen fahre ich nach Berlin.|غدًا أسافر إلى برلين.|AR_DE_V2_ORDER
gut|جيد|A1.1|adj|Das Essen ist gut.|الطعام جيد.
groß|كبير|A1.1|adj|Das Zimmer ist groß.|الغرفة كبيرة.
klein|صغير|A1.1|adj|Mein Auto ist klein.|سيارتي صغيرة.
danke|شكرًا|A1.1|adv|Danke schön!|شكرًا جزيلًا!
der Bruder|أخ|A1.2|n|Ich helfe meinem Bruder.|أساعد أخي.|AR_DE_DATIV_VERB
die Schwester|أخت|A1.2|n|Meine Schwester studiert Medizin.|أختي تدرس الطب.
der Zug|قطار|A1.2|n|Der Zug fährt um acht Uhr ab.|القطار يغادر في الثامنة.|AR_DE_SEPARABLE
der Hund|كلب|A1.2|n|Ich habe einen Hund gesehen.|رأيت كلبًا.|AR_DE_CASE_AKK
das Auto|سيارة|A1.2|n|Das Auto ist kaputt.|السيارة معطلة.
die Arbeit|عمل|A1.2|n|Die Arbeit beginnt um neun.|يبدأ العمل في التاسعة.
das Zimmer|غرفة|A1.2|n|Das Zimmer ist sauber.|الغرفة نظيفة.
die* Eltern|الوالدان|A1.2|n|Meine Eltern wohnen in Alexandria.|والداي يسكنان في الإسكندرية.
fahren|يسافر / يقود|A1.2|v|Ich fahre mit dem Bus.|أركب الحافلة.|AR_DE_V2_ORDER
bezahlen|يدفع|A1.2|v|Kann ich mit Karte bezahlen?|هل يمكنني الدفع بالبطاقة؟
helfen|يساعد|A1.2|v|Kannst du mir helfen?|هل يمكنك مساعدتي؟|AR_DE_DATIV_VERB
sprechen|يتكلم|A1.2|v|Sprechen Sie Englisch?|هل تتكلم الإنجليزية؟
müde|متعب|A1.2|adj|Ich bin heute sehr müde.|أنا متعب جدًا اليوم.|AR_DE_UMLAUT
teuer|غالٍ|A1.2|adj|Das Hotel ist zu teuer.|الفندق غالٍ جدًا.
billig|رخيص|A1.2|adj|Das Brot ist billig.|الخبز رخيص.
die Zeitung|جريدة|A2.1|n|Ich lese die Zeitung.|أقرأ الجريدة.|AR_DE_ARTIKEL_SUFFIX
die Freiheit|حرية|A2.1|n|Die Freiheit ist wichtig.|الحرية مهمة.|AR_DE_ARTIKEL_SUFFIX
das Mädchen|فتاة|A2.1|n|Das Mädchen lacht.|الفتاة تضحك.|AR_DE_ARTIKEL_SUFFIX
der Termin|موعد|A2.1|n|Ich habe morgen einen Termin.|عندي موعد غدًا.
die Reise|رحلة|A2.1|n|Die Reise war lang.|كانت الرحلة طويلة.
abfahren|يغادر (مركبة)|A2.1|v|Der Bus fährt gleich ab.|الحافلة ستغادر حالًا.|AR_DE_SEPARABLE
erklären|يشرح|A2.1|v|Kannst du das erklären?|هل يمكنك شرح ذلك؟
vergessen|ينسى|A2.1|v|Ich habe den Namen vergessen.|نسيت الاسم.
krank|مريض|A2.1|adj|Er ist heute krank.|هو مريض اليوم.
die Erfahrung|خبرة / تجربة|A2.2|n|Sie hat viel Erfahrung.|عندها خبرة كبيرة.|AR_DE_ARTIKEL_SUFFIX
die Hausaufgabe|واجب منزلي|A2.2|n|Die Hausaufgabe ist schwer.|الواجب صعب.|AR_DE_KOMPOSITA
der Kollege|زميل|A2.2|n|Mein Kollege kommt aus Wien.|زميلي من فيينا.
weil|لأن|A2.2|conj|Er bleibt zu Hause, weil er krank ist.|يبقى في البيت لأنه مريض.|AR_DE_V_END
dass|أنّ|A2.2|conj|Ich weiß, dass du recht hast.|أعرف أنك على حق.|AR_DE_V_END
bleiben|يبقى|A2.2|v|Wir bleiben noch eine Woche.|سنبقى أسبوعًا آخر.
warten|ينتظر|A2.2|v|Wir warten auf den Bus.|ننتظر الحافلة.
unterscheiden|يميّز / يفرّق|B1.1|v|Ich kann die Wörter nicht unterscheiden.|لا أستطيع التمييز بين الكلمات.
die Meinung|رأي|B1.1|n|Meiner Meinung nach ist das richtig.|في رأيي هذا صحيح.|AR_DE_ARTIKEL_SUFFIX
die Entscheidung|قرار|B1.1|n|Wir müssen eine Entscheidung treffen.|يجب أن نتخذ قرارًا.
der Regen|مطر|B1.1|n|Trotz des Regens fand das Konzert statt.|أقيم الحفل رغم المطر.
verschieben|يؤجل|B1.1|v|Ich möchte den Termin verschieben.|أريد تأجيل الموعد.
zuverlässig|موثوق|B1.2|adj|Er ist sehr zuverlässig.|هو موثوق جدًا.
die Bedingung|شرط|B1.2|n|Unter dieser Bedingung komme ich.|بهذا الشرط آتي.|AR_DE_ARTIKEL_SUFFIX
die Versicherung|تأمين|B1.2|n|Die Versicherung ist teuer.|التأمين غالٍ.|AR_DE_ARTIKEL_SUFFIX
allerdings|لكن / على أي حال|B1.2|adv|Das ist gut, allerdings etwas teuer.|هذا جيد، لكنه غالٍ قليلًا.
nachhaltig|مستدام|B2.1|adj|Wir brauchen nachhaltige Lösungen.|نحتاج حلولًا مستدامة.
die Verantwortung|مسؤولية|B2.1|n|Wer trägt die Verantwortung?|من يتحمل المسؤولية؟|AR_DE_ARTIKEL_SUFFIX
die Rückmeldung|ملاحظات / رد|B2.1|n|Ich warte auf Ihre Rückmeldung.|أنتظر ردك.|AR_DE_ARTIKEL_SUFFIX
beeinträchtigen|يضعف / يؤثر سلبًا|B2.2|v|Lärm kann die Konzentration beeinträchtigen.|الضوضاء قد تضعف التركيز.
die Krankenversicherungskarte|بطاقة التأمين الصحي|B2.2|n|Bitte zeigen Sie Ihre Krankenversicherungskarte.|من فضلك أظهر بطاقة تأمينك الصحي.|AR_DE_KOMPOSITA
gewährleisten|يضمن|C1.1|v|Wir müssen die Sicherheit gewährleisten.|يجب أن نضمن الأمان.
der Vorstand|مجلس الإدارة|C1.1|n|Der Vorstand hielt am Zeitplan fest.|تمسك المجلس بالجدول الزمني.
unumgänglich|لا مفر منه|C1.1|adj|Eine Reform ist unumgänglich.|الإصلاح لا مفر منه.
unverhältnismäßig|غير متناسب|C1.2|adj|Die Kosten sind unverhältnismäßig hoch.|التكاليف مرتفعة بشكل غير متناسب.
die Zustimmung|موافقة|C1.2|n|Der Entwurf stößt auf breite Zustimmung.|تلقى المسودة موافقة واسعة.|AR_DE_ARTIKEL_SUFFIX
"""

    val RULES = listOf(
        InterferenceRule("AR_DE_ARTIKEL_SUFFIX", Lang.DE, "اللواحق تحدد الجنس",
            "-ung و -heit و -keit و -schaft و -ion دائمًا die، و -chen و -lein دائمًا das.",
            "أي أداة صحيحة لكلمة Wohnung (شقة)؟", listOf("die Wohnung", "der Wohnung", "das Wohnung", "den Wohnung"), 0),
        InterferenceRule("AR_DE_V2_ORDER", Lang.DE, "الفعل في المركز الثاني",
            "في الجملة الخبرية الفعل المصرّف دائمًا في الخانة الثانية، حتى لو بدأت بظرف مثل Morgen.",
            "غدًا أسافر إلى برلين.", listOf("Morgen fahre ich nach Berlin.", "Morgen ich fahre nach Berlin.", "Morgen ich nach Berlin fahre.", "Fahre morgen ich nach Berlin."), 0),
        InterferenceRule("AR_DE_V_END", Lang.DE, "الفعل في آخر الجملة بعد weil/dass",
            "بعد weil و dass و wenn ينتقل الفعل المصرّف لآخر الجملة الفرعية.",
            "يبقى في البيت لأنه مريض اليوم.", listOf("Er bleibt zu Hause, weil er heute krank ist.", "Er bleibt zu Hause, weil er ist heute krank.", "Er bleibt zu Hause, weil ist er heute krank.", "Er bleibt zu Hause, weil krank er heute ist."), 0),
        InterferenceRule("AR_DE_CASE_AKK", Lang.DE, "المفعول به المذكر Akkusativ",
            "المذكر فقط يتغير في Akkusativ: der → den و ein → einen.",
            "رأيت كلبًا. (der Hund)", listOf("Ich habe einen Hund gesehen.", "Ich habe ein Hund gesehen.", "Ich habe einem Hund gesehen.", "Ich habe der Hund gesehen."), 0),
        InterferenceRule("AR_DE_DATIV_VERB", Lang.DE, "أفعال الـ Dativ",
            "helfen و danken و gefallen تأخذ Dativ دائمًا: meinem Bruder.",
            "أساعد أخي. (der Bruder)", listOf("Ich helfe meinem Bruder.", "Ich helfe meinen Bruder.", "Ich helfe mein Bruder.", "Ich helfe meiner Bruder."), 0),
        InterferenceRule("AR_DE_WECHSEL", Lang.DE, "حروف الجر المتبدلة",
            "Wo? (مكان ثابت) → Dativ، Wohin? (حركة لاتجاه) → Akkusativ.",
            "الكتاب موجود على الطاولة.", listOf("Das Buch liegt auf dem Tisch.", "Das Buch liegt auf den Tisch.", "Das Buch liegt auf der Tisch.", "Das Buch liegt auf des Tisch."), 0),
        InterferenceRule("AR_DE_SEPARABLE", Lang.DE, "الأفعال المنفصلة",
            "الأفعال مثل abfahren تنفصل: الجزء الأول (ab) يذهب لآخر الجملة.",
            "القطار يغادر في الثامنة.", listOf("Der Zug fährt um acht Uhr ab.", "Der Zug abfährt um acht Uhr.", "Der Zug fährt ab um acht Uhr.", "Der Zug ab fährt um acht Uhr."), 0),
        InterferenceRule("AR_DE_KOMPOSITA", Lang.DE, "جنس الكلمة المركبة",
            "الكلمة المركبة تأخذ جنس آخر جزء فيها: die Kranken + versicherungs + Karte → die.",
            "ما أداة Krankenversicherungskarte؟", listOf("die", "der", "das", "بدون أداة"), 0),
        InterferenceRule("AR_DE_UMLAUT", Lang.DE, "نطق ü و ö",
            "ü = انطق «إي» مع ضم الشفتين، ö = «إي» قصيرة مع ضم الشفتين. Tür غير Tier.",
            "أي كلمة معناها «باب»؟", listOf("Tür", "Tier", "Tour", "Tor"), 0),
    )

    val PAIRS = listOf(
        MinimalPair("de:p:tuer-tier", Lang.DE, "Tür", "Tier", "ü مضمومة ↔ ie ممدودة"),
        MinimalPair("de:p:schoen-schon", Lang.DE, "schön", "schon", "ö مضمومة ↔ o"),
        MinimalPair("de:p:kueste-kiste", Lang.DE, "Küste", "Kiste", "ü ↔ i"),
        MinimalPair("de:p:loesen-lesen", Lang.DE, "lösen", "lesen", "ö ↔ e"),
        MinimalPair("de:p:fuehlen-fuellen", Lang.DE, "fühlen", "füllen", "ü طويلة ↔ ü قصيرة"),
        MinimalPair("de:p:staat-stadt", Lang.DE, "Staat", "Stadt", "aa طويلة ↔ a قصيرة"),
        MinimalPair("de:p:beet-bett", Lang.DE, "Beet", "Bett", "ee طويلة ↔ e قصيرة"),
        MinimalPair("de:p:dach-dich", Lang.DE, "Dach", "dich", "ach (خ) ↔ ich (ش ناعمة)"),
    )

    val TEXTS = listOf(
        ReaderText("de:t:morgen", Lang.DE, "A1.1", "Mein Morgen", "daily",
            "Ich wohne in Kairo. Ich trinke morgens Tee. Dann gehe ich zur Arbeit. Heute ist ein schöner Tag. Das Essen ist gut.",
            "شخص يحكي صباحه في القاهرة: شاي ثم العمل."),
        ReaderText("de:t:familie", Lang.DE, "A1.2", "Meine Familie", "family",
            "Meine Eltern wohnen in Alexandria. Meine Schwester studiert Medizin. Ich helfe meinem Bruder bei den Hausaufgaben. Wir haben einen Hund. Das Haus ist sehr alt.",
            "وصف العائلة: الوالدان في الإسكندرية والأخت تدرس الطب."),
        ReaderText("de:t:reise", Lang.DE, "A2.1", "Die Reise nach Berlin", "travel",
            "Morgen fahre ich nach Berlin. Der Zug fährt um acht Uhr ab. Die Reise ist lang, aber ich lese die Zeitung. Ich habe einen Termin in der Stadt.",
            "رحلة بالقطار إلى برلين لموعد في المدينة."),
        ReaderText("de:t:krank", Lang.DE, "A2.2", "Zu Hause bleiben", "health",
            "Mein Kollege bleibt heute zu Hause, weil er krank ist. Ich weiß, dass er viel Arbeit hat. Wir warten auf seine Rückmeldung. Er hat viel Erfahrung.",
            "زميل مريض يبقى في البيت، والفريق ينتظر رده."),
        ReaderText("de:t:konzert", Lang.DE, "B1.2", "Das Konzert", "culture",
            "Trotz des Regens fand das Konzert statt, allerdings verspätete sich die Band um zwanzig Minuten. Ich wollte den Termin eigentlich verschieben, aber meine Freundin ist sehr zuverlässig und war pünktlich.",
            "أقيم الحفل رغم المطر بتأخير عشرين دقيقة."),
        ReaderText("de:t:vorstand", Lang.DE, "C1.1", "Der Zeitplan", "business",
            "Ungeachtet wiederholter Bedenken hielt der Vorstand an dem ambitionierten Zeitplan fest. Eine Reform sei unumgänglich, hieß es. Kritiker meinen, dass die Kosten unverhältnismäßig hoch seien und die Qualität beeinträchtigen könnten.",
            "المجلس تمسك بالجدول رغم المخاوف، والمنتقدون يرون التكلفة غير متناسبة."),
    )

    val ROLEPLAYS = listOf(
        Roleplay("de:rp:baecker", Lang.DE, "في المخبز", "A1.2", listOf(
            RoleplayNode("Guten Morgen! Was darf es sein?", "صباح الخير! ماذا تريد؟", listOf(
                RoleplayChoice("Ein Brot, bitte.", true, "طلب بسيط ومهذب.", 1),
                RoleplayChoice("Ich will Brot geben.", false, "معنى غلط. قل: Ein Brot, bitte.", 1),
                RoleplayChoice("Brot ich möchte.", false, "الفعل في المركز الثاني: Ich möchte ein Brot.", 1),
            )),
            RoleplayNode("Gern. Sonst noch etwas?", "حاضر. أي شيء آخر؟", listOf(
                RoleplayChoice("Nein, danke. Kann ich mit Karte bezahlen?", true, "ممتاز: الفعل Kann في الأول للسؤال.", 2),
                RoleplayChoice("Nein danke. Ich kann mit Karte bezahlen?", false, "السؤال يبدأ بالفعل: Kann ich ...?", 2),
                RoleplayChoice("Karte bezahlen.", false, "الأصح: Kann ich mit Karte bezahlen?", 2),
            )),
            RoleplayNode("Ja, natürlich. Schönen Tag noch!", "طبعًا. يومك سعيد!", listOf(
                RoleplayChoice("Danke, Ihnen auch!", true, "رد طبيعي ومهذب.", -1),
                RoleplayChoice("Danke, auch du.", false, "مع الغرباء استخدم Sie: Ihnen auch.", -1),
            )),
        )),
        Roleplay("de:rp:arzt", Lang.DE, "عند الطبيب", "A2.2", listOf(
            RoleplayNode("Was fehlt Ihnen?", "مما تشكو؟", listOf(
                RoleplayChoice("Ich bin seit gestern krank und sehr müde.", true, "وصف واضح.", 1),
                RoleplayChoice("Ich krank seit gestern.", false, "ناقص الفعل: Ich bin seit gestern krank.", 1),
                RoleplayChoice("Krank bin.", false, "الأصح: Ich bin krank.", 1),
            )),
            RoleplayNode("Haben Sie Ihre Krankenversicherungskarte?", "معك بطاقة التأمين الصحي؟", listOf(
                RoleplayChoice("Ja, hier ist die Karte.", true, "die Karte: الجنس يتبع آخر جزء.", 2),
                RoleplayChoice("Ja, hier ist der Karte.", false, "Karte مؤنث: die Karte.", 2),
                RoleplayChoice("Ja, hier ist das Karte.", false, "Karte مؤنث: die Karte.", 2),
            )),
            RoleplayNode("Gut. Sie bleiben zwei Tage zu Hause.", "تمام. ابقَ يومين في البيت.", listOf(
                RoleplayChoice("Ich bleibe zu Hause, weil ich krank bin.", true, "الفعل bin في الآخر بعد weil. ممتاز!", -1),
                RoleplayChoice("Ich bleibe zu Hause, weil ich bin krank.", false, "بعد weil الفعل في الآخر: weil ich krank bin.", -1),
            )),
        )),
    )

    val FUNCTION_WORDS = setOf(
        "ich", "du", "er", "sie", "es", "wir", "ihr", "mein", "meine", "meinem", "meinen", "meiner", "dein", "sein", "seine", "ihre",
        "der", "die", "das", "den", "dem", "des", "ein", "eine", "einen", "einem", "einer", "ist", "bin", "bist", "sind", "war",
        "hat", "habe", "haben", "hast", "und", "oder", "aber", "nicht", "kein", "keine", "in", "im", "an", "am", "auf", "aus",
        "bei", "mit", "nach", "von", "vom", "zu", "zum", "zur", "um", "für", "sehr", "auch", "noch", "dann", "ja", "nein",
        "uhr", "acht", "zwei", "zwanzig", "minuten", "viel", "hier", "da", "so", "wie", "was", "wo", "wer", "es", "sich",
        "schöner", "schön", "kann", "können", "will", "wollte", "lese", "lang", "hause", "seit", "trotz", "gestern", "bitte",
    )

    val SUFFIX_RULES = listOf(
        SuffixRule("-ung", Gender.DIE, 100, "die Wohnung"),
        SuffixRule("-heit", Gender.DIE, 100, "die Freiheit"),
        SuffixRule("-keit", Gender.DIE, 100, "die Möglichkeit"),
        SuffixRule("-schaft", Gender.DIE, 100, "die Mannschaft"),
        SuffixRule("-ion", Gender.DIE, 99, "die Nation"),
        SuffixRule("-chen", Gender.DAS, 100, "das Mädchen"),
        SuffixRule("-lein", Gender.DAS, 100, "das Fräulein"),
        SuffixRule("-ment", Gender.DAS, 95, "das Dokument"),
        SuffixRule("-ling", Gender.DER, 100, "der Lehrling"),
        SuffixRule("-ismus", Gender.DER, 100, "der Tourismus"),
    )

    val SEMANTIC_GROUPS = listOf(
        SemanticGenderGroup(Gender.DER, "الأيام والشهور والفصول والطقس", 98, "der Montag, der Januar, der Sommer, der Regen", "das Jahr, die Woche, die Nacht"),
        SemanticGenderGroup(Gender.DER, "الاتجاهات وماركات السيارات", 96, "der Norden, der BMW, der Euro", "die Mark, das Pfund"),
        SemanticGenderGroup(Gender.DIE, "الأرقام كأسماء ومعظم الزهور والفاكهة", 90, "die Eins, die Rose, die Banane", "der Apfel, der Pfirsich"),
        SemanticGenderGroup(Gender.DAS, "المصادر المحوّلة لأسماء والتصغير", 99, "das Essen, das Lesen, das Mädchen", ""),
    )

    /** Returns a suffix-based gender hint for German nouns, or null. */
    fun suffixHint(noun: String): SuffixRule? {
        val n = noun.lowercase()
        return SUFFIX_RULES.firstOrNull { n.endsWith(it.suffix.removePrefix("-")) }
    }
}
