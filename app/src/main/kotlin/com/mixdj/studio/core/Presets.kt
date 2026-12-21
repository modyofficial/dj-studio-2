package com.mixdj.studio.core

import kotlin.math.abs

object Presets {
    val EQ_LABELS = listOf("31", "63", "125", "250", "500", "1K", "2K", "4K", "8K", "16K")

    val EQ_PROFILES: Map<String, List<Float>> = linkedMapOf(
        "Flat" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Bass" to listOf(6f, 5.5f, 4f, 1.5f, 0f, 0f, 0f, 1f, 1.5f, 1f),
        "Club V" to listOf(5f, 4f, 1.5f, -1f, -2f, -1f, 1.5f, 3.5f, 4.5f, 4f),
        "Vocal" to listOf(-2f, -1.5f, -1f, 0.5f, 2.5f, 4f, 3.5f, 2f, 0.5f, 0f),
        "Dark" to listOf(3.5f, 3f, 2f, 1f, 0f, -1f, -2.5f, -4f, -5.5f, -6.5f),
        "Bright" to listOf(-1f, -1f, 0f, 0f, 0.5f, 1.5f, 2.5f, 4f, 5f, 5.5f),
    )

    val BUILT_IN: List<StudioPreset> = listOf(
        StudioPreset(
            id = "slowed_reverb",
            nameEn = "Slowed + Reverb",
            nameAr = "سلو + ريفيرب",
            tag = "CLASSIC",
            descriptionEn = "Iconic 0.85x tape slowdown with wide lush hall.",
            descriptionAr = "تبطيء 0.85× كلاسيكي مع صدى قاعة واسع ومتزن.",
            params = ProFxParams(rate = 0.85, room = 0.82f, damping = 0.50f, wet = 0.36f, preDelayMs = 24f, bassDb = 1.5, stereoWidth = 1.15f, compAmount = 0.2f),
        ),
        StudioPreset(
            id = "8d_audio",
            nameEn = "8D Spatial Orbit",
            nameAr = "صوت 8D محيطي",
            tag = "8D",
            descriptionEn = "Smooth binaural-feel rotation with deep stereo air.",
            descriptionAr = "دوران صوتي 8D ناعم حول الرأس مع عمق ستيريو واسع (يفضل سماعات الأذن).",
            params = ProFxParams(rate = 0.90, room = 0.84f, damping = 0.45f, wet = 0.34f, preDelayMs = 28f, stereoWidth = 1.35f, spatial8dAmount = 0.95f, spatial8dSpeedHz = 0.13f, compAmount = 0.25f),
        ),
        StudioPreset(
            id = "8d_slowed",
            nameEn = "8D Slowed Dream",
            nameAr = "8D + سلو عميق",
            tag = "SIGNATURE",
            descriptionEn = "Deep slowed groove orbiting in a cavernous reverb.",
            descriptionAr = "مزيج سلو + ريفيرب مع حركة 8D بطيئة وغامضة.",
            params = ProFxParams(rate = 0.82, room = 0.90f, damping = 0.42f, wet = 0.46f, preDelayMs = 36f, bassDb = 2.0, trebleDb = -1.0, stereoWidth = 1.45f, spatial8dAmount = 0.90f, spatial8dSpeedHz = 0.10f, compAmount = 0.25f),
        ),
        StudioPreset(
            id = "egyptian_trap",
            nameEn = "Alexandria Trap",
            nameAr = "تراب مصري + بيز",
            tag = "BASS",
            descriptionEn = "Heavy sub-bass punch, tape grit, tight room echo.",
            descriptionAr = "بيز عميق وتفاصيل حادة مع دفء تناظري (مناسب للراب المصري والمهرجانات).",
            params = ProFxParams(rate = 0.92, room = 0.65f, damping = 0.55f, wet = 0.20f, preDelayMs = 15f, bassDb = 3.5, trebleDb = 1.5, eqBands = listOf(4f, 4.5f, 2f, -1f, -1f, 0f, 1.5f, 2.5f, 2f, 1f), drive = 0.28f, stereoWidth = 1.2f, compAmount = 0.50f),
        ),
        StudioPreset(
            id = "night_drive",
            nameEn = "Night Drive",
            nameAr = "سواقة ليلية",
            tag = "DARK",
            descriptionEn = "Atmospheric late-night cruise with dark highs & echo.",
            descriptionAr = "أجواء ليلية مظلمة مع ديلاي خفيف ولمسة عزل للترددات العالية.",
            params = ProFxParams(rate = 0.86, room = 0.88f, damping = 0.68f, wet = 0.38f, preDelayMs = 32f, bassDb = 2.5, trebleDb = -2.2, delayMs = 340f, delayFeedback = 0.32f, delayWet = 0.18f, drive = 0.18f, stereoWidth = 1.25f, compAmount = 0.3f),
        ),
        StudioPreset(
            id = "deep_slowed",
            nameEn = "Deep Slowed",
            nameAr = "تبطيء عميق",
            tag = "DEEP",
            descriptionEn = "Low pitch 0.78x with warm sub boost & dark space.",
            descriptionAr = "انخفاض عميق في الطبقة 0.78× مع مساحة دافئة وبيز معزز.",
            params = ProFxParams(rate = 0.78, room = 0.90f, damping = 0.60f, wet = 0.44f, preDelayMs = 35f, bassDb = 3.0, trebleDb = -1.5, compAmount = 0.25f),
        ),
        StudioPreset(
            id = "ultra_slowed",
            nameEn = "Ultra Slowed",
            nameAr = "ألترا سلو",
            tag = "HEAVY",
            descriptionEn = "Extreme 0.72x dark hypnotic vibe.",
            descriptionAr = "تبطيء فائق 0.72× لإحساس درامي ثقيل.",
            params = ProFxParams(rate = 0.72, room = 0.92f, damping = 0.65f, wet = 0.48f, preDelayMs = 45f, bassDb = 3.5, trebleDb = -2.5, drive = 0.15f, compAmount = 0.3f),
        ),
        StudioPreset(
            id = "phonk",
            nameEn = "Phonk Drift",
            nameAr = "فونك دريفت",
            tag = "HARD",
            descriptionEn = "Punchy tape saturation, tight low end, crisp drive.",
            descriptionAr = "إشباع شريط تناظري قوي مع ضغط وبيز للـ Phonk.",
            params = ProFxParams(rate = 0.88, room = 0.70f, damping = 0.55f, wet = 0.24f, preDelayMs = 15f, bassDb = 4.0, trebleDb = 2.0, drive = 0.45f, compAmount = 0.60f, stereoWidth = 1.2f),
        ),
        StudioPreset(
            id = "speed_up",
            nameEn = "Speed Up",
            nameAr = "تسريع 1.18×",
            tag = "FAST",
            descriptionEn = "Energetic TikTok/Reels tempo lift with clean snap.",
            descriptionAr = "إيقاع سريع ومشرق مثالي للريلز والتيك توك.",
            params = ProFxParams(rate = 1.18, room = 0.55f, damping = 0.50f, wet = 0.14f, preDelayMs = 12f, bassDb = 0.5, trebleDb = 1.8, compAmount = 0.35f),
        ),
        StudioPreset(
            id = "nightcore",
            nameEn = "Nightcore",
            nameAr = "نايت كور 1.26×",
            tag = "HYPER",
            descriptionEn = "Bright high-energy 1.26x lift with sparkly top end.",
            descriptionAr = "تسريع عالي 1.26× مع إضاءة عالية للترددات الحادة.",
            params = ProFxParams(rate = 1.26, room = 0.60f, damping = 0.45f, wet = 0.16f, preDelayMs = 10f, trebleDb = 2.5, stereoWidth = 1.15f, compAmount = 0.4f),
        ),
        StudioPreset(
            id = "echo_hall",
            nameEn = "Ping-Pong Echo",
            nameAr = "صدى بينج بونج",
            tag = "DELAY",
            descriptionEn = "Stereo bouncing echoes layered over soft reverb.",
            descriptionAr = "ترددات صدى متبادلة بين السماعتين مع ريفيرب ناعم.",
            params = ProFxParams(rate = 0.88, room = 0.80f, damping = 0.52f, wet = 0.28f, preDelayMs = 20f, delayMs = 375f, delayFeedback = 0.48f, delayWet = 0.38f, stereoWidth = 1.3f),
        ),
        StudioPreset(
            id = "vinyl_lofi",
            nameEn = "Vintage Lo-Fi",
            nameAr = "لو-فاي دافئ",
            tag = "TAPE",
            descriptionEn = "Mellow low-pass warmth with cozy analog drive.",
            descriptionAr = "دفء كلاسيكي بفلتر خفيف وإشباع شريط كاسيت.",
            params = ProFxParams(rate = 0.89, room = 0.72f, damping = 0.78f, wet = 0.26f, preDelayMs = 18f, filterKnob = -0.32f, bassDb = 2.0, trebleDb = -3.0, drive = 0.30f, stereoWidth = 0.90f),
        ),
        StudioPreset(
            id = "dreamy",
            nameEn = "Dreamy Reverb",
            nameAr = "حالم / عائم",
            tag = "SPACE",
            descriptionEn = "Lush cathedral wash for ambient & nocturnal R&B.",
            descriptionAr = "مساحة ريفيرب واسعة وساحرة لموسيقى R&B والهادئ.",
            params = ProFxParams(rate = 0.84, room = 0.95f, damping = 0.35f, wet = 0.54f, preDelayMs = 42f, trebleDb = 0.8, stereoWidth = 1.45f),
        ),
        StudioPreset(
            id = "cinematic",
            nameEn = "Cinematic Dark",
            nameAr = "سينمائي",
            tag = "SCORE",
            descriptionEn = "Widescreen orchestral space with controlled sub punch.",
            descriptionAr = "طابع سينمائي عريض مع ضغط احترافي وعمق درامي.",
            params = ProFxParams(rate = 0.80, room = 0.94f, damping = 0.45f, wet = 0.46f, preDelayMs = 50f, bassDb = 2.5, trebleDb = 0.5, stereoWidth = 1.50f, compAmount = 0.45f),
        ),
        StudioPreset(
            id = "vocal_focus",
            nameEn = "Vocal Focus",
            nameAr = "تركيز الصوت البشري",
            tag = "VOCAL",
            descriptionEn = "Carves muddy lows so vocals cut crystal clear.",
            descriptionAr = "إبراز الغناء وتقليل الضجيج السفلي مع ريفيرب خفيف.",
            params = ProFxParams(rate = 1.00, room = 0.65f, damping = 0.55f, wet = 0.16f, preDelayMs = 30f, eqBands = EQ_PROFILES["Vocal"]!!, compAmount = 0.35f),
        ),
        StudioPreset(
            id = "clean_master",
            nameEn = "Clean Master",
            nameAr = "ماستر نقي",
            tag = "MASTER",
            descriptionEn = "Original speed, glue compression & crisp stereo polish.",
            descriptionAr = "سرعة أصلية مع موازنة وضغط استوديو وتوسيع خفيف.",
            params = ProFxParams(rate = 1.00, room = 0.50f, damping = 0.60f, wet = 0.08f, preDelayMs = 15f, stereoWidth = 1.12f, compAmount = 0.32f, drive = 0.08f),
        ),
    )

    fun blendWithOriginal(target: ProFxParams, intensity: Float): ProFxParams {
        val k = intensity.coerceIn(0f, 1f)
        return ProFxParams(
            rate = 1.0 + (target.rate - 1.0) * k,
            room = target.room,
            damping = target.damping,
            wet = target.wet * k,
            preDelayMs = target.preDelayMs,
            bassDb = target.bassDb * k,
            trebleDb = target.trebleDb * k,
            filterKnob = target.filterKnob * k,
            eqBands = target.eqBands.map { it * k },
            delayMs = target.delayMs,
            delayFeedback = target.delayFeedback,
            delayWet = target.delayWet * k,
            stereoWidth = 1f + (target.stereoWidth - 1f) * k,
            spatial8dAmount = target.spatial8dAmount * k,
            spatial8dSpeedHz = target.spatial8dSpeedHz,
            drive = target.drive * k,
            compAmount = target.compAmount * k,
            loudnessMatch = target.loudnessMatch,
        )
    }

    fun recommendFor(p: TrackAnalysis): StudioPreset {
        return when {
            p.bpm >= 145 -> find("deep_slowed")
            p.bpm in 120.0..144.9 && p.bassRatio > 0.35 -> find("egyptian_trap")
            p.bpm in 115.0..144.9 -> find("night_drive")
            p.bpm in 1.0..92.0 && p.brightRatio > 0.14 -> find("dreamy")
            p.keyMinor && p.bassRatio > 0.32 -> find("phonk")
            p.keyMinor -> find("8d_slowed")
            abs(p.bpm - 105.0) < 15 -> find("slowed_reverb")
            else -> find("slowed_reverb")
        }
    }

    fun find(id: String): StudioPreset = BUILT_IN.firstOrNull { it.id == id } ?: BUILT_IN.first()
}
