package com.example.ui.model

import com.example.R

object DemoRepository {

    val users = listOf(
        UserAccount(
            id = "ADM001",
            name = "राजेश कुमार वर्मा",
            email = "admin@lifeedu.in",
            mobile = "9876543210",
            role = UserRole.ADMIN,
            status = AccountStatus.ACTIVE,
            specialization = "Platform Director",
            joinedDate = "Jan 2026"
        ),
        UserAccount(
            id = "TCH001",
            name = "डॉ. अमित सिन्हा",
            email = "teacher@lifeedu.in",
            mobile = "9835011223",
            role = UserRole.TEACHER,
            status = AccountStatus.ACTIVE,
            specialization = "गणित एवं भौतिकी (Maths & Physics)",
            joinedDate = "Feb 2026",
            assignedBatchIds = listOf("batch_main_morning", "batch_sci_prakash")
        ),
        UserAccount(
            id = "TCH002",
            name = "प्रिया कुमारी",
            email = "priya@lifeedu.in",
            mobile = "9835099887",
            role = UserRole.TEACHER,
            status = AccountStatus.ACTIVE,
            specialization = "रसायन एवं जीव विज्ञान (Chemistry & Bio)",
            joinedDate = "Mar 2026",
            assignedBatchIds = listOf("batch_main_evening", "batch_crash_fast")
        ),
        UserAccount(
            id = "TCH003",
            name = "मनोज प्रसाद",
            email = "manoj@lifeedu.in",
            mobile = "9934011224",
            role = UserRole.TEACHER,
            status = AccountStatus.PENDING_APPROVAL,
            specialization = "सामाजिक विज्ञान एवं हिंदी",
            joinedDate = "Dec 2026",
            assignedBatchIds = emptyList()
        ),
        UserAccount(
            id = "STD001",
            name = "आदित्य कुमार",
            email = "student@lifeedu.in",
            mobile = "9123456780",
            role = UserRole.STUDENT,
            status = AccountStatus.ACTIVE,
            joinedDate = "Apr 2026",
            enrolledBatchIds = listOf("batch_main_morning", "batch_sci_prakash"),
            attendancePercent = 94
        ),
        UserAccount(
            id = "STD002",
            name = "सोनम कुमारी",
            email = "sonam@lifeedu.in",
            mobile = "9123456781",
            role = UserRole.STUDENT,
            status = AccountStatus.ACTIVE,
            joinedDate = "Apr 2026",
            enrolledBatchIds = listOf("batch_main_evening"),
            attendancePercent = 88
        ),
        UserAccount(
            id = "STD003",
            name = "रोहित पासवान",
            email = "rohit@lifeedu.in",
            mobile = "9123456782",
            role = UserRole.STUDENT,
            status = AccountStatus.ACTIVE,
            joinedDate = "May 2026",
            enrolledBatchIds = listOf("batch_crash_fast"),
            attendancePercent = 79
        )
    )

    val courses = listOf(
        Course(
            id = "course_main_10",
            name = "Class 10 Main Course 2027",
            subtitle = "बिहार बोर्ड मैट्रिक संपूर्ण तैयारी • हिंदी माध्यम",
            board = "Bihar Board (BSEB)",
            className = "Class 10",
            stream = "All Subjects",
            imageRes = R.drawable.img_course_maths,
            subjects = listOf("गणित", "विज्ञान", "सामाजिक विज्ञान", "हिंदी", "अंग्रेज़ी", "संस्कृत"),
            assignedTeachers = listOf("डॉ. अमित सिन्हा", "प्रिया कुमारी"),
            totalBatches = 3,
            totalStudents = 1240,
            status = CourseStatus.ACTIVE,
            progressPercent = 68
        ),
        Course(
            id = "course_crash_10",
            name = "Class 10 Crash Course 2027",
            subtitle = "90 दिन में तेज़ रिवीजन एवं मॉडल पेपर प्रैक्टिस",
            board = "Bihar Board (BSEB)",
            className = "Class 10",
            stream = "Revision + Mock",
            imageRes = R.drawable.img_course_social,
            subjects = listOf("गणित", "विज्ञान", "सामाजिक विज्ञान", "हिंदी"),
            assignedTeachers = listOf("प्रिया कुमारी"),
            totalBatches = 2,
            totalStudents = 680,
            status = CourseStatus.ACTIVE,
            progressPercent = 42
        ),
        Course(
            id = "course_sci_found",
            name = "Class 10 Science Special",
            subtitle = "भौतिकी, रसायन और जीव विज्ञान के सूत्र व डायग्राम",
            board = "Bihar Board (BSEB)",
            className = "Class 10",
            stream = "Science Focus",
            imageRes = R.drawable.img_course_science,
            subjects = listOf("भौतिकी", "रसायन विज्ञान", "जीव विज्ञान"),
            assignedTeachers = listOf("डॉ. अमित सिन्हा"),
            totalBatches = 1,
            totalStudents = 415,
            status = CourseStatus.UPCOMING,
            progressPercent = 80
        )
    )

    val batches = listOf(
        Batch(
            id = "batch_main_morning",
            courseId = "course_main_10",
            courseName = "Class 10 Main Course 2027",
            name = "Morning Batch (सवेरा बैच)",
            timing = "06:30 AM – 08:30 AM",
            medium = "Hindi Medium",
            assignedTeacherId = "TCH001",
            assignedTeacherName = "डॉ. अमित सिन्हा",
            totalStudents = 520,
            status = CourseStatus.ACTIVE,
            nextClassTitle = "द्विघात समीकरण — सूत्र विधि",
            nextClassTime = "आज, 06:30 PM (Live)"
        ),
        Batch(
            id = "batch_main_evening",
            courseId = "course_main_10",
            courseName = "Class 10 Main Course 2027",
            name = "Evening Batch (उड़ान बैच)",
            timing = "05:00 PM – 07:00 PM",
            medium = "Hindi Medium",
            assignedTeacherId = "TCH002",
            assignedTeacherName = "प्रिया कुमारी",
            totalStudents = 480,
            status = CourseStatus.ACTIVE,
            nextClassTitle = "अम्ल, क्षारक एवं लवण (pH स्केल)",
            nextClassTime = "आज, 05:00 PM"
        ),
        Batch(
            id = "batch_main_weekend",
            courseId = "course_main_10",
            courseName = "Class 10 Main Course 2027",
            name = "Weekend Doubt Batch",
            timing = "Sat–Sun, 10:00 AM",
            medium = "Hindi / Bilingual",
            assignedTeacherId = "TCH001",
            assignedTeacherName = "डॉ. अमित सिन्हा",
            totalStudents = 240,
            status = CourseStatus.ACTIVE,
            nextClassTitle = "मैट्रिक पिछले वर्ष प्रश्न हल",
            nextClassTime = "शनिवार, 10:00 AM"
        ),
        Batch(
            id = "batch_crash_fast",
            courseId = "course_crash_10",
            courseName = "Class 10 Crash Course 2027",
            name = "Fast Track 450+ Batch",
            timing = "07:30 PM – 09:00 PM",
            medium = "Hindi Medium",
            assignedTeacherId = "TCH002",
            assignedTeacherName = "प्रिया कुमारी",
            totalStudents = 410,
            status = CourseStatus.ACTIVE,
            nextClassTitle = "रासायनिक समीकरण संतुलन ट्रिक",
            nextClassTime = "कल, 07:30 PM"
        ),
        Batch(
            id = "batch_sci_prakash",
            courseId = "course_sci_found",
            courseName = "Class 10 Science Special",
            name = "Prakash Batch (प्रकाश बैच)",
            timing = "04:00 PM – 05:15 PM",
            medium = "Hindi Medium",
            assignedTeacherId = "TCH001",
            assignedTeacherName = "डॉ. अमित सिन्हा",
            totalStudents = 415,
            status = CourseStatus.ACTIVE,
            nextClassTitle = "दर्पण सूत्र एवं आवर्धन के प्रश्न",
            nextClassTime = "आज, 04:00 PM"
        )
    )

    val subjects = listOf(
        SubjectItem(
            "sub_math", "Mathematics", "गणित", "Bihar Board", "Class 10", 15, 10,
            listOf("वास्तविक संख्याएँ", "बहुपद", "दो चर वाले रैखिक समीकरण", "द्विघात समीकरण", "त्रिकोणमिति का परिचय")
        ),
        SubjectItem(
            "sub_sci", "Science", "विज्ञान", "Bihar Board", "Class 10", 16, 11,
            listOf("रासायनिक अभिक्रियाएँ एवं समीकरण", "अम्ल, क्षारक एवं लवण", "जैव प्रक्रम", "प्रकाश-परावर्तन तथा अपवर्तन", "विद्युत")
        ),
        SubjectItem(
            "sub_sst", "Social Science", "सामाजिक विज्ञान", "Bihar Board", "Class 10", 12, 7,
            listOf("यूरोप में राष्ट्रवाद", "भारत में राष्ट्रवाद", "संसाधन एवं विकास", "लोकतंत्र की चुनौतियाँ")
        ),
        SubjectItem(
            "sub_hin", "Hindi", "हिंदी (गोधूलि)", "Bihar Board", "Class 10", 12, 8,
            listOf("श्रम विभाजन और जाति प्रथा", "विष के दाँत", "नाखून क्यों बढ़ते हैं", "व्याकरण एवं निबंध")
        )
    )

    val liveClasses = listOf(
        LiveClassItem(
            id = "live_1",
            courseId = "course_main_10",
            batchId = "batch_main_morning",
            batchName = "Morning Batch (सवेरा बैच)",
            subject = "गणित",
            chapter = "अध्याय 4: द्विघात समीकरण",
            title = "श्रीधराचार्य सूत्र से हल — आसान तरीका",
            teacherName = "डॉ. अमित सिन्हा",
            scheduleTime = "अभी चल रही है",
            durationMin = 60,
            viewersCount = 342,
            status = LiveStatus.LIVE_NOW,
            dvrWindowMin = 30
        ),
        LiveClassItem(
            id = "live_2",
            courseId = "course_sci_found",
            batchId = "batch_sci_prakash",
            batchName = "Prakash Batch (प्रकाश बैच)",
            subject = "विज्ञान (भौतिकी)",
            chapter = "अध्याय 10: प्रकाश-परावर्तन",
            title = "अवतल व उत्तल दर्पण से प्रतिबिम्ब निर्माण",
            teacherName = "डॉ. अमित सिन्हा",
            scheduleTime = "आज, 04:00 PM",
            durationMin = 50,
            viewersCount = 0,
            status = LiveStatus.UPCOMING
        ),
        LiveClassItem(
            id = "live_3",
            courseId = "course_main_10",
            batchId = "batch_main_evening",
            batchName = "Evening Batch (उड़ान बैच)",
            subject = "विज्ञान (रसायन)",
            chapter = "अध्याय 2: अम्ल, क्षारक एवं लवण",
            title = "pH स्केल और दैनिक जीवन में महत्व",
            teacherName = "प्रिया कुमारी",
            scheduleTime = "आज, 05:00 PM",
            durationMin = 60,
            viewersCount = 0,
            status = LiveStatus.UPCOMING
        ),
        LiveClassItem(
            id = "live_4",
            courseId = "course_crash_10",
            batchId = "batch_crash_fast",
            batchName = "Fast Track 450+ Batch",
            subject = "सामाजिक विज्ञान",
            chapter = "इतिहास: यूरोप में राष्ट्रवाद",
            title = "मैट्रिक परीक्षा हेतु महत्वपूर्ण वस्तुनिष्ठ प्रश्न",
            teacherName = "प्रिया कुमारी",
            scheduleTime = "कल, 07:30 PM",
            durationMin = 45,
            viewersCount = 0,
            status = LiveStatus.UPCOMING
        )
    )

    val recordedClasses = listOf(
        RecordedLecture(
            id = "rec_1",
            courseId = "course_main_10",
            batchId = "batch_main_morning",
            subject = "गणित",
            chapter = "अध्याय 1: वास्तविक संख्याएँ",
            title = "यूक्लिड विभाजन प्रमेयिका एवं HCF",
            teacherName = "डॉ. अमित सिन्हा",
            duration = "42:15",
            watchedPercent = 85,
            uploadDate = "18 Dec 2026",
            keyTakeaway = "a = bq + r (जहाँ 0 ≤ r < b) से बड़ी से बड़ी संख्या का HCF आसानी से निकालें।"
        ),
        RecordedLecture(
            id = "rec_2",
            courseId = "course_sci_found",
            batchId = "batch_sci_prakash",
            subject = "विज्ञान (भौतिकी)",
            chapter = "अध्याय 10: प्रकाश",
            title = "परावर्तन के नियम और समतल दर्पण",
            teacherName = "डॉ. अमित सिन्हा",
            duration = "38:40",
            watchedPercent = 55,
            uploadDate = "19 Dec 2026",
            keyTakeaway = "आपतन कोण (∠i) हमेशा परावर्तन कोण (∠r) के बराबर होता है।"
        ),
        RecordedLecture(
            id = "rec_3",
            courseId = "course_main_10",
            batchId = "batch_main_evening",
            subject = "विज्ञान (रसायन)",
            chapter = "अध्याय 1: रासायनिक अभिक्रियाएँ",
            title = "संतुलित रासायनिक समीकरण कैसे लिखें?",
            teacherName = "प्रिया कुमारी",
            duration = "46:10",
            watchedPercent = 30,
            uploadDate = "20 Dec 2026",
            keyTakeaway = "द्रव्यमान संरक्षण के नियम के अनुसार अभिकारक और उत्पाद के परमाणुओं की संख्या समान होनी चाहिए।"
        ),
        RecordedLecture(
            id = "rec_4",
            courseId = "course_main_10",
            batchId = "batch_main_morning",
            subject = "गणित",
            chapter = "अध्याय 8: त्रिकोणमिति",
            title = "त्रिकोणमितीय अनुपात याद करने की आसान ट्रिक",
            teacherName = "डॉ. अमित सिन्हा",
            duration = "51:05",
            watchedPercent = 100,
            uploadDate = "21 Dec 2026",
            keyTakeaway = "लाल/कक्का (LAL/KKA): sinθ = लंब/कर्ण, cosθ = आधार/कर्ण, tanθ = लंब/आधार।"
        )
    )

    val studyMaterials = listOf(
        StudyMaterial(
            id = "mat_1",
            courseId = "course_main_10",
            batchId = "batch_main_morning",
            subject = "गणित",
            chapter = "अध्याय 4: द्विघात समीकरण",
            title = "द्विघात समीकरण — संपूर्ण सूत्र शीट",
            type = MaterialType.FORMULA_SHEET,
            sizeLabel = "1.4 MB PDF",
            uploadedBy = "डॉ. अमित सिन्हा",
            date = "21 Dec 2026",
            pages = 4,
            definitionHighlight = "परिभाषा: ax² + bx + c = 0 (जहाँ a ≠ 0) के रूप के समीकरण को द्विघात समीकरण कहते हैं।",
            formulaHighlight = "विविक्तकर D = b² - 4ac  |  मूल x = (-b ± √D) / 2a",
            isBookmarked = true
        ),
        StudyMaterial(
            id = "mat_2",
            courseId = "course_sci_found",
            batchId = "batch_sci_prakash",
            subject = "विज्ञान (भौतिकी)",
            chapter = "अध्याय 10: प्रकाश-परावर्तन तथा अपवर्तन",
            title = "दर्पण व लेंस के महत्वपूर्ण नियम नोट्स",
            type = MaterialType.NOTES,
            sizeLabel = "2.8 MB PDF",
            uploadedBy = "डॉ. अमित सिन्हा",
            date = "20 Dec 2026",
            pages = 8,
            definitionHighlight = "परिभाषा: जब प्रकाश किसी चिकनी सतह से टकराकर उसी माध्यम में वापस लौट आता है, उसे प्रकाश का परावर्तन कहते हैं।",
            formulaHighlight = "दर्पण सूत्र: 1/f = 1/v + 1/u  |  लेंस सूत्र: 1/f = 1/v - 1/u  |  क्षमता P = 1/f (मी)"
        ),
        StudyMaterial(
            id = "mat_3",
            courseId = "course_main_10",
            batchId = "batch_main_evening",
            subject = "विज्ञान (रसायन)",
            chapter = "अध्याय 1: रासायनिक अभिक्रियाएँ",
            title = "अभिक्रियाओं के प्रकार — AI संक्षिप्त नोट्स",
            type = MaterialType.AI_SUMMARY,
            sizeLabel = "950 KB PDF",
            uploadedBy = "प्रिया कुमारी (Demo AI)",
            date = "19 Dec 2026",
            pages = 3,
            definitionHighlight = "संयोजन: दो पदार्थ मिलकर एक नया पदार्थ बनाते हैं (जैसे: C + O₂ → CO₂)।",
            formulaHighlight = "उदाहरण: Mg + O₂ → 2MgO (संतुलित: 2Mg + O₂ → 2MgO)"
        ),
        StudyMaterial(
            id = "mat_4",
            courseId = "course_main_10",
            batchId = "batch_main_morning",
            subject = "गणित",
            chapter = "अध्याय 8: त्रिकोणमिति",
            title = "Bihar Board पिछले 5 वर्ष के प्रश्न (PYQ)",
            type = MaterialType.PYQ,
            sizeLabel = "4.1 MB PDF",
            uploadedBy = "डॉ. अमित सिन्हा",
            date = "17 Dec 2026",
            pages = 12,
            definitionHighlight = "रिवीजन टिप: sin²θ + cos²θ = 1 से बोर्ड में हर साल 2–3 बहुविकल्पीय प्रश्न पूछे जाते हैं।",
            formulaHighlight = "sin²θ + cos²θ = 1  |  sec²θ - tan²θ = 1  |  cosec²θ - cot²θ = 1"
        )
    )

    val tests = listOf(
        TestQuiz(
            id = "test_1",
            courseId = "course_main_10",
            batchId = "batch_main_morning",
            title = "गणित अध्याय 4: द्विघात समीकरण टेस्ट",
            category = "Chapter Test",
            subject = "गणित",
            chapter = "द्विघात समीकरण",
            durationMin = 15,
            totalMarks = 5,
            negativeMarking = false,
            status = TestStatus.AVAILABLE,
            questions = listOf(
                McqQuestion(
                    "q1",
                    "द्विघात समीकरण ax² + bx + c = 0 के मूल वास्तविक और समान कब होते हैं?",
                    listOf("D > 0", "D = 0", "D < 0", "इनमें से कोई नहीं"),
                    1,
                    "जब विविक्तकर D = b² - 4ac का मान शून्य (0) होता है, तब दोनों मूल वास्तविक और बराबर (-b/2a) होते हैं।",
                    "सूत्र: D = b² - 4ac"
                ),
                McqQuestion(
                    "q2",
                    "समीकरण x² - 9 = 0 के मूल क्या होंगे?",
                    listOf("केवल 3", "केवल -3", "+3 और -3", "0 और 9"),
                    2,
                    "x² = 9 लेने पर x = ±√9 = ±3 प्राप्त होता है।",
                    "याद रखें: वर्ग मूल लेते समय + और - दोनों चिह्न लगाएँ!"
                ),
                McqQuestion(
                    "q3",
                    "निम्नलिखित में से कौन-सा द्विघात समीकरण है?",
                    listOf("x + 1/x = x²", "x² + 5x + 6 = 0", "x³ - x = 0", "√x + 2 = 0"),
                    1,
                    "जिस समीकरण में चर (x) की अधिकतम घात 2 हो, वही द्विघात समीकरण है।",
                    "मानक रूप: ax² + bx + c = 0 (a ≠ 0)"
                ),
                McqQuestion(
                    "q4",
                    "यदि sinθ = 1/2 हो, तो θ का मान (0° से 90° के बीच) क्या होगा?",
                    listOf("0°", "30°", "45°", "60°"),
                    1,
                    "त्रिकोणमितीय सारणी के अनुसार sin 30° = 1/2 होता है।",
                    "याद रखें: sin 30° = 1/2, sin 45° = 1/√2, sin 60° = √3/2"
                ),
                McqQuestion(
                    "q5",
                    "समीकरण 2x² - 4x + 3 = 0 का विविक्तकर (D) कितना होगा?",
                    listOf("-8", "8", "16", "0"),
                    0,
                    "यहाँ a=2, b=-4, c=3। इसलिए D = (-4)² - 4(2)(3) = 16 - 24 = -8।",
                    "D = b² - 4ac"
                )
            )
        ),
        TestQuiz(
            id = "test_2",
            courseId = "course_sci_found",
            batchId = "batch_sci_prakash",
            title = "विज्ञान: प्रकाश-परावर्तन वस्तुनिष्ठ अभ्यास",
            category = "Daily Practice",
            subject = "विज्ञान",
            chapter = "प्रकाश-परावर्तन तथा अपवर्तन",
            durationMin = 10,
            totalMarks = 4,
            negativeMarking = false,
            status = TestStatus.AVAILABLE,
            questions = listOf(
                McqQuestion(
                    "sq1",
                    "प्रकाश के परावर्तन के कितने नियम हैं?",
                    listOf("1", "2", "3", "4"),
                    1,
                    "परावर्तन के 2 मुख्य नियम होते हैं: (1) ∠i = ∠r (2) आपतित किरण, परावर्तित किरण और अभिलंब एक ही तल में होते हैं।",
                    "बिहार बोर्ड का सबसे पसंदीदा 1-अंक प्रश्न!"
                ),
                McqQuestion(
                    "sq2",
                    "समतल दर्पण द्वारा बना प्रतिबिम्ब कैसा होता है?",
                    listOf("वास्तविक और उल्टा", "काल्पनिक और सीधा", "छोटा और वास्तविक", "इनमें से कोई नहीं"),
                    1,
                    "समतल दर्पण (जैसे घर का शीशा) हमेशा काल्पनिक, सीधा और वस्तु के बराबर प्रतिबिम्ब बनाता है।",
                    "उदाहरण: सुबह शीशे में आपका चेहरा सीधा दिखता है!"
                ),
                McqQuestion(
                    "sq3",
                    "लेंस की क्षमता (Power) का S.I. मात्रक क्या है?",
                    listOf("मीटर", "डायोप्टर (D)", "वाट", "जूल"),
                    1,
                    "लेंस की क्षमता P = 1/f (मीटर में) का SI मात्रक डायोप्टर (D) या m⁻¹ होता है।",
                    "सूत्र: P = 1/f"
                ),
                McqQuestion(
                    "sq4",
                    "दाढ़ी बनाने में किस प्रकार के दर्पण का उपयोग होता है?",
                    listOf("उत्तल दर्पण", "अवतल दर्पण", "समतल दर्पण", "कोई नहीं"),
                    1,
                    "अवतल दर्पण पास रखी वस्तु का बड़ा और सीधा प्रतिबिम्ब बनाता है, इसलिए नाई (Barber) इसका उपयोग करते हैं।",
                    "गाड़ी के साइड मिरर में = उत्तल दर्पण!"
                )
            )
        ),
        TestQuiz(
            id = "test_3",
            courseId = "course_main_10",
            batchId = "batch_main_morning",
            title = "मैट्रिक साप्ताहिक मॉडल टेस्ट #08",
            category = "Weekly Test",
            subject = "सभी विषय",
            chapter = "मिश्रित पाठ्यक्रम",
            durationMin = 60,
            totalMarks = 50,
            negativeMarking = false,
            status = TestStatus.COMPLETED,
            lastScore = 44,
            questions = emptyList()
        )
    )

    val assignments = listOf(
        AssignmentItem(
            id = "asg_1",
            courseId = "course_main_10",
            batchId = "batch_main_morning",
            subject = "गणित",
            chapter = "अध्याय 4: द्विघात समीकरण",
            title = "प्रश्नावली 4.2 के 5 हल कॉपी में लिखकर अपलोड करें",
            description = "गुणनखंड विधि से सभी 5 समीकरणों के मूल निकालें और प्रत्येक चरण (step) साफ-साफ लिखें।",
            totalMarks = 20,
            deadline = "24 Dec 2026 • रात 9:00 PM",
            status = AssignmentStatus.PENDING
        ),
        AssignmentItem(
            id = "asg_2",
            courseId = "course_sci_found",
            batchId = "batch_sci_prakash",
            subject = "विज्ञान (भौतिकी)",
            chapter = "अध्याय 10: प्रकाश",
            title = "अवतल दर्पण के 6 किरण आरेख (Ray Diagrams)",
            description = "पेंसिल और स्केल से सभी 6 स्थितियों का नामांकित किरण आरेख बनाएं।",
            totalMarks = 15,
            deadline = "22 Dec 2026",
            status = AssignmentStatus.EVALUATED,
            submittedNote = "6 आरेख और तालिका अपलोड की गई।",
            feedback = "शाबाश आदित्य! आपके किरण आरेख बहुत साफ और सटीक हैं।",
            marksObtained = 14
        ),
        AssignmentItem(
            id = "asg_3",
            courseId = "course_main_10",
            batchId = "batch_main_evening",
            subject = "रसायन विज्ञान",
            chapter = "अध्याय 1: रासायनिक अभिक्रियाएँ",
            title = "10 असंतुलित समीकरण संतुलित करें",
            description = "वर्कशीट PDF में दिए गए सभी 10 समीकरणों को संतुलित करके जमा करें।",
            totalMarks = 10,
            deadline = "26 Dec 2026",
            status = AssignmentStatus.SUBMITTED,
            submittedNote = "हल की फोटो संलग्न है।"
        )
    )

    val doubts = listOf(
        DoubtItem(
            id = "dbt_1",
            courseId = "course_main_10",
            batchId = "batch_main_morning",
            subject = "गणित",
            chapter = "द्विघात समीकरण",
            studentName = "आदित्य कुमार",
            question = "सर, यदि D का मान ऋणात्मक (negative) आए जैसे -8, तो क्या हम आगे हल करेंगे?",
            askedAt = "2 घंटे पहले",
            status = DoubtStatus.ANSWERED,
            teacherReply = "बहुत अच्छा सवाल! जब D < 0 हो तो वास्तविक मूल नहीं होते (No Real Roots), इसलिए कक्षा 10 के स्तर पर यहीं उत्तर लिखकर रुक जाना है।",
            replyBy = "डॉ. अमित सिन्हा"
        ),
        DoubtItem(
            id = "dbt_2",
            courseId = "course_sci_found",
            batchId = "batch_sci_prakash",
            subject = "विज्ञान",
            chapter = "प्रकाश-परावर्तन",
            studentName = "अंजलि कुमारी",
            question = "सर, चिह्न परिपाटी में फोकस दूरी अवतल दर्पण की ऋणात्मक क्यों होती है?",
            askedAt = "4 घंटे पहले",
            status = DoubtStatus.OPEN
        ),
        DoubtItem(
            id = "dbt_3",
            courseId = "course_main_10",
            batchId = "batch_main_evening",
            subject = "रसायन विज्ञान",
            chapter = "अम्ल, क्षारक एवं लवण",
            studentName = "सोनम कुमारी",
            question = "बैंकिंग सोडा और धोने के सोडा का सूत्र आसानी से कैसे याद रखें?",
            askedAt = "कल",
            status = DoubtStatus.RESOLVED,
            teacherReply = "बेकिंग (खाने का) = NaHCO₃ ('H' माने हाइड्रोजन/खाने में हल्का)। धोने का = Na₂CO₃·10H₂O (कपड़े धोने में '10 बाल्टी पानी' समझें)।",
            replyBy = "प्रिया कुमारी"
        )
    )

    val notices = listOf(
        NoticeItem(
            id = "ntc_1",
            title = "मैट्रिक परीक्षा 2027 — नया मॉडल पेपर जारी",
            description = "बिहार बोर्ड ने आधिकारिक मॉडल पेपर पैटर्न साझा किया है। सभी विद्यार्थी सप्ताह के अंत तक Practice सेट पूरा करें।",
            targetAudience = "Entire Platform • Class 10",
            batchId = null,
            priority = NoticePriority.EXAM,
            date = "22 Dec 2026",
            createdBy = "Admin (ADM001)",
            isRead = false
        ),
        NoticeItem(
            id = "ntc_2",
            title = "Morning Batch (सवेरा बैच) समय परिवर्तन सूचना",
            description = "केवल Morning Batch की गणित लाइव क्लास कल सुबह 06:30 AM के बजाय शाम 06:30 PM पर होगी।",
            targetAudience = "Morning Batch (Isolated)",
            batchId = "batch_main_morning",
            priority = NoticePriority.HIGH,
            date = "21 Dec 2026",
            createdBy = "डॉ. अमित सिन्हा",
            isRead = false
        ),
        NoticeItem(
            id = "ntc_3",
            title = "साप्ताहिक टेस्ट पुरस्कार एवं लीडरबोर्ड",
            description = "मॉडल टेस्ट #08 में 90% से अधिक अंक लाने वाले सभी छात्रों को बधाई! ऐसे ही मेहनत करते रहें।",
            targetAudience = "Entire Platform",
            batchId = null,
            priority = NoticePriority.NORMAL,
            date = "19 Dec 2026",
            createdBy = "Admin (ADM001)",
            isRead = true
        )
    )

    val notifications = listOf(
        AppNotification(
            "n1",
            "LIVE NOW — गणित क्लास शुरू हो गई!",
            "डॉ. अमित सिन्हा ने Morning Batch में 'श्रीधराचार्य सूत्र' की लाइव क्लास शुरू की है।",
            NotificationCategory.LIVE,
            "अभी",
            NavDestination.LiveClasses,
            batchId = "batch_main_morning",
            isRead = false
        ),
        AppNotification(
            "n2",
            "नए सूत्र नोट्स PDF अपलोड हुए",
            "द्विघात समीकरण — संपूर्ण सूत्र शीट (4 पेज) आपके बैच में जोड़ी गई है।",
            NotificationCategory.MATERIAL,
            "1 घंटा पहले",
            NavDestination.NotesPdfs,
            batchId = "batch_main_morning",
            isRead = false
        ),
        AppNotification(
            "n3",
            "डाउट का उत्तर मिल गया!",
            "डॉ. अमित सिन्हा ने आपके द्विघात समीकरण के सवाल का जवाब दिया।",
            NotificationCategory.DOUBT,
            "2 घंटे पहले",
            NavDestination.Doubts,
            batchId = "batch_main_morning",
            isRead = false
        ),
        AppNotification(
            "n4",
            "असाइनमेंट मूल्यांकन पूरा",
            "अवतल दर्पण किरण आरेख में आपको 14/15 अंक मिले। बहुत बढ़िया!",
            NotificationCategory.ASSIGNMENT,
            "कल",
            NavDestination.Assignments,
            batchId = "batch_sci_prakash",
            isRead = true
        ),
        AppNotification(
            "n5",
            "नया टेस्ट उपलब्ध है",
            "गणित अध्याय 4: द्विघात समीकरण टेस्ट शुरू करने के लिए तैयार है।",
            NotificationCategory.TEST,
            "कल",
            NavDestination.Tests,
            batchId = "batch_main_morning",
            isRead = true
        )
    )

    val calendarEvents = listOf(
        CalendarEvent("ev1", "22 Dec", "गणित Live Class (द्विघात समीकरण)", "Morning Batch • डॉ. अमित सिन्हा", "06:30 PM", NotificationCategory.LIVE),
        CalendarEvent("ev2", "22 Dec", "भौतिकी Live Class (दर्पण सूत्र)", "Prakash Batch • डॉ. अमित सिन्हा", "04:00 PM", NotificationCategory.LIVE),
        CalendarEvent("ev3", "24 Dec", "असाइनमेंट जमा करने की अंतिम तिथि", "प्रश्नावली 4.2 — गणित", "09:00 PM", NotificationCategory.ASSIGNMENT),
        CalendarEvent("ev4", "27 Dec", "साप्ताहिक बोर्ड मॉडल टेस्ट #09", "Class 10 Main Course", "10:00 AM", NotificationCategory.TEST),
        CalendarEvent("ev5", "28 Dec", "नया अध्याय नोट्स प्रकाशन", "त्रिकोणमिति अनुप्रयोग (ऊँचाई व दूरी)", "08:00 AM", NotificationCategory.MATERIAL)
    )

    val mediaAssets = listOf(
        MediaAsset("med_1", "quadratic_formula_sheet.pdf", "PDF", "1.4 MB", "Class 10 Main Course", "Morning Batch", "डॉ. अमित सिन्हा", "Ready", "21 Dec 2026"),
        MediaAsset("med_2", "euclid_division_lecture.mp4", "MP4", "248 MB", "Class 10 Main Course", "Morning Batch", "डॉ. अमित सिन्हा", "Processed", "18 Dec 2026"),
        MediaAsset("med_3", "mirror_ray_diagrams.pdf", "PDF", "2.8 MB", "Class 10 Science Special", "Prakash Batch", "डॉ. अमित सिन्हा", "Ready", "20 Dec 2026"),
        MediaAsset("med_4", "chemical_reactions_ai_notes.pdf", "PDF", "950 KB", "Class 10 Main Course", "Evening Batch", "प्रिया कुमारी", "Demo AI", "19 Dec 2026")
    )

    val integrations = listOf(
        IntegrationStatus("Authentication & RBAC", "Server-side role verification & accounts", false, "Demo Mode (Part 2)"),
        IntegrationStatus("Database & Storage", "Persistent Courses, Batches & File Access", false, "Local Demo Data"),
        IntegrationStatus("Live Streaming (HLS / WebRTC)", "Low-latency Live Studio & DVR window", false, "UI Preview Only"),
        IntegrationStatus("AI Video Analysis (Gemini)", "Transcripts, summaries & MCQ generation", false, "Integration Pending"),
        IntegrationStatus("Push Notifications", "Real-time batch alerts & reminders", false, "In-App Demo Only")
    )
}
