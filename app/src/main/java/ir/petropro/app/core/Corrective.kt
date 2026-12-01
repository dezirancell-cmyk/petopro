package ir.petropro.app.core

/**
 * «حرکات اصلاحی» در وب کتابخانه‌ی جدا نیست؛ یک دسته‌بندی (تب) روی کتابخانه‌ی
 * Exercises Dataset است که بر اساس نام حرکت فیلتر می‌شود (app_py.py:4312).
 * این regex دقیقاً همان CORRECTIVE_NAME_RE سرور است؛ پس فیلتر سمت گوشی
 * (روی کتابخانه‌ی رمز شده‌ی آفلاین) همان حرکاتی را نشان می‌دهد که وب نشان می‌دهد.
 */
object Corrective {
    private val NAME_RE = Regex(
        """\b(stretch\w*|foam roll\w*|roller|mobility|chin tuck|wall angel|pull[- ]?apart|face pull|scapula\w*|shoulder dislocate|shoulder circles?|arm circles?|neck|cat[- ]?cow|cat stretch|camel|bird[- ]?dog|dead bug|glute bridge|hip bridge|bridge|clamshell|thoracic|hip flexor|piriformis|pigeon|child\w* pose|cobra|superman|rotator|external rotation|internal rotation|yoga|lunge with (a )?twist|world.?s greatest|spinal twist|trunk rotation|windmill|inchworm|prone [ytw]|[ytw] raise|downward dog|upward dog|ankle)\b""",
        RegexOption.IGNORE_CASE,
    )

    fun isCorrectiveName(name: String?): Boolean = name != null && NAME_RE.containsMatchIn(name)
}

/**
 * ۱۵ مشکل قامتی وب (POSTURE_PROBLEMS در app_py.py:6254 و PX_PROBLEMS در app_js.js:8164).
 * هر مورد: (id برای سرور، نام فایل تصویر، برچسب فارسی). تصویر:
 * /static/posture-issues/{male|female}/{file}.webp
 */
val POSTURE_PROBLEMS: List<Triple<String, String, String>> = listOf(
    Triple("forward_head", "forward-head", "سر به جلو"),
    Triple("rounded_shoulders", "rounded-shoulders", "شانه‌های گرد"),
    Triple("kyphosis", "kyphosis", "گوژپشتی"),
    Triple("lordosis", "lordosis", "گودی کمر"),
    Triple("flat_back", "flat-back", "پشت صاف"),
    Triple("scoliosis_mild", "scoliosis-mild", "کجی خفیف ستون فقرات"),
    Triple("anterior_pelvic_tilt", "anterior-pelvic-tilt", "چرخش لگن به جلو"),
    Triple("posterior_pelvic_tilt", "posterior-pelvic-tilt", "چرخش لگن به عقب"),
    Triple("shoulder_asymmetry", "shoulder-asymmetry", "نامتقارنی شانه‌ها"),
    Triple("pelvic_asymmetry", "pelvic-asymmetry", "نامتقارنی لگن"),
    Triple("knock_knees", "knock-knees", "زانو ضربدری"),
    Triple("bow_legs", "bow-legs", "پای پرانتزی"),
    Triple("flat_feet", "flat-feet", "کف پای صاف"),
    Triple("weak_core", "weak-core", "ضعف Core"),
    Triple("weak_glutes", "weak-glutes", "ضعف باسن"),
)
