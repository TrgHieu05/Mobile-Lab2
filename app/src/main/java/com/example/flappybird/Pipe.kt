package com.example.flappybird

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import java.util.Random

class Pipe(resources: Resources, val screenWidth: Int, val screenHeight: Int, initialX: Float = screenWidth.toFloat()) {

    var x = initialX
    var isPassed = false
    var topPipeY = 0f
    val gap = 550 // Khoảng cách dọc giữa 2 ống

    // 1. Load ảnh gốc
    private val originalTop: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.pipe_top)
    private val originalBottom: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.pipe_bottom)

    // 2. Thiết lập tỷ lệ độ rộng (Ví dụ: 0.7f là giảm đi 30%)
    private val widthScale = 0.7f
    val width = (originalTop.width * widthScale).toInt()

    // 3. Tạo Bitmap mới với độ rộng đã giảm (giữ nguyên chiều cao gốc)
    val bmpTop: Bitmap = Bitmap.createScaledBitmap(originalTop, width, originalTop.height, true)
    val bmpBottom: Bitmap = Bitmap.createScaledBitmap(originalBottom, width, originalBottom.height, true)

    private val minPipeHeight = 200

    init {
        val random = Random()
        val maxPipeHeight = screenHeight - gap - minPipeHeight
        topPipeY = (random.nextInt(maxPipeHeight - minPipeHeight) + minPipeHeight).toFloat()
    }

    fun update() {
        x -= 12f
    }

    // Các hàm Rect sẽ tự động cập nhật theo biến 'width' mới
    fun getTopRect() = Rect(x.toInt(), (topPipeY - bmpTop.height).toInt(), (x + width).toInt(), topPipeY.toInt())
    fun getBottomRect() = Rect(x.toInt(), (topPipeY + gap).toInt(), (x + width).toInt(), screenHeight)
}