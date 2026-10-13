package cn.yizhuang.app.ui

import cn.yizhuang.app.R
import cn.yizhuang.app.data.Category
import cn.yizhuang.app.data.Gender

val Category.label: Int get() = when (this) {
    Category.TOP -> R.string.category_top
    Category.BOTTOM -> R.string.category_bottom
    Category.DRESS -> R.string.category_dress
    Category.OUTERWEAR -> R.string.category_outerwear
    Category.SHOES -> R.string.category_shoes
    Category.BAG -> R.string.category_bag
    Category.EARRINGS -> R.string.category_earrings
    Category.NECKLACE -> R.string.category_necklace
    Category.RING -> R.string.category_ring
    Category.ACCESSORY -> R.string.category_accessory
    Category.COSMETIC -> R.string.category_cosmetic
    Category.TOOL -> R.string.category_tool
}
val Gender.label: Int get() = when (this) {
    Gender.UNDISCLOSED -> R.string.gender_undisclosed
    Gender.WOMAN -> R.string.gender_woman
    Gender.MAN -> R.string.gender_man
    Gender.OTHER -> R.string.gender_other
}
