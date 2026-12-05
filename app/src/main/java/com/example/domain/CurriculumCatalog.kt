package com.example.domain

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SubjectArabicColor
import com.example.ui.theme.SubjectBiologyColor
import com.example.ui.theme.SubjectChemistryColor
import com.example.ui.theme.SubjectEnglishColor
import com.example.ui.theme.SubjectGeographyColor
import com.example.ui.theme.SubjectHistoryColor
import com.example.ui.theme.SubjectIctColor
import com.example.ui.theme.SubjectMathColor
import com.example.ui.theme.SubjectPhysicsColor
import com.example.ui.theme.SubjectSocialColor

data class CurriculumSubject(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val stage: CurriculumStage,
    val grade: Int,
    val branches: Set<CurriculumBranch>,
    val categoryTag: String,
    val isGradedInTotal: Boolean = true,
    val accentColor: Color,
    val supportsVisualCanvas: Boolean = true,
    val keyTopicsAr: List<String>,
    val keyTopicsEn: List<String>
) {
    fun displayName(lang: StudyLanguage): String = if (lang == StudyLanguage.AR) nameAr else nameEn
    fun keyTopics(lang: StudyLanguage): List<String> = if (lang == StudyLanguage.AR) keyTopicsAr else keyTopicsEn
}

object CurriculumCatalog {

    val allSubjects: List<CurriculumSubject> = listOf(
        // ==================== THANAWIYA 2026 — GRADE 3 (NEW 5-SUBJECT SYSTEM) ====================
        CurriculumSubject(
            id = "th3_arabic",
            nameEn = "Arabic Language",
            nameAr = "اللغة العربية",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 3,
            branches = setOf(
                CurriculumBranch.SCIENTIFIC_SCIENCE,
                CurriculumBranch.SCIENTIFIC_MATH,
                CurriculumBranch.LITERARY
            ),
            categoryTag = "Core • 80 pts",
            accentColor = SubjectArabicColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("النحو: المشتقات وإعمالها", "البلاغة: التجربة الشعرية", "الأدب: مدرسة الإحياء والبعث", "النصوص المتحررة والقراءة"),
            keyTopicsEn = listOf("Nahw: Derivatives & Syntax", "Balagha: Poetic Experience", "Literature: Revival School", "Unseen Texts & Comprehension")
        ),
        CurriculumSubject(
            id = "th3_english",
            nameEn = "1st Foreign Language (English)",
            nameAr = "اللغة الإنجليزية (لغة أولى)",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 3,
            branches = setOf(
                CurriculumBranch.SCIENTIFIC_SCIENCE,
                CurriculumBranch.SCIENTIFIC_MATH,
                CurriculumBranch.LITERARY
            ),
            categoryTag = "Core • 60 pts",
            accentColor = SubjectEnglishColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("الأزمنة المركبة والمبني للمجهول", "Great Expectations الفصل الأول", "قواعد الروابط و Clauses", "كتابة المقال والترجمة"),
            keyTopicsEn = listOf("Complex Tenses & Passive Voice", "Great Expectations Ch. 1–6", "Relative Clauses & Connectors", "Essay Writing & Translation")
        ),
        CurriculumSubject(
            id = "th3_math",
            nameEn = "Mathematics (Pure & Applied)",
            nameAr = "الرياضيات (البحتة والتطبيقية)",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 3,
            branches = setOf(CurriculumBranch.SCIENTIFIC_MATH),
            categoryTag = "Core • 60 pts",
            accentColor = SubjectMathColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("الاشتقاق وتطبيقات القيم العظمى والصغرى", "التكامل المحدد والمساحات", "الأعداد المركبة والمحددات", "الإحصاء والاحتمال والاتزان (الاستاتيكا)", "قوانين نيوتن للحركة والدفع"),
            keyTopicsEn = listOf("Differentiation & Extrema", "Definite Integrals & Areas", "Complex Numbers & Matrices", "Statics: Equilibrium & Friction", "Dynamics: Newton's Laws & Momentum")
        ),
        CurriculumSubject(
            id = "th3_physics",
            nameEn = "Physics",
            nameAr = "الفيزياء",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 3,
            branches = setOf(CurriculumBranch.SCIENTIFIC_SCIENCE, CurriculumBranch.SCIENTIFIC_MATH),
            categoryTag = "Core • 60 pts",
            accentColor = SubjectPhysicsColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("التيار الكهربي وقانون كيرشوف", "التأثير المغناطيسي للتيار وأجهزة القياس", "الحث الكهرومغناطيسي والدينامو", "دوائر التيار المتردد RLC", "الفيزياء الحديثة وتأثير كومتون"),
            keyTopicsEn = listOf("Electric Current & Kirchhoff's Laws", "Magnetic Field & Galvanometer", "Electromagnetic Induction & Dynamo", "AC Circuits & Resonance", "Modern Physics & Photoelectric Effect")
        ),
        CurriculumSubject(
            id = "th3_chemistry",
            nameEn = "Chemistry",
            nameAr = "الكيمياء",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 3,
            branches = setOf(CurriculumBranch.SCIENTIFIC_SCIENCE, CurriculumBranch.SCIENTIFIC_MATH),
            categoryTag = "Core • 60 pts",
            accentColor = SubjectChemistryColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("العناصر الانتقالية والحديد", "التحليل الكيميائي والمعايرة", "الاتزان الكيميائي وقاعدة لوشاتيليه", "الكيمياء الكهربية والخلايا الجلفانية", "الكيمياء العضوية: الهيدروكربونات والمشتقات"),
            keyTopicsEn = listOf("Transition Elements & Iron", "Analytical Chemistry & Titration", "Chemical Equilibrium & pH", "Electrochemistry & Galvanic Cells", "Organic Chemistry & Functional Groups")
        ),
        CurriculumSubject(
            id = "th3_biology",
            nameEn = "Biology",
            nameAr = "الأحياء",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 3,
            branches = setOf(CurriculumBranch.SCIENTIFIC_SCIENCE),
            categoryTag = "Core • 60 pts",
            accentColor = SubjectBiologyColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("الدعامة والحركة في الكائنات الحية", "التنسيق الهرموني في الإنسان", "التكاثر في النبات والانسان", "المناعة في الكائنات الحية", "DNA وتخليق البروتين"),
            keyTopicsEn = listOf("Support & Movement", "Hormonal Coordination", "Reproduction & Embryology", "Immunity Systems", "DNA Replication & Protein Synthesis")
        ),
        CurriculumSubject(
            id = "th3_history",
            nameEn = "History",
            nameAr = "التاريخ",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 3,
            branches = setOf(CurriculumBranch.LITERARY),
            categoryTag = "Core • 60 pts",
            accentColor = SubjectHistoryColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("الحملة الفرنسية على مصر والشام", "بناء الدولة الحديثة مع محمد علي", "الثورة العرابية والاحتلال البريطاني", "ثورة ١٩١٩ ومعاهدة ١٩٣٦", "ثورة ٢٣ يوليو وحروب مصر"),
            keyTopicsEn = listOf("French Campaign in Egypt", "Muhammad Ali's Modern State", "Orabi Revolution & British Occupation", "1919 Revolution & 1936 Treaty", "July 1952 Revolution & Modern Egypt")
        ),
        CurriculumSubject(
            id = "th3_geography",
            nameEn = "Political Geography",
            nameAr = "الجغرافيا السياسية",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 3,
            branches = setOf(CurriculumBranch.LITERARY),
            categoryTag = "Core • 60 pts",
            accentColor = SubjectGeographyColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("مدخل لدراسة الجغرافيا السياسية", "الدولة ومقوماتها الطبيعية والبشرية", "الحدود السياسية والمشكلات الاقتصادية", "التكتلات الاقتصادية والأحلاف العسكرية"),
            keyTopicsEn = listOf("Intro to Political Geography", "State Power & Resources", "Political Borders & Geopolitics", "Economic Blocs & Global Alliances")
        ),
        CurriculumSubject(
            id = "th3_statistics",
            nameEn = "Statistics",
            nameAr = "الإحصاء",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 3,
            branches = setOf(CurriculumBranch.LITERARY),
            categoryTag = "Core • 60 pts",
            accentColor = SubjectMathColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("الارتباط الخطي لبيرسون وسبيرمان", "خطوط الانحدار والتنبؤ", "الاحتمال الشرطي والأحداث المستقلة", "المتغير العشوائي والتوزيع الطبيعي"),
            keyTopicsEn = listOf("Pearson & Spearman Correlation", "Linear Regression Lines", "Conditional Probability", "Normal Distribution Curves")
        ),
        CurriculumSubject(
            id = "th3_lang2",
            nameEn = "2nd Language (FR/DE/IT)",
            nameAr = "اللغة الأجنبية الثانية",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 3,
            branches = setOf(
                CurriculumBranch.SCIENTIFIC_SCIENCE,
                CurriculumBranch.SCIENTIFIC_MATH,
                CurriculumBranch.LITERARY
            ),
            categoryTag = "Pass/Fail Mandatory",
            isGradedInTotal = false,
            accentColor = SubjectSocialColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("قواعد اللغة الفرنسية / الألمانية الأساسية", "مواقف الحياة اليومية", "كتابة الإيميل والموضوع"),
            keyTopicsEn = listOf("Core French/German Grammar", "Everyday Communication Situations", "Email & Short Paragraph Writing")
        ),

        // ==================== SECONDARY GRADE 1 & 2 (NEW SYSTEM 2026) ====================
        CurriculumSubject(
            id = "th1_integrated_sci",
            nameEn = "Integrated Sciences",
            nameAr = "العلوم المتكاملة",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 1,
            branches = setOf(
                CurriculumBranch.GENERAL,
                CurriculumBranch.SCIENTIFIC_SCIENCE,
                CurriculumBranch.SCIENTIFIC_MATH,
                CurriculumBranch.LITERARY
            ),
            categoryTag = "New 2026 Integrated",
            accentColor = SubjectBiologyColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("النظام البيئي المائي وخصائص الماء", "الغلاف الجوي والتفاعلات الكيميائية", "الطاقة والاتزان البيئي", "التربة واستدامة الموارد"),
            keyTopicsEn = listOf("Aquatic Ecosystems & Water Chemistry", "Atmosphere & Thermal Physics", "Energy Transfer & Sustainability", "Soil Science & Mineral Cycles")
        ),
        CurriculumSubject(
            id = "th1_math",
            nameEn = "Mathematics (Sec 1)",
            nameAr = "الرياضيات — أولى ثانوي",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 1,
            branches = setOf(
                CurriculumBranch.GENERAL,
                CurriculumBranch.SCIENTIFIC_SCIENCE,
                CurriculumBranch.SCIENTIFIC_MATH,
                CurriculumBranch.LITERARY
            ),
            categoryTag = "Core",
            accentColor = SubjectMathColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("الدوال التربيعية والأعداد المركبة", "تشابه المثلثات ونظرية طاليس", "المثلثات والدائرة المثلثية", "المصفوفات والمتجهات"),
            keyTopicsEn = listOf("Quadratic Functions & Complex Roots", "Triangle Similarity & Thales", "Unit Circle & Trigonometry", "Matrices & 2D Vectors")
        ),
        CurriculumSubject(
            id = "th1_arabic",
            nameEn = "Arabic & Literature (Sec 1)",
            nameAr = "اللغة العربية — أولى ثانوي",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 1,
            branches = setOf(
                CurriculumBranch.GENERAL,
                CurriculumBranch.SCIENTIFIC_SCIENCE,
                CurriculumBranch.SCIENTIFIC_MATH,
                CurriculumBranch.LITERARY
            ),
            categoryTag = "Core",
            accentColor = SubjectArabicColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("الأفعال الناقصة والتامة (كان وأخواتها)", "التشبيه والاستعارة", "الأدب الجاهلي وصدر الإسلام"),
            keyTopicsEn = listOf("Kana & Sisters Syntax", "Simile & Metaphor in Rhetoric", "Pre-Islamic & Early Poetry")
        ),
        CurriculumSubject(
            id = "th1_english",
            nameEn = "English (Sec 1)",
            nameAr = "اللغة الإنجليزية — أولى ثانوي",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 1,
            branches = setOf(
                CurriculumBranch.GENERAL,
                CurriculumBranch.SCIENTIFIC_SCIENCE,
                CurriculumBranch.SCIENTIFIC_MATH,
                CurriculumBranch.LITERARY
            ),
            categoryTag = "Core",
            accentColor = SubjectEnglishColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("الماضي البسيط والمستمر", "Treasure Island القصة", "قواعد المقارنة والتفضيل"),
            keyTopicsEn = listOf("Past Simple vs Past Continuous", "Treasure Island Novel Analysis", "Comparatives & Superlatives")
        ),
        CurriculumSubject(
            id = "th1_philosophy",
            nameEn = "Philosophy & Logic (Sec 1)",
            nameAr = "الفلسفة والمنطق",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 1,
            branches = setOf(
                CurriculumBranch.GENERAL,
                CurriculumBranch.SCIENTIFIC_SCIENCE,
                CurriculumBranch.SCIENTIFIC_MATH,
                CurriculumBranch.LITERARY
            ),
            categoryTag = "Core",
            accentColor = SubjectSocialColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("التفكير الإنساني وأساليبه", "مبادئ التفكير العلمي", "التفكير الناقد والإبداعي"),
            keyTopicsEn = listOf("Human Thinking & Philosophical Methods", "Scientific Reasoning Principles", "Critical & Creative Thinking")
        ),
        CurriculumSubject(
            id = "th2_math",
            nameEn = "Pure & Applied Math (Sec 2)",
            nameAr = "الرياضيات — تانية ثانوي",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 2,
            branches = setOf(CurriculumBranch.SCIENTIFIC_SCIENCE, CurriculumBranch.SCIENTIFIC_MATH, CurriculumBranch.LITERARY),
            categoryTag = "Core",
            accentColor = SubjectMathColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("الدوال الحقيقية واللوغاريتمات", "النهايات والاتصال", "قانون الجيب وجيب التمام", "محصلة القوى والاتزان"),
            keyTopicsEn = listOf("Real Functions & Logarithms", "Limits & Continuity", "Sine & Cosine Laws", "Force Resultants & Equilibrium")
        ),
        CurriculumSubject(
            id = "th2_physics",
            nameEn = "Physics (Sec 2)",
            nameAr = "الفيزياء — تانية ثانوي",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 2,
            branches = setOf(CurriculumBranch.SCIENTIFIC_SCIENCE, CurriculumBranch.SCIENTIFIC_MATH),
            categoryTag = "Scientific",
            accentColor = SubjectPhysicsColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("الحركة الموجية والصوت", "انكسار وانعكاس الضوء والمنشور", "سريان الموائع واللزوجة", "قوانين الغازات والضغط"),
            keyTopicsEn = listOf("Wave Motion & Sound", "Light Refraction & Prisms", "Fluid Dynamics & Viscosity", "Gas Laws & Pressure")
        ),
        CurriculumSubject(
            id = "th2_chemistry",
            nameEn = "Chemistry (Sec 2)",
            nameAr = "الكيمياء — تانية ثانوي",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 2,
            branches = setOf(CurriculumBranch.SCIENTIFIC_SCIENCE, CurriculumBranch.SCIENTIFIC_MATH),
            categoryTag = "Scientific",
            accentColor = SubjectChemistryColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("بنية الذرة وأعداد الكم", "الجدول الدوري الحديث وتدرج الخواص", "الروابط الكيميائية والتهجين", "عناصر الفئة s و p"),
            keyTopicsEn = listOf("Atomic Structure & Quantum Numbers", "Periodic Table Trends", "Chemical Bonding & Hybridization", "s-Block and p-Block Elements")
        ),
        CurriculumSubject(
            id = "th2_biology",
            nameEn = "Biology (Sec 2)",
            nameAr = "الأحياء — تانية ثانوي",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 2,
            branches = setOf(CurriculumBranch.SCIENTIFIC_SCIENCE),
            categoryTag = "Scientific",
            accentColor = SubjectBiologyColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("التغذية الذاتية وغير الذاتية", "النقل في النبات والقلب والدورة الدموية", "التنفس الخلوي", "الإخراج والإحساس"),
            keyTopicsEn = listOf("Autotrophic & Heterotrophic Nutrition", "Plant Transport & Blood Circulation", "Cellular Respiration", "Excretion & Nervous System")
        ),
        CurriculumSubject(
            id = "th2_history_geo",
            nameEn = "History & Geography (Sec 2)",
            nameAr = "التاريخ والجغرافيا — تانية ثانوي",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 2,
            branches = setOf(CurriculumBranch.LITERARY),
            categoryTag = "Literary",
            accentColor = SubjectHistoryColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("الحضارة الإسلامية والفتوحات", "مصر في العصر الأيوبي والمملوكي", "جغرافية التنمية والموارد"),
            keyTopicsEn = listOf("Islamic Civilization & Expansion", "Ayyubid & Mamluk Egypt", "Development & Resource Geography")
        ),
        CurriculumSubject(
            id = "th2_arabic",
            nameEn = "Arabic (Sec 2)",
            nameAr = "اللغة العربية — تانية ثانوي",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 2,
            branches = setOf(CurriculumBranch.SCIENTIFIC_SCIENCE, CurriculumBranch.SCIENTIFIC_MATH, CurriculumBranch.LITERARY),
            categoryTag = "Core",
            accentColor = SubjectArabicColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("إعراب الفعل المضارع ونصبه وجزمه", "المصادر والمحسنات البديعية", "الأدب في العصر العباسي"),
            keyTopicsEn = listOf("Present Verb Moods & Cases", "Verbal Nouns & Rhetoric", "Abbasid Literature")
        ),
        CurriculumSubject(
            id = "th2_english",
            nameEn = "English (Sec 2)",
            nameAr = "اللغة الإنجليزية — تانية ثانوي",
            stage = CurriculumStage.THANAWIYA_2026,
            grade = 2,
            branches = setOf(CurriculumBranch.SCIENTIFIC_SCIENCE, CurriculumBranch.SCIENTIFIC_MATH, CurriculumBranch.LITERARY),
            categoryTag = "Core",
            accentColor = SubjectEnglishColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("الأفعال الناقصة والضرورة", "King Lear مسرحية الملك لير", "الجمل الشرطية If"),
            keyTopicsEn = listOf("Modals of Necessity & Deduction", "King Lear Play Analysis", "Conditionals & Future Forms")
        ),

        // ==================== PREPARATORY STAGE (الإعدادية — GRADES 1, 2, 3) ====================
        CurriculumSubject(
            id = "prep_math",
            nameEn = "Mathematics (Algebra & Geometry)",
            nameAr = "الرياضيات (الجبر والهندسة)",
            stage = CurriculumStage.PREPARATORY,
            grade = 3,
            branches = setOf(CurriculumBranch.GENERAL),
            categoryTag = "Prep Core",
            accentColor = SubjectMathColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("حاصل الضرب الديكارتي والدوال", "الدوال التربيعية ورسمها البياني", "حساب المثلثات للزاوية الحادة", "الهندسة التحليلية: البعد والميل ومعادلة الخط المستقيم", "الدائرة والزوايا المحيطية والمركزية"),
            keyTopicsEn = listOf("Cartesian Product & Relations", "Graphing Quadratic Functions", "Right Triangle Trigonometry", "Analytical Geometry: Distance & Slope", "Circles, Chords & Inscribed Angles")
        ),
        CurriculumSubject(
            id = "prep_science",
            nameEn = "Science",
            nameAr = "العلوم",
            stage = CurriculumStage.PREPARATORY,
            grade = 3,
            branches = setOf(CurriculumBranch.GENERAL),
            categoryTag = "Prep Core",
            accentColor = SubjectBiologyColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("الحركة في اتجاه واحد والسرعة والعجلة", "المرايا الكرية والعدسات المحدبة والمقعرة", "التفاعلات الكيميائية وسرعة التفاعل", "التيار الكهربي والمقاومة وقانون أوم", "الوراثة وقوانين مندل"),
            keyTopicsEn = listOf("Motion, Velocity & Acceleration Graphs", "Spherical Mirrors & Ray Diagrams", "Chemical Reactions & Rates", "Electric Circuits & Ohm's Law", "Mendelian Genetics")
        ),
        CurriculumSubject(
            id = "prep_arabic",
            nameEn = "Arabic Language",
            nameAr = "اللغة العربية",
            stage = CurriculumStage.PREPARATORY,
            grade = 3,
            branches = setOf(CurriculumBranch.GENERAL),
            categoryTag = "Prep Core",
            accentColor = SubjectArabicColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("المنادى وأنواعه", "البدل وأسلوب المدح والذم", "الممنوع من الصرف", "المشتقات: اسم الفاعل والمفعول وصيغ المبالغة"),
            keyTopicsEn = listOf("Vocative (Al-Munada)", "Apposition & Praise/Blame", "Diptotes (Al-Mamnu min Al-Sarf)", "Participles & Derived Nouns")
        ),
        CurriculumSubject(
            id = "prep_english",
            nameEn = "English",
            nameAr = "اللغة الإنجليزية",
            stage = CurriculumStage.PREPARATORY,
            grade = 3,
            branches = setOf(CurriculumBranch.GENERAL),
            categoryTag = "Prep Core",
            accentColor = SubjectEnglishColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("المضارع التام والماضي التام", "حالات If الشرطية", "الكلام المباشر وغير المباشر"),
            keyTopicsEn = listOf("Present & Past Perfect", "If Conditionals (1st & 2nd)", "Reported Speech & Dialogues")
        ),
        CurriculumSubject(
            id = "prep_social",
            nameEn = "Social Studies (History & Geo)",
            nameAr = "الدراسات الاجتماعية",
            stage = CurriculumStage.PREPARATORY,
            grade = 3,
            branches = setOf(CurriculumBranch.GENERAL),
            categoryTag = "Prep Core",
            accentColor = SubjectHistoryColor,
            supportsVisualCanvas = false,
            keyTopicsAr = listOf("قارات العالم: الموقع والتضاريس والمناخ", "مصر تحت الحكم العثماني والحملة الفرنسية", "ثورة ٢٣ يوليو ١٩٥٢ وحرب أكتوبر ١٩٧٣"),
            keyTopicsEn = listOf("World Continents & Climate Regions", "Ottoman Egypt & Muhammad Ali", "Modern Egyptian History & 1973 War")
        ),
        CurriculumSubject(
            id = "prep_ict",
            nameEn = "Computer & ICT",
            nameAr = "الحاسب الآلي وتكنولوجيا المعلومات",
            stage = CurriculumStage.PREPARATORY,
            grade = 3,
            branches = setOf(CurriculumBranch.GENERAL),
            categoryTag = "Prep Lab",
            accentColor = SubjectIctColor,
            supportsVisualCanvas = true,
            keyTopicsAr = listOf("حل المشكلات وخرائط التدفق (Flowcharts)", "أساسيات البرمجة والمتغيرات والتفرع", "الحلقات التكرارية والأمان الرقمي"),
            keyTopicsEn = listOf("Algorithms & Flowcharts", "Variables, Branching & Logic", "Loops & Digital Safety")
        )
    )

    fun subjectsFor(
        stage: CurriculumStage,
        grade: Int,
        branch: CurriculumBranch
    ): List<CurriculumSubject> {
        return when (stage) {
            CurriculumStage.PREPARATORY -> {
                // Adapt grade label & topics seamlessly across Prep 1, 2, and 3
                allSubjects.filter { it.stage == CurriculumStage.PREPARATORY }
                    .map { subject ->
                        if (grade == 3) subject
                        else adaptPrepTopicsForGrade(subject, grade)
                    }
            }
            CurriculumStage.THANAWIYA_2026 -> {
                val gradeSubjects = allSubjects.filter {
                    it.stage == CurriculumStage.THANAWIYA_2026 && it.grade == grade
                }
                if (grade == 1) {
                    gradeSubjects
                } else {
                    gradeSubjects.filter { branch in it.branches }
                }
            }
        }
    }

    private fun adaptPrepTopicsForGrade(subject: CurriculumSubject, grade: Int): CurriculumSubject {
        val (topicsAr, topicsEn) = when (subject.id to grade) {
            "prep_math" to 1 -> listOf(
                "الأعداد النسبية والعمليات عليها",
                "المعادلات والمتباينات الخطية",
                "المفاهيم الهندسية والتطابق",
                "التوازي ونظرية فيثاغورس"
            ) to listOf(
                "Rational Numbers & Ratios",
                "Linear Equations & Inequalities",
                "Triangle Congruence & Angles",
                "Parallel Lines & Pythagoras"
            )
            "prep_math" to 2 -> listOf(
                "الجذر التربيعي والتكعيبي والأعداد الحقيقية",
                "التحليل الجبري والفرق بين مربعين",
                "متوسطات المثلث والمثلث المتساوي الساقين",
                "التشابه ونظرية إقليدس"
            ) to listOf(
                "Real Numbers & Cube Roots",
                "Algebraic Factorization",
                "Triangle Medians & Isosceles Proofs",
                "Similarity & Euclid's Theorem"
            )
            "prep_science" to 1 -> listOf(
                "المادة وتركيب الذرة والتوزيع الإلكتروني",
                "الطاقة وتحولاتها والطاقة الحرارية",
                "تصنيف الكائنات الحية والتكيف"
            ) to listOf(
                "Atomic Structure & Electron Shells",
                "Energy Transformations & Heat",
                "Living Organisms & Adaptation"
            )
            "prep_science" to 2 -> listOf(
                "الجدول الدوري وتصنيف العناصر",
                "الغلاف الجوي وطبقاته",
                "الحركة الاهتزازية والموجية والضوء"
            ) to listOf(
                "Modern Periodic Table Groups",
                "Atmospheric Layers & Ozone",
                "Oscillatory Motion, Sound & Light"
            )
            else -> subject.keyTopicsAr to subject.keyTopicsEn
        }
        return subject.copy(
            grade = grade,
            keyTopicsAr = topicsAr,
            keyTopicsEn = topicsEn
        )
    }
}
