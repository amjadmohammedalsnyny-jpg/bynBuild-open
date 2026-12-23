package com.agon.app.data

import com.agon.app.R

object SampleData {

    val availableModels: List<OpenAiModelOption> = listOf(
        OpenAiModelOption(
            id = "gpt-image-2.5-sunburst",
            titleAr = "GPT Image 2.5 Sunburst",
            subtitleAr = "أعلى دقة والتزام بالتفاصيل المعقدة",
            badgeAr = "الأفضل",
        ),
        OpenAiModelOption(
            id = "gpt-image-2.5-flare",
            titleAr = "GPT Image 2.5 Flare",
            subtitleAr = "سرعة فائقة مثالية للتجربة السريعة",
            badgeAr = "سريع",
        ),
        OpenAiModelOption(
            id = "gpt-image-2",
            titleAr = "GPT Image 2",
            subtitleAr = "نتائج متوازنة واعتمادية عالية",
            badgeAr = "متوازن",
        ),
    )

    val inspirationCategories: List<String> = listOf(
        "الكل",
        "معماري",
        "خيالي",
        "تصوير",
        "ثلاثي الأبعاد",
        "فني",
    )

    val inspirationItems: List<InspirationItem> = listOf(
        InspirationItem(
            id = "insp_future_city",
            titleAr = "مدينة عربية مستقبلية",
            promptAr = "مدينة عربية مستقبلية وقت الغروب الذهبي، شرفات رخامية معلقة، حدائق خضراء ومسابح لا متناهية تعكس أضواء السماء الدافئة، تصوير معماري فائق التفاصيل وضباب جوي هادئ.",
            categoryAr = "معماري",
            style = ArtStyle.ARCHITECTURE,
            size = ImageSize.SQUARE,
            drawableKey = "sample_future_city",
            recommendedModel = "gpt-image-2.5-sunburst",
        ),
        InspirationItem(
            id = "insp_desert_aurora",
            titleAr = "شفق الصحراء الساحر",
            promptAr = "كثبان رملية ليلية تحت هلال مضيء وشفق قطبي باللون الزمردي ينعكس على واحة ماء صغيرة وسط النجوم، لوحة رقمية سينمائية حالمة.",
            categoryAr = "خيالي",
            style = ArtStyle.DIGITAL_ART,
            size = ImageSize.PORTRAIT,
            drawableKey = "sample_desert_aurora",
            recommendedModel = "gpt-image-2.5-sunburst",
        ),
        InspirationItem(
            id = "insp_astro_cat",
            titleAr = "قط رائد فضاء ثلاثي الأبعاد",
            promptAr = "قط لطيف يرتدي بدلة رائد فضاء يطفو بجانب سديم سماوي فيروزي وحلقات ذهبية صغيرة، تصميم ثلاثي الأبعاد بملمس ناعم وإضاءة استوديو دافئة.",
            categoryAr = "ثلاثي الأبعاد",
            style = ArtStyle.THREE_D,
            size = ImageSize.LANDSCAPE,
            drawableKey = "sample_astro_cat",
            recommendedModel = "gpt-image-2.5-flare",
        ),
        InspirationItem(
            id = "insp_studio",
            titleAr = "مرسم دافئ بنور الشمس",
            promptAr = "مرسم فنان بسيط ودافئ تغمره أشعة الشمس الصباحية، مكتب خشبي طبيعي مع مزهرية خزفية بزهور برية وفانوس نحاسي مضيء، تصوير تحريري واقعي.",
            categoryAr = "تصوير",
            style = ArtStyle.PHOTOREALISTIC,
            size = ImageSize.SQUARE,
            drawableKey = "sample_studio",
            recommendedModel = "gpt-image-2.5-sunburst",
        ),
        InspirationItem(
            id = "insp_harbor_oil",
            titleAr = "ميناء القوارب المضيئة",
            promptAr = "لوحة زيتية نابضة بالألوان لميناء ساحلي تقليدي وقت الغسق، قوارب تحمل فوانيس دافئة تنعكس على ماء فيروزي متموج بضربات فرشاة انطباعية غنية.",
            categoryAr = "فني",
            style = ArtStyle.OIL_PAINTING,
            size = ImageSize.SQUARE,
            drawableKey = "sample_harbor_oil",
            recommendedModel = "gpt-image-2.5-sunburst",
        ),
        InspirationItem(
            id = "insp_courtyard",
            titleAr = "فناء الزليج والسكينة",
            promptAr = "فناء معماري هادئ يجمع بين الزليج المغربي الزمردي والحدائق اليابانية، نافورة فسيفساء في الوسط وظلال أغصان الزيتون على الجدران الحجرية الدافئة.",
            categoryAr = "معماري",
            style = ArtStyle.ARABIC_HERITAGE,
            size = ImageSize.LANDSCAPE,
            drawableKey = "sample_courtyard",
            recommendedModel = "gpt-image-2",
        ),
    )

    val initialGallerySamples: List<GeneratedImage> = listOf(
        GeneratedImage(
            id = "sample_1",
            prompt = "مدينة عربية مستقبلية وقت الغروب الذهبي، شرفات رخامية معلقة، حدائق خضراء ومسابح عاكسة.",
            revisedPrompt = "Futuristic Arabian skyline with floating marble terraces, emerald gardens, reflective pools, and golden sunset mist.",
            styleId = ArtStyle.ARCHITECTURE.id,
            model = "gpt-image-2.5-sunburst",
            sizeApiValue = ImageSize.SQUARE.apiValue,
            qualityApiValue = ImageQuality.HIGH.apiValue,
            backgroundApiValue = ImageBackground.OPAQUE.apiValue,
            drawableKey = "sample_future_city",
            createdAtMillis = System.currentTimeMillis() - 1000L * 60 * 45,
            isFavorite = true,
            isDemo = true,
        ),
        GeneratedImage(
            id = "sample_2",
            prompt = "كثبان رملية ليلية تحت هلال مضيء وشفق قطبي باللون الزمردي ينعكس على واحة صغيرة.",
            revisedPrompt = "Nocturnal desert dunes under a luminous crescent moon with emerald aurora reflecting in an oasis pool.",
            styleId = ArtStyle.DIGITAL_ART.id,
            model = "gpt-image-2.5-sunburst",
            sizeApiValue = ImageSize.PORTRAIT.apiValue,
            qualityApiValue = ImageQuality.HIGH.apiValue,
            backgroundApiValue = ImageBackground.OPAQUE.apiValue,
            drawableKey = "sample_desert_aurora",
            createdAtMillis = System.currentTimeMillis() - 1000L * 60 * 180,
            isFavorite = false,
            isDemo = true,
        ),
        GeneratedImage(
            id = "sample_3",
            prompt = "قط رائد فضاء ثلاثي الأبعاد يطفو بجانب سديم فيروزي وحلقات ذهبية صغيرة.",
            styleId = ArtStyle.THREE_D.id,
            model = "gpt-image-2.5-flare",
            sizeApiValue = ImageSize.LANDSCAPE.apiValue,
            qualityApiValue = ImageQuality.MEDIUM.apiValue,
            backgroundApiValue = ImageBackground.OPAQUE.apiValue,
            drawableKey = "sample_astro_cat",
            createdAtMillis = System.currentTimeMillis() - 1000L * 60 * 420,
            isFavorite = true,
            isDemo = true,
        ),
        GeneratedImage(
            id = "sample_4",
            prompt = "فناء معماري يجمع بين الزليج المغربي الزمردي وظلال أشجار الزيتون على جدران حجرية.",
            styleId = ArtStyle.ARABIC_HERITAGE.id,
            model = "gpt-image-2",
            sizeApiValue = ImageSize.LANDSCAPE.apiValue,
            qualityApiValue = ImageQuality.HIGH.apiValue,
            backgroundApiValue = ImageBackground.OPAQUE.apiValue,
            drawableKey = "sample_courtyard",
            createdAtMillis = System.currentTimeMillis() - 1000L * 60 * 960,
            isFavorite = false,
            isDemo = true,
        ),
    )

    val randomCreativePrompts: List<Pair<String, ArtStyle>> = listOf(
        "مكتبة قديمة معلقة بين السحب تضيئها فوانيس كهرمانية وتملؤها الكتب العائمة" to ArtStyle.DIGITAL_ART,
        "كوب قهوة عربية مختصة على طاولة رخامية مع بخار ناعم وأشعة شمس صباحية دافئة" to ArtStyle.PHOTOREALISTIC,
        "سفينة خشبية صغيرة تبحر عبر بحر من النجوم الذهبية في ليلة صافية" to ArtStyle.OIL_PAINTING,
        "مجسم مصغر لقرية ساحلية متوسطية داخل كرة زجاجية شفافة على مكتب خشبي" to ArtStyle.THREE_D,
        "مقهى تراثي في حارة حجرية دافئة مزين بالنباتات الخضراء والفوانيس النحاسية" to ArtStyle.ARABIC_HERITAGE,
        "حديقة نباتية زجاجية ضخمة أثناء تساقط المطر اللطيف وانعكاس الأنوار الدافئة" to ArtStyle.ARCHITECTURE,
        "فراشة بلورية بأجنحة فيروزية تحط على زهرة لوتس وسط ضباب الفجر" to ArtStyle.WATERCOLOR,
        "محطة قطار يابانية هادئة وقت أزهار الكرز في غروب وردي وذهبي" to ArtStyle.ANIME,
    )

    val generatingMessagesAr: List<String> = listOf(
        "جاري تحليل وصفك الفني...",
        "تجهيز الإضاءة وتوزيع الألوان...",
        "رسم التفاصيل الدقيقة للمشهد...",
        "إضافة اللمسات الجمالية النهائية...",
    )

    fun resolveDrawableRes(drawableKey: String?): Int? = when (drawableKey) {
        "sample_future_city" -> R.drawable.sample_future_city
        "sample_desert_aurora" -> R.drawable.sample_desert_aurora
        "sample_studio" -> R.drawable.sample_studio
        "sample_astro_cat" -> R.drawable.sample_astro_cat
        "sample_harbor_oil" -> R.drawable.sample_harbor_oil
        "sample_courtyard" -> R.drawable.sample_courtyard
        else -> null
    }
}
