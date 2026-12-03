package ir.petropro.app.core

import kotlin.math.roundToInt

/**
 * چیدمان کارت آیتم سازنده‌ی وب — drawItems در app_js.js:7020 و baSuggest در
 * app_js.js:8589 (.day-items .pex-card در css.css:1486):
 *
 *   <div class="pex-top">            (display:flex، gap 10px)
 *     <span class="item-thumb …">     (عرض ۱۲۶px، نسبت ۱۱۲/۱۳۴)
 *     <div class="item-main">         (flex:1؛ عنوان + نام انگلیسی + .item-fields)
 *       <div class="item-title-row">…</div>
 *       <span class="ex-title-en">…</span>
 *       <div class="item-fields">     (grid دو ستونه، gap 6px: ست/تکرار، وزنه/تایم‌ست)
 *
 * پس تصویر و شبکه‌ی استپرها کنار هم‌اند (تصویر راست، فیلدها چپِ آن)، نه استپرها
 * زیر تصویر. کارتِ سازنده داخل .pex-card-wrap است و zoom:.9 وب (css.css:1736)
 * روی همه‌ی اندازه‌های پیکسلی‌اش اعمال می‌شود — همان قرارداد PexImage در
 * ExerciseCards.kt (۱۱۲×۱۳۴ وب ← ۱۰۱×۱۲۱ dp).
 */

/** عرض تصویر حرکت در کارت سازنده‌ی وب (.pex-card .item-thumb در css.css:1424). */
const val BUILDER_THUMB_WIDTH_PX: Int = 126

/** نسبت تصویر وب (aspect-ratio:112/134 در css.css:1424). */
const val BUILDER_THUMB_ASPECT_W: Int = 112
const val BUILDER_THUMB_ASPECT_H: Int = 134

/** زوم وب روی کارت (.pex-card-wrap در css.css:1736). */
const val BUILDER_WEB_ZOOM: Float = 0.9f

/** عرض تصویر در اندروید: ۱۲۶ × ۰٫۹ = ۱۱۳٫۴ ← ۱۱۳dp. */
fun builderThumbWidthDp(): Int = (BUILDER_THUMB_WIDTH_PX * BUILDER_WEB_ZOOM).roundToInt()

/** ارتفاع تصویر از روی عرض و نسبت وب (۱۱۲/۱۳۴): ۱۱۳dp ← ۱۳۵dp. */
fun builderThumbHeightDp(widthDp: Int): Int =
    (widthDp * BUILDER_THUMB_ASPECT_H.toDouble() / BUILDER_THUMB_ASPECT_W).roundToInt()

/** فاصله‌ی تصویر تا ستون اصلی (.day-items .pex-top، gap 10px در css.css:1487). */
fun builderTopGapDp(): Int = (10 * BUILDER_WEB_ZOOM).roundToInt()

/** فاصله‌ی عمودی داخل ستون اصلی (.day-items .item-main، gap 8px در css.css:1488). */
fun builderMainGapDp(): Int = (8 * BUILDER_WEB_ZOOM).roundToInt()

/** فاصله‌ی استپرها در شبکه‌ی .item-fields (gap 6px در css.css:1447). */
fun builderFieldsGapDp(): Int = (6 * BUILDER_WEB_ZOOM).roundToInt()

/** نشان ویرایش روی تصویر (.item-thumb-edit-badge: ۲۸×۲۶px در css.css:1436). */
fun builderThumbBadgeWidthDp(): Int = (28 * BUILDER_WEB_ZOOM).roundToInt()
fun builderThumbBadgeHeightDp(): Int = (26 * BUILDER_WEB_ZOOM).roundToInt()

/**
 * ترتیب فیلدهای شبکه‌ی .item-fields وب (app_js.js:7053 و app_js.js:8617):
 * ست، تکرار، وزنه، تایم‌ست. گرید در صفحه‌ی RTL وب ستون اول را راست می‌گذارد،
 * پس ردیف اول «ست راست، تکرار چپ» و ردیف دوم «وزنه راست، تایم‌ست چپ» است —
 * در Row راست‌به‌چپِ Compose هم فرزند اول راست است، پس همین ترتیب می‌آید.
 */
fun builderFieldOrder(): List<String> = listOf("sets", "reps", "weight_kg", "set_time_seconds")
