package com.hypatia.kawalees.ui

import com.hypatia.kawalees.data.normAr

/**
 * A small decision-support engine for building a character.
 * Traits are linked to each other (smoker → nervous, hoarse voice…) and some contradict each other
 * (calm ↔ nervous). Picking a trait in any dimension feeds suggestions in all three.
 */
object Traits {
    private val PSY = listOf(
        "طموح", "غيور", "كتوم", "قلق دايماً", "عنيد", "حنون", "متمرد", "خايف من الوحدة", "عنده عقدة ذنب",
        "بيكذب على نفسه", "عصبي", "هادي", "انطوائي", "اجتماعي", "متكبر", "حاسس بالنقص", "طماع", "كريم",
        "شكاك", "ساذج", "مكتئب", "متفائل", "بيحب السيطرة", "جبان", "شجاع", "بيحب الفلوس", "حقود", "مخلص",
        "انتهازي", "عاطفي", "بارد المشاعر", "مندفع", "صبور", "دمه خفيف", "حزين من جواه",
    )
    private val PHY = listOf(
        "في الأربعينات", "شاب في العشرينات", "عجوز", "مشيته تقيلة", "صوته أجش", "صوته عالي", "صوته واطي",
        "لبسه مهندم", "لبسه مبهدل", "دخله محدود", "غني", "بيدخن", "نظرته حادة", "إيده مش ثابتة", "بيعرج",
        "وشه متعب", "تخين", "نحيف", "رياضي", "سعاله مزمن", "بيشرب", "حركته سريعة", "بيتكلم بإيده",
        "عينه بتهرب", "ضهره محني", "بيضحك بصوت عالي",
    )
    private val SOC = listOf(
        "ابن حارة شعبية", "متعلم", "مش متعلم", "موظف حكومة", "تاجر", "أب لأطفال", "أعزب", "متجوز", "مطلق",
        "منعزل", "محبوب في المنطقة", "طبقة متوسطة", "فقير", "من عيلة غنية", "مهاجر", "متدين", "له سلطة",
        "عاطل", "عليه ديون", "الابن الكبير", "صنايعي", "فنان", "أرمل", "مسؤول عن أهله",
    )

    /** Alternative spellings a user might type. */
    private val ALIASES = mapOf(
        "بيدخن" to listOf("مدخن", "سجاير", "سيجارة", "شيشة", "بيشرب سجاير"),
        "عصبي" to listOf("عصبيه", "متعصب", "بيتعصب", "متنرفز", "عنيف"),
        "قلق دايماً" to listOf("قلقان", "قلق", "متوتر", "توتر"),
        "خايف من الوحدة" to listOf("وحيد", "الوحده"),
        "عنده عقدة ذنب" to listOf("ذنب", "تأنيب ضمير", "ضميره"),
        "مكتئب" to listOf("اكتئاب", "مهموم", "يائس"),
        "بيشرب" to listOf("سكير", "خمر", "بيسكر"),
        "بيحب الفلوس" to listOf("مادي", "فلوس"),
        "عليه ديون" to listOf("ديون", "مديون"),
        "له سلطة" to listOf("سلطه", "مدير", "ظابط", "كبير العيله"),
        "ابن حارة شعبية" to listOf("شعبي", "حاره", "ابن بلد"),
        "صوته أجش" to listOf("صوت تخين", "مبحوح"),
        "دمه خفيف" to listOf("بيهزر", "كوميدي", "ابن نكته"),
        "انطوائي" to listOf("خجول", "مكسوف"),
        "مندفع" to listOf("متهور", "اندفاع"),
    )

    private val EDGES = listOf(
        // smoking, nerves, anxiety
        Triple("بيدخن", "عصبي", 3), Triple("بيدخن", "قلق دايماً", 2), Triple("بيدخن", "صوته أجش", 3),
        Triple("بيدخن", "سعاله مزمن", 3), Triple("بيدخن", "إيده مش ثابتة", 1), Triple("بيدخن", "وشه متعب", 1),
        Triple("عصبي", "صوته عالي", 3), Triple("عصبي", "بيتكلم بإيده", 2), Triple("عصبي", "عنيد", 2),
        Triple("عصبي", "حركته سريعة", 2), Triple("عصبي", "نظرته حادة", 2), Triple("عصبي", "مندفع", 3),
        Triple("عصبي", "عليه ديون", 1),
        Triple("قلق دايماً", "إيده مش ثابتة", 3), Triple("قلق دايماً", "عينه بتهرب", 2),
        Triple("قلق دايماً", "خايف من الوحدة", 2), Triple("قلق دايماً", "عليه ديون", 2),
        Triple("قلق دايماً", "نحيف", 1), Triple("قلق دايماً", "شكاك", 2), Triple("قلق دايماً", "مسؤول عن أهله", 2),
        // inner life
        Triple("كتوم", "انطوائي", 3), Triple("كتوم", "صوته واطي", 2), Triple("كتوم", "عنده عقدة ذنب", 2),
        Triple("كتوم", "منعزل", 2), Triple("كتوم", "عينه بتهرب", 1), Triple("كتوم", "حزين من جواه", 2),
        Triple("طموح", "متعلم", 2), Triple("طموح", "حاسس بالنقص", 2), Triple("طموح", "انتهازي", 2),
        Triple("طموح", "ابن حارة شعبية", 2), Triple("طموح", "لبسه مهندم", 2), Triple("طموح", "بيحب الفلوس", 2),
        Triple("غيور", "شكاك", 3), Triple("غيور", "متجوز", 2), Triple("غيور", "حاسس بالنقص", 2),
        Triple("غيور", "حقود", 2), Triple("غيور", "عاطفي", 2),
        Triple("عنيد", "بيحب السيطرة", 2), Triple("عنيد", "متكبر", 2), Triple("عنيد", "الابن الكبير", 1),
        Triple("حنون", "عاطفي", 3), Triple("حنون", "أب لأطفال", 2), Triple("حنون", "كريم", 2),
        Triple("حنون", "صوته واطي", 1), Triple("حنون", "محبوب في المنطقة", 2), Triple("حنون", "صبور", 2),
        Triple("متمرد", "شاب في العشرينات", 2), Triple("متمرد", "لبسه مبهدل", 2), Triple("متمرد", "عاطل", 1),
        Triple("متمرد", "شجاع", 2), Triple("متمرد", "فنان", 2), Triple("متمرد", "مندفع", 2),
        Triple("خايف من الوحدة", "أعزب", 2), Triple("خايف من الوحدة", "مطلق", 3), Triple("خايف من الوحدة", "أرمل", 3),
        Triple("خايف من الوحدة", "عاطفي", 2), Triple("خايف من الوحدة", "عجوز", 2),
        Triple("عنده عقدة ذنب", "مكتئب", 3), Triple("عنده عقدة ذنب", "بيشرب", 2),
        Triple("عنده عقدة ذنب", "وشه متعب", 2), Triple("عنده عقدة ذنب", "متدين", 2),
        Triple("بيكذب على نفسه", "متكبر", 2), Triple("بيكذب على نفسه", "بيشرب", 2), Triple("بيكذب على نفسه", "متفائل", 1),
        Triple("انطوائي", "منعزل", 3), Triple("انطوائي", "صوته واطي", 2), Triple("انطوائي", "فنان", 1),
        Triple("اجتماعي", "محبوب في المنطقة", 3), Triple("اجتماعي", "تاجر", 2), Triple("اجتماعي", "دمه خفيف", 3),
        Triple("اجتماعي", "بيضحك بصوت عالي", 2),
        Triple("متكبر", "غني", 2), Triple("متكبر", "من عيلة غنية", 3), Triple("متكبر", "لبسه مهندم", 2),
        Triple("متكبر", "له سلطة", 2), Triple("متكبر", "حاسس بالنقص", 1),
        Triple("حاسس بالنقص", "فقير", 2), Triple("حاسس بالنقص", "مش متعلم", 2), Triple("حاسس بالنقص", "حقود", 2),
        Triple("حاسس بالنقص", "بيحب السيطرة", 1), Triple("حاسس بالنقص", "عينه بتهرب", 1),
        Triple("طماع", "تاجر", 2), Triple("طماع", "انتهازي", 3), Triple("طماع", "بيحب الفلوس", 3),
        Triple("كريم", "محبوب في المنطقة", 2), Triple("كريم", "غني", 1),
        Triple("شكاك", "بيحب السيطرة", 2), Triple("شكاك", "نظرته حادة", 2), Triple("شكاك", "منعزل", 1),
        Triple("ساذج", "شاب في العشرينات", 1), Triple("ساذج", "مخلص", 2), Triple("ساذج", "دمه خفيف", 1),
        Triple("مكتئب", "وشه متعب", 3), Triple("مكتئب", "مشيته تقيلة", 3), Triple("مكتئب", "بيشرب", 2),
        Triple("مكتئب", "منعزل", 2), Triple("مكتئب", "عاطل", 2), Triple("مكتئب", "مطلق", 2),
        Triple("مكتئب", "ضهره محني", 2), Triple("مكتئب", "حزين من جواه", 3),
        Triple("متفائل", "اجتماعي", 2), Triple("متفائل", "دمه خفيف", 2),
        Triple("بيحب السيطرة", "له سلطة", 3), Triple("بيحب السيطرة", "الابن الكبير", 2), Triple("بيحب السيطرة", "متجوز", 1),
        Triple("جبان", "عينه بتهرب", 3), Triple("جبان", "صوته واطي", 2), Triple("جبان", "انتهازي", 1),
        Triple("شجاع", "نظرته حادة", 2), Triple("شجاع", "مندفع", 1),
        Triple("بيحب الفلوس", "تاجر", 3), Triple("بيحب الفلوس", "عليه ديون", 2), Triple("بيحب الفلوس", "دخله محدود", 2),
        Triple("حقود", "انتهازي", 2), Triple("انتهازي", "له سلطة", 2),
        Triple("عاطفي", "فنان", 2), Triple("بارد المشاعر", "نظرته حادة", 2), Triple("بارد المشاعر", "له سلطة", 1),
        Triple("صبور", "مسؤول عن أهله", 2), Triple("صبور", "صنايعي", 1),
        Triple("دمه خفيف", "بيضحك بصوت عالي", 3), Triple("حزين من جواه", "دمه خفيف", 1),
        // body & age
        Triple("في الأربعينات", "متجوز", 2), Triple("في الأربعينات", "أب لأطفال", 2), Triple("في الأربعينات", "موظف حكومة", 1),
        Triple("عجوز", "مشيته تقيلة", 3), Triple("عجوز", "إيده مش ثابتة", 2), Triple("عجوز", "عنيد", 1),
        Triple("عجوز", "ضهره محني", 3), Triple("عجوز", "أرمل", 2),
        Triple("مشيته تقيلة", "تخين", 2), Triple("مشيته تقيلة", "بيعرج", 2),
        Triple("رياضي", "شاب في العشرينات", 2), Triple("رياضي", "حركته سريعة", 2),
        Triple("بيشرب", "مطلق", 1), Triple("بيشرب", "وشه متعب", 2),
        // money & class
        Triple("دخله محدود", "طبقة متوسطة", 2), Triple("دخله محدود", "موظف حكومة", 3), Triple("دخله محدود", "فقير", 2),
        Triple("دخله محدود", "عليه ديون", 2), Triple("دخله محدود", "مسؤول عن أهله", 2),
        Triple("غني", "من عيلة غنية", 3), Triple("غني", "تاجر", 2), Triple("غني", "لبسه مهندم", 2),
        Triple("فقير", "لبسه مبهدل", 2), Triple("فقير", "ابن حارة شعبية", 2),
        Triple("ابن حارة شعبية", "صنايعي", 2), Triple("ابن حارة شعبية", "بيتكلم بإيده", 2),
        Triple("ابن حارة شعبية", "محبوب في المنطقة", 2), Triple("ابن حارة شعبية", "صوته عالي", 1),
        Triple("مهاجر", "منعزل", 1), Triple("مهاجر", "خايف من الوحدة", 2),
        Triple("متدين", "هادي", 1), Triple("هادي", "صوته واطي", 2), Triple("هادي", "صبور", 3),
        Triple("الابن الكبير", "مسؤول عن أهله", 3),
    )

    private val CONFLICTS = listOf(
        "عصبي" to "هادي", "انطوائي" to "اجتماعي", "طماع" to "كريم", "ساذج" to "شكاك",
        "مكتئب" to "متفائل", "جبان" to "شجاع", "مخلص" to "انتهازي", "عاطفي" to "بارد المشاعر",
        "غني" to "فقير", "غني" to "دخله محدود", "لبسه مهندم" to "لبسه مبهدل", "تخين" to "نحيف",
        "متعلم" to "مش متعلم", "أعزب" to "متجوز", "شاب في العشرينات" to "عجوز", "صوته عالي" to "صوته واطي",
        "مندفع" to "صبور", "عصبي" to "صبور", "متكبر" to "حاسس بالنقص", "رياضي" to "سعاله مزمن",
    )

    private val dimOf: Map<String, String> =
        PSY.associateWith { "psy" } + PHY.associateWith { "phy" } + SOC.associateWith { "soc" }
    private val adj = HashMap<String, MutableMap<String, Int>>()
    private val conflictSet = HashSet<Pair<String, String>>()
    private val byNorm = HashMap<String, String>()

    init {
        for ((a, b, w) in EDGES) {
            adj.getOrPut(a) { mutableMapOf() }.merge(b, w) { x, y -> maxOf(x, y) }
            adj.getOrPut(b) { mutableMapOf() }.merge(a, w) { x, y -> maxOf(x, y) }
        }
        CONFLICTS.forEach { (a, b) -> conflictSet += a to b; conflictSet += b to a }
        dimOf.keys.forEach { byNorm[normAr(it)] = it }
        ALIASES.forEach { (t, al) -> al.forEach { byNorm[normAr(it)] = t } }
    }

    fun base(dim: String): List<String> = when (dim) {
        "psy" -> PSY.take(10)
        "phy" -> PHY.take(10)
        else -> SOC.take(10)
    }

    /** Map whatever the user typed to a known trait, if we can. */
    fun resolve(tag: String): String? {
        val n = normAr(tag)
        byNorm[n]?.let { return it }
        if (n.length < 3) return null
        return byNorm.entries.firstOrNull { (k, _) -> k.length >= 3 && (n.contains(k) || k.contains(n)) }?.value
    }

    data class Sug(val name: String, val score: Int, val because: List<String>)

    /** Suggestions for one dimension, driven by everything already chosen in all three. */
    fun suggest(dim: String, chosen: List<String>): List<Sug> {
        val known = chosen.mapNotNull { t -> resolve(t)?.let { t to it } }
        val have = known.map { it.second }.toSet() + chosen.toSet()
        val score = HashMap<String, Int>()
        val why = HashMap<String, MutableList<String>>()
        for ((tag, tr) in known) {
            adj[tr]?.forEach { (other, w) ->
                if (dimOf[other] == dim && other !in have && known.none { (_, k) -> (k to other) in conflictSet }) {
                    score[other] = (score[other] ?: 0) + w
                    why.getOrPut(other) { mutableListOf() }.let { if (tag !in it) it += tag }
                }
            }
        }
        return score.entries.sortedByDescending { it.value }.take(8)
            .map { Sug(it.key, it.value, why[it.key].orEmpty()) }
    }

    /** Pairs of chosen tags that pull in opposite directions. */
    fun conflicts(chosen: List<String>): List<Pair<String, String>> {
        val known = chosen.mapNotNull { t -> resolve(t)?.let { t to it } }
        val out = mutableListOf<Pair<String, String>>()
        for (i in known.indices) for (j in i + 1 until known.size) {
            if ((known[i].second to known[j].second) in conflictSet) out += known[i].first to known[j].first
        }
        return out
    }
}
