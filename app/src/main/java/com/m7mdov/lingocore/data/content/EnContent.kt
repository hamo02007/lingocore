package com.m7mdov.lingocore.data.content

object EnContent {
    // word|ar|level|pos|example|exampleAr|ruleTag
    const val VOCAB = """
water|ماء|A1.1|n|I need some water.|أحتاج بعض الماء.
house|بيت|A1.1|n|This is my house.|هذا بيتي.
brother|أخ|A1.1|n|My brother is an engineer.|أخي مهندس.|AR_EN_COPULA_DROP
sister|أخت|A1.1|n|My sister is a teacher.|أختي معلمة.|AR_EN_COPULA_DROP
friend|صديق|A1.1|n|He is my best friend.|هو أعز أصدقائي.
food|طعام|A1.1|n|The food is very good.|الطعام جيد جدًا.
book|كتاب|A1.1|n|I read a book every week.|أقرأ كتابًا كل أسبوع.
car|سيارة|A1.1|n|She has a red car.|عندها سيارة حمراء.|AR_EN_ADJ_ORDER
door|باب|A1.1|n|Please close the door.|من فضلك أغلق الباب.
day|يوم|A1.1|n|Have a nice day.|يومك سعيد.
work|عمل / يعمل|A1.1|v|I work in a bank.|أعمل في بنك.
eat|يأكل|A1.1|v|We eat dinner at eight.|نتناول العشاء في الثامنة.
drink|يشرب|A1.1|v|She drinks coffee every morning.|تشرب القهوة كل صباح.
go|يذهب|A1.1|v|I go to school by bus.|أذهب إلى المدرسة بالحافلة.
come|يأتي|A1.1|v|Come here, please.|تعال هنا من فضلك.
want|يريد|A1.1|v|I want a cup of tea.|أريد كوب شاي.
like|يحب|A1.1|v|I like this song.|أحب هذه الأغنية.
big|كبير|A1.1|adj|They live in a big city.|يعيشون في مدينة كبيرة.|AR_EN_ADJ_ORDER
small|صغير|A1.1|adj|It is a small room.|إنها غرفة صغيرة.
happy|سعيد|A1.1|adj|I am very happy today.|أنا سعيد جدًا اليوم.|AR_EN_COPULA_DROP
tired|متعب|A1.1|adj|We are tired after work.|نحن متعبون بعد العمل.|AR_EN_COPULA_DROP
today|اليوم|A1.1|adv|It is hot today.|الجو حار اليوم.
tomorrow|غدًا|A1.1|adv|See you tomorrow.|أراك غدًا.
please|من فضلك|A1.1|adv|Water, please.|ماء من فضلك.
morning|صباح|A1.1|n|Good morning, everyone.|صباح الخير للجميع.
night|ليل / ليلة|A1.1|n|I sleep at night.|أنام بالليل.
money|مال / فلوس|A1.1|n|I don't have much money.|ليس معي مال كثير.
time|وقت|A1.1|n|What time is it?|كم الساعة؟
city|مدينة|A1.1|n|Cairo is a big city.|القاهرة مدينة كبيرة.
park|يركن / حديقة|A1.2|v|Please park near the red sign.|من فضلك اركن قرب اللافتة الحمراء.|AR_EN_PB_CONFUSION
people|ناس|A1.2|n|Many people live here.|يعيش هنا ناس كثيرون.
family|عائلة|A1.2|n|My family is very big.|عائلتي كبيرة جدًا.
help|يساعد|A1.2|v|Can you help me, please?|هل يمكنك مساعدتي من فضلك؟|AR_EN_DO_SUPPORT
buy|يشتري|A1.2|v|I want to buy a new phone.|أريد أن أشتري هاتفًا جديدًا.
pay|يدفع|A1.2|v|Can I pay by card?|هل يمكنني الدفع بالبطاقة؟|AR_EN_PB_CONFUSION
live|يسكن / يعيش|A1.2|v|Where do you live?|أين تسكن؟|AR_EN_DO_SUPPORT
understand|يفهم|A1.2|v|I don't understand the question.|لا أفهم السؤال.|AR_EN_DO_SUPPORT
speak|يتكلم|A1.2|v|Do you speak English?|هل تتكلم الإنجليزية؟|AR_EN_DO_SUPPORT
hungry|جائع|A1.2|adj|Are you hungry?|هل أنت جائع؟|AR_EN_COPULA_DROP
cheap|رخيص|A1.2|adj|This shirt is cheap.|هذا القميص رخيص.
expensive|غالٍ|A1.2|adj|The hotel is too expensive.|الفندق غالٍ جدًا.
always|دائمًا|A1.2|adv|She always arrives early.|هي تصل مبكرًا دائمًا.
never|أبدًا|A1.2|adv|I never drink coffee at night.|لا أشرب القهوة بالليل أبدًا.
very|جدًا|A1.2|adv|The movie was very good.|كان الفيلم جيدًا جدًا.|AR_EN_VF_CONFUSION
weekend|عطلة نهاية الأسبوع|A1.2|n|What do you do at the weekend?|ماذا تفعل في العطلة؟
borrow|يستعير|A2.1|v|Can I borrow your pen?|هل أستعير قلمك؟
married|متزوج|A2.1|adj|I am married to a doctor.|أنا متزوج من طبيبة.|AR_EN_LITERAL_PREP
ferry|عبّارة|A2.1|n|We caught the early ferry at six.|ركبنا العبّارة المبكرة في السادسة.|AR_EN_VF_CONFUSION
appointment|موعد|A2.1|n|I have an appointment at ten.|عندي موعد في العاشرة.
journey|رحلة|A2.1|n|The journey took three hours.|استغرقت الرحلة ثلاث ساعات.
decide|يقرر|A2.1|v|We decided to stay home.|قررنا أن نبقى في البيت.
remember|يتذكر|A2.1|v|I can't remember his name.|لا أتذكر اسمه.
arrive|يصل|A2.1|v|The train arrives at noon.|يصل القطار ظهرًا.|AR_EN_LITERAL_PREP
crowded|مزدحم|A2.1|adj|The bus was very crowded.|كانت الحافلة مزدحمة جدًا.
went|ذهبَ (ماضي go)|A2.1|v|They went to Alexandria last Friday.|ذهبوا إلى الإسكندرية الجمعة الماضية.
usually|عادةً|A2.1|adv|I usually walk to work.|عادةً أمشي إلى العمل.
afford|يقدر على تكلفة|A2.2|v|He couldn't afford the ticket.|لم يستطع تحمّل ثمن التذكرة.
advice|نصيحة|A2.2|n|Can you give me some advice?|هل يمكنك أن تنصحني؟|AR_EN_UNCOUNTABLE
information|معلومات|A2.2|n|I need more information.|أحتاج معلومات أكثر.|AR_EN_UNCOUNTABLE
experience|خبرة / تجربة|A2.2|n|She has a lot of experience.|عندها خبرة كبيرة.
improve|يحسّن|A2.2|v|I want to improve my English.|أريد أن أحسّن لغتي الإنجليزية.
suggest|يقترح|A2.2|v|I suggest a short break.|أقترح استراحة قصيرة.
already|بالفعل / خلاص|A2.2|adv|I have already eaten.|أكلت خلاص.|AR_EN_PRES_PERF
since|منذ|A2.2|prep|I have worked here since 2021.|أعمل هنا منذ 2021.|AR_EN_PRES_PERF
life|حياة|A2.2|n|Life is beautiful.|الحياة جميلة.|AR_EN_ARTICLE_OVERUSE
reliable|موثوق|B1.1|adj|We need a reliable car.|نحتاج سيارة يُعتمد عليها.
achieve|يحقق|B1.1|v|You can achieve your goals.|تستطيع أن تحقق أهدافك.
career|مسيرة مهنية|B1.1|n|He started his career in Dubai.|بدأ مسيرته المهنية في دبي.
opinion|رأي|B1.1|n|In my opinion, it's too late.|في رأيي، فات الأوان.|AR_EN_LITERAL_PREP
manage|يدير / يتمكن|B1.1|v|She manages a small team.|تدير فريقًا صغيرًا.
attend|يحضر|B1.1|v|I attended the meeting yesterday.|حضرت الاجتماع أمس.|AR_EN_LITERAL_PREP
negotiate|يتفاوض|B1.2|v|We negotiated a better price.|تفاوضنا على سعر أفضل.
although|مع أن|B1.2|conj|Although it rained, we went out.|مع أنها أمطرت خرجنا.
demand|طلب|B1.2|n|Demand for cars soared.|ارتفع الطلب على السيارات بشدة.
maintain|يحافظ على|B1.2|v|They maintained steady prices.|حافظوا على أسعار مستقرة.
forward|إلى الأمام|B1.2|adv|I look forward to meeting you.|أتطلع للقائك.
efficient|كفء / فعّال|B1.2|adj|The new system is more efficient.|النظام الجديد أكثر كفاءة.
reluctant|متردد / غير راغب|B2.1|adj|He was reluctant to leave.|كان مترددًا في المغادرة.
deadline|الموعد النهائي|B2.1|n|We missed the deadline.|فاتنا الموعد النهائي.
consequence|عاقبة / نتيجة|B2.1|n|Every choice has consequences.|كل اختيار له عواقب.
assume|يفترض|B2.1|v|I assume you're busy.|أفترض أنك مشغول.
compelling|مقنع بقوة|B2.2|adj|The report offers a compelling case.|يقدم التقرير حجة مقنعة.
comprehensive|شامل|B2.2|adj|We need a comprehensive plan.|نحتاج خطة شاملة.
margin|هامش|B2.2|n|Profit margins shrank last year.|تقلصت هوامش الربح العام الماضي.
undermine|يقوّض|B2.2|v|Rumours can undermine trust.|الشائعات قد تقوّض الثقة.
ambiguous|غامض / ملتبس|C1.1|adj|The answer was deliberately ambiguous.|كانت الإجابة ملتبسة عمدًا.
tepid|فاتر|C1.1|adj|His support was tepid.|كان دعمه فاترًا.
pragmatic|عملي / براغماتي|C1.1|adj|We took a pragmatic approach.|اتبعنا نهجًا عمليًا.
ubiquitous|منتشر في كل مكان|C1.1|adj|Phones are ubiquitous now.|الهواتف منتشرة في كل مكان الآن.
untenable|غير قابل للاستمرار|C1.2|adj|The plan proved untenable.|ثبت أن الخطة غير قابلة للاستمرار.
superfluous|زائد عن الحاجة|C1.2|adj|Cut the superfluous details.|احذف التفاصيل الزائدة.
"""

    val RULES = listOf(
        InterferenceRule("AR_EN_COPULA_DROP", Lang.EN, "حذف is/am/are",
            "العربية لا تحتاج فعل الكينونة في الجملة الاسمية، لكن الإنجليزية لازم فيها is/am/are.",
            "أخي مهندس.", listOf("My brother is an engineer.", "My brother engineer.", "My brother is engineer.", "Brother my is engineer."), 0),
        InterferenceRule("AR_EN_PB_CONFUSION", Lang.EN, "الخلط بين p و b",
            "صوت /p/ مش موجود في العربية؛ انفخ هواء خفيف مع p (pʰ) والأوتار الصوتية ساكتة.",
            "اختر الكلمة التي معناها «يدفع»:", listOf("pay", "bay", "bae", "pey"), 0),
        InterferenceRule("AR_EN_VF_CONFUSION", Lang.EN, "الخلط بين v و f",
            "v صوت مجهور (الأوتار تهتز) و f مهموس. very غير fairy وferry.",
            "اختر الكلمة التي معناها «جدًا»:", listOf("very", "fery", "ferry", "fairy"), 0),
        InterferenceRule("AR_EN_LITERAL_PREP", Lang.EN, "ترجمة حرف الجر حرفيًا",
            "«متزوج من» = married to، «وصل إلى المدينة» = arrived in the city. حروف الجر لا تُترجم حرفيًا.",
            "أنا متزوج من طبيبة.", listOf("I am married to a doctor.", "I am married with a doctor.", "I married from a doctor.", "I am marry a doctor."), 0),
        InterferenceRule("AR_EN_PRES_PERF", Lang.EN, "المضارع التام مع since/for",
            "الفعل اللي بدأ في الماضي ولسه مستمر يأخذ have + V3 مع since/for، مش المضارع البسيط.",
            "أعمل في هذه الشركة منذ 2021.", listOf("I have worked in this company since 2021.", "I work in this company since 2021.", "I am working in this company since 2021.", "I worked in this company since 2021."), 0),
        InterferenceRule("AR_EN_UNCOUNTABLE", Lang.EN, "الأسماء غير المعدودة",
            "advice و information و news لا تُجمع ولا تأخذ a/an. قل some advice أو a piece of advice.",
            "هل يمكنك أن تعطيني نصيحة؟", listOf("Can you give me some advice?", "Can you give me an advice?", "Can you give me advices?", "Can you give me many advice?"), 0),
        InterferenceRule("AR_EN_ARTICLE_OVERUSE", Lang.EN, "إضافة the للمفاهيم العامة",
            "في العربية نقول «الحياة جميلة» بأل التعريف، لكن الإنجليزية تحذف the مع المفاهيم العامة.",
            "الحياة جميلة.", listOf("Life is beautiful.", "The life is beautiful.", "The life beautiful.", "A life is beautiful."), 0),
        InterferenceRule("AR_EN_ADJ_ORDER", Lang.EN, "الصفة قبل الموصوف",
            "في العربية الصفة بعد الاسم (سيارة حمراء)، في الإنجليزية قبله: a red car.",
            "عندها سيارة حمراء.", listOf("She has a red car.", "She has a car red.", "She has car red.", "She has a reds car."), 0),
        InterferenceRule("AR_EN_DO_SUPPORT", Lang.EN, "أسئلة do/does",
            "السؤال في الإنجليزية يحتاج do/does قبل الفاعل مع الأفعال العادية، مش نغمة الصوت بس.",
            "أين تسكن؟", listOf("Where do you live?", "Where you live?", "Where you are live?", "Where does you live?"), 0),
    )

    val PAIRS = listOf(
        MinimalPair("en:p:park-bark", Lang.EN, "park", "bark", "/p/ مهموس بنفخة ↔ /b/ مجهور"),
        MinimalPair("en:p:pen-ben", Lang.EN, "pen", "Ben", "/p/ ↔ /b/"),
        MinimalPair("en:p:pin-bin", Lang.EN, "pin", "bin", "/p/ ↔ /b/"),
        MinimalPair("en:p:fan-van", Lang.EN, "fan", "van", "/f/ مهموس ↔ /v/ مجهور"),
        MinimalPair("en:p:ferry-very", Lang.EN, "ferry", "very", "/f/ ↔ /v/"),
        MinimalPair("en:p:few-view", Lang.EN, "few", "view", "/f/ ↔ /v/"),
        MinimalPair("en:p:ship-sheep", Lang.EN, "ship", "sheep", "/ɪ/ قصيرة ↔ /iː/ طويلة"),
        MinimalPair("en:p:full-fool", Lang.EN, "full", "fool", "/ʊ/ قصيرة ↔ /uː/ طويلة"),
        MinimalPair("en:p:bed-bad", Lang.EN, "bed", "bad", "/e/ ↔ /æ/"),
        MinimalPair("en:p:think-sink", Lang.EN, "think", "sink", "/θ/ (ث) ↔ /s/ (س)"),
    )

    val TEXTS = listOf(
        ReaderText("en:t:morning", Lang.EN, "A1.1", "My Morning", "daily",
            "I go to work at eight. I drink coffee every morning. My sister is a teacher. She goes to school by bus. Today is a good day. I am very happy.",
            "شخص يحكي صباحه: يشرب القهوة ويذهب للعمل، وأخته معلمة."),
        ReaderText("en:t:shop", Lang.EN, "A1.2", "At the Shop", "shopping",
            "I want to buy a new phone. The first phone is too expensive. The second phone is cheap but small. Can I pay by card? Yes, you can. I buy the cheap phone and go home.",
            "شراء هاتف: الأول غالٍ والثاني رخيص، والدفع بالبطاقة."),
        ReaderText("en:t:trip", Lang.EN, "A2.1", "A Trip to Alexandria", "travel",
            "Last Friday we went to Alexandria. We caught the early ferry at six. The journey took three hours, and the boat was very crowded. We usually travel by train, but this time we decided to try the sea.",
            "رحلة إلى الإسكندرية بالعبّارة المزدحمة بدلًا من القطار."),
        ReaderText("en:t:advice", Lang.EN, "A2.2", "Asking for Advice", "work",
            "I have worked in a bank since 2021. I want to improve my English, so I asked my manager for some advice. She suggested a short lesson every day. She has a lot of experience, and her advice was useful.",
            "موظف يطلب نصيحة لتحسين الإنجليزية فتقترح مديرته درسًا يوميًا قصيرًا."),
        ReaderText("en:t:factory", Lang.EN, "B1.2", "Steady Prices", "business",
            "Although demand soared last year, the factory maintained steady prices. The managers negotiated with suppliers and made delivery more efficient. Customers say the company is reliable, and they look forward to new products.",
            "مصنع حافظ على أسعاره رغم ارتفاع الطلب بفضل التفاوض وتحسين التوصيل."),
        ReaderText("en:t:report", Lang.EN, "B2.2", "The Annual Report", "business",
            "The annual report offers a compelling case for reform. Sales rose sharply; however, margins shrank. The authors assume that a comprehensive plan is needed, warning that delays could undermine trust and carry serious consequences.",
            "تقرير سنوي يدعو للإصلاح: المبيعات ارتفعت لكن الهوامش انكمشت."),
    )

    val ROLEPLAYS = listOf(
        Roleplay("en:rp:cafe", Lang.EN, "في الكافيه", "A1.2", listOf(
            RoleplayNode("Hi! What can I get you?", "أهلًا! ماذا أحضر لك؟", listOf(
                RoleplayChoice("A coffee, please.", true, "ممتاز! طلب بسيط ومهذب.", 1),
                RoleplayChoice("I want coffee give me.", false, "الترتيب العربي حرفيًا. الأصح: A coffee, please.", 1),
                RoleplayChoice("Coffee is.", false, "جملة ناقصة. قل: A coffee, please.", 1),
            )),
            RoleplayNode("Sure. Small or large?", "حاضر. صغير ولا كبير؟", listOf(
                RoleplayChoice("Large, please.", true, "تمام.", 2),
                RoleplayChoice("The large.", false, "مش محتاج the هنا. قل: Large, please.", 2),
                RoleplayChoice("Big one cup.", false, "الأطبع: A large one, please.", 2),
            )),
            RoleplayNode("That's four dollars. Cash or card?", "أربعة دولارات. كاش ولا بطاقة؟", listOf(
                RoleplayChoice("Can I pay by card?", true, "ممتاز، واستخدمت p صحيحة في pay.", 3),
                RoleplayChoice("I can bay by card?", false, "انتبه: pay بحرف p مش bay. والسؤال يبدأ بـ Can I.", 3),
                RoleplayChoice("By card I pay.", false, "الأصح: Can I pay by card?", 3),
            )),
            RoleplayNode("Of course. Have a nice day!", "طبعًا. يومك سعيد!", listOf(
                RoleplayChoice("Thanks, you too!", true, "رد طبيعي جدًا.", -1),
                RoleplayChoice("Thank you, also you.", false, "الأطبع: Thanks, you too!", -1),
            )),
        )),
        Roleplay("en:rp:interview", Lang.EN, "مقابلة عمل", "B1.1", listOf(
            RoleplayNode("Tell me a little about yourself.", "حدثني قليلًا عن نفسك.", listOf(
                RoleplayChoice("I have worked in marketing since 2020.", true, "استخدام صحيح للمضارع التام مع since.", 1),
                RoleplayChoice("I work in marketing since 2020.", false, "مع since استخدم have worked.", 1),
                RoleplayChoice("I am marketing since 2020.", false, "الأصح: I have worked in marketing since 2020.", 1),
            )),
            RoleplayNode("Why do you want this job?", "لماذا تريد هذه الوظيفة؟", listOf(
                RoleplayChoice("I want to improve my skills and grow my career.", true, "إجابة واضحة ومهنية.", 2),
                RoleplayChoice("Because the money.", false, "ناقصة فعل. الأفضل: I want to grow my career here.", 2),
                RoleplayChoice("I want this job because I want it.", false, "تكرار بلا معلومة. اذكر هدفًا مهنيًا.", 2),
            )),
            RoleplayNode("Do you have any questions for us?", "هل عندك أسئلة لنا؟", listOf(
                RoleplayChoice("Could you give me some information about the team?", true, "information بدون s وبصيغة مهذبة.", -1),
                RoleplayChoice("Can you give me an information?", false, "information غير معدودة: some information.", -1),
                RoleplayChoice("No questions. Finish.", false, "الأفضل أن تسأل سؤالًا يظهر اهتمامك.", -1),
            )),
        )),
    )

    val FUNCTION_WORDS = setOf(
        "i", "you", "he", "she", "it", "we", "they", "me", "him", "her", "us", "them", "my", "your", "his", "its", "our", "their",
        "a", "an", "the", "this", "that", "these", "those", "is", "am", "are", "was", "were", "be", "been", "have", "has", "had",
        "do", "does", "did", "not", "don't", "can", "can't", "could", "will", "would", "should", "and", "or", "but", "so", "to",
        "of", "in", "on", "at", "by", "for", "with", "from", "up", "too", "yes", "no", "every", "some", "many", "much", "more",
        "first", "second", "new", "good", "one", "two", "three", "last", "time", "home", "school", "bus", "train", "phone",
        "what", "where", "when", "who", "how", "there", "here", "after", "very", "all", "out", "about", "then", "say", "says",
    )
}
