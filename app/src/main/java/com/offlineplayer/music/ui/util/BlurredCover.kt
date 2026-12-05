package com.offlineplayer.music.ui.util

import android.graphics.Bitmap

/**
 * Сильно размытая копия обложки для фона плеера. Вместо дорогого размытия картинка
 * уменьшается до нескольких десятков точек и снова растягивается с сглаживанием:
 * работает на любом Android и почти ничего не стоит. Вызывать в фоне.
 */
fun blurredCover(src: Bitmap): Bitmap {
    val tiny = Bitmap.createScaledBitmap(src, 20, 20, true)
    val soft = Bitmap.createScaledBitmap(tiny, 80, 80, true)
    if (tiny !== src) tiny.recycle()
    return soft
}
