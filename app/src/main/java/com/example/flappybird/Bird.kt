package com.example.flappybird

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect

class Bird(resources: Resources, screenHeight: Int) {
    // 1. Thuộc tính riêng của từng con chim
    var x = 100f
    var y = screenHeight / 2f
    var velocity = 0f
    var brain = Brain()
    var fitness = 0

    // Các hằng số vật lý
    private val gravity = 2.0f
    private val jumpForce = -30f

    private val targetSize = 100f // Kích thước cố định bạn muốn

    val bitmap: Bitmap

    // 2. PHẦN RE-USE BITMAP (Dùng chung bộ nhớ)
    companion object {
        private var sharedBitmap: Bitmap? = null
        var width = 0
        var height = 0

        // Đổi từ 120f sang 120 (Kiểu Int)
        private const val TARGET_SIZE = 100
    }

    init {
        if (sharedBitmap == null) {
            val options = BitmapFactory.Options().apply { inScaled = false }
            val original = BitmapFactory.decodeResource(resources, R.drawable.bird, options)

            // Bây giờ có thể truyền trực tiếp TARGET_SIZE mà không bị lỗi
            sharedBitmap = Bitmap.createScaledBitmap(
                original,
                targetSize.toInt(),
                targetSize.toInt(),
                true
            )

            width = sharedBitmap!!.width
            height = sharedBitmap!!.height

            if (original != sharedBitmap) {
                original.recycle()
            }
        }
        bitmap = sharedBitmap!!
    }

    fun update() {
        velocity += gravity
        y += velocity
    }

    fun jump() {
        velocity = jumpForce
    }

    fun getRect(): Rect {
        // Sử dụng width/height từ companion object để tạo khung va chạm
        return Rect(x.toInt(), y.toInt(), (x + width).toInt(), (y + height).toInt())
    }

    fun updateAI(inputs: FloatArray) {
        if (brain.predict(inputs)) {
            jump()
        }
        update()
        fitness++ // Tăng fitness mỗi frame để AI học cách sống sót
    }
}