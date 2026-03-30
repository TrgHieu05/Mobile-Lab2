package com.example.flappybird

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect

class Bird(resources: Resources, screenHeight: Int) {
    var x = 100f
    var y = screenHeight / 2f
    var velocity = 0f

    // Các hằng số vật lý
    private val gravity = 2.0f
    private val jumpForce = -30f

    val originalBitmap: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.bird)

    // Tính toán kích thước mới (ví dụ: phóng to 1.5 lần)
    val scaleFactor = 1.5f
    val newWidth = (originalBitmap.width * scaleFactor).toInt()
    val newHeight = (originalBitmap.height * scaleFactor).toInt()

    // Tạo bitmap đã được scale
    val bitmap: Bitmap = Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true)

    // Cập nhật lại width/height để va chạm (collision) chính xác theo kích thước mới
    val width = bitmap.width
    val height = bitmap.height

    fun update() {
        velocity += gravity
        y += velocity
    }

    fun jump() {
        velocity = jumpForce
    }

    fun getRect(): Rect {
        return Rect(x.toInt(), y.toInt(), (x + width).toInt(), (y + height).toInt())
    }
}