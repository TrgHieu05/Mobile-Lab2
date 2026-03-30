package com.example.flappybird

import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

class GameView(context: Context) : SurfaceView(context), Runnable {
    private var gameThread: Thread? = null
    private var isPlaying = false
    private var isGameOver = false

    private val paint = Paint()
    private val textPaint = Paint()

    private lateinit var background: Bitmap

    private var screenWidth = 0
    private var screenHeight = 0
    private var score = 0
    private var highScore = 0

    private lateinit var bird: Bird
    private val pipes = mutableListOf<Pipe>()
    private val prefs: SharedPreferences = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)

    init {
        // Load kỷ lục từ máy
        highScore = prefs.getInt("high_score", 0)

        // Cấu hình font chữ hiển thị điểm
        textPaint.color = Color.WHITE
        textPaint.textSize = 80f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        textPaint.textAlign = Paint.Align.CENTER

        holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                screenWidth = width
                screenHeight = height

                val originalBg = BitmapFactory.decodeResource(resources, R.drawable.background)
                background = Bitmap.createScaledBitmap(originalBg, screenWidth, screenHeight, true)

                initGame() // Khởi tạo game lần đầu
                isPlaying = true
                gameThread = Thread(this@GameView)
                gameThread?.start()
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {}
            override fun surfaceDestroyed(h: SurfaceHolder) {
                isPlaying = false
                gameThread?.join()
            }
        })
    }

    private fun initGame() {
        bird = Bird(resources, screenHeight)
        pipes.clear()
        score = 0
        isGameOver = false
    }

    override fun run() {
        while (isPlaying) {
            if (!isGameOver) {
                update()
            }
            draw()
            Thread.sleep(16)
        }
    }

    private fun update() {
        bird.update()

        // Cũ: screenWidth - 700
        // Mới: screenWidth - 1000 (Số càng lớn, khoảng cách giữa 2 cột càng dài)
        if (pipes.isEmpty() || pipes.last().x < screenWidth - 1000) {
            pipes.add(Pipe(resources, screenWidth, screenHeight))
        }

        val iterator = pipes.iterator()
        while (iterator.hasNext()) {
            val pipe = iterator.next()
            pipe.update()

            // Kiểm tra va chạm
            if (Rect.intersects(bird.getRect(), pipe.getTopRect()) ||
                Rect.intersects(bird.getRect(), pipe.getBottomRect()) ||
                bird.y < 0 || bird.y > screenHeight) {
                gameOver()
            }

            // Tính điểm: Khi chim vượt qua cạnh phải của ống
            // Dùng một cờ đánh dấu trong Pipe để tránh cộng điểm nhiều lần (ở đây đơn giản hóa bằng tọa độ)
            if (pipe.x + pipe.width < bird.x && pipe.x + pipe.width > bird.x - 15) {
                score++
            }

            if (pipe.x + pipe.width < 0) iterator.remove()
        }
    }

    private fun gameOver() {
        isGameOver = true
        if (score > highScore) {
            highScore = score
            prefs.edit().putInt("high_score", highScore).apply()
        }
    }

    private fun draw() {
        if (holder.surface.isValid) {
            val canvas: Canvas = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                holder.lockHardwareCanvas()
            } else {
                holder.lockCanvas()
            }
            canvas.drawBitmap(background, 0f, 0f, paint)

            // Vẽ chim và ống
            canvas.drawBitmap(bird.bitmap, bird.x, bird.y, paint)
            for (pipe in pipes) {
                canvas.drawBitmap(pipe.bmpTop, pipe.x, pipe.topPipeY - pipe.bmpTop.height, paint)
                canvas.drawBitmap(pipe.bmpBottom, pipe.x, pipe.topPipeY + pipe.gap, paint)
            }

            // Vẽ điểm số hiện tại
            canvas.drawText("Score: $score", (screenWidth / 2).toFloat(), 150f, textPaint)

            // Màn hình Game Over
            if (isGameOver) {
                drawGameOverScreen(canvas)
            }

            holder.unlockCanvasAndPost(canvas)
        }
    }

    private fun drawGameOverScreen(canvas: Canvas) {
        val overlayPaint = Paint()
        overlayPaint.color = Color.parseColor("#AA000000") // Màu đen trong suốt
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), overlayPaint)

        textPaint.textSize = 120f
        canvas.drawText("GAME OVER", (screenWidth / 2).toFloat(), (screenHeight / 2 - 100).toFloat(), textPaint)

        textPaint.textSize = 60f
        canvas.drawText("Best: $highScore", (screenWidth / 2).toFloat(), (screenHeight / 2).toFloat(), textPaint)

        textPaint.color = Color.YELLOW
        canvas.drawText("Tap to Restart", (screenWidth / 2).toFloat(), (screenHeight / 2 + 150).toFloat(), textPaint)
        textPaint.color = Color.WHITE // Reset màu
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (isGameOver) {
                initGame() // Nếu đang thua thì nhấn để chơi lại
            } else {
                bird.jump() // Nếu đang chơi thì nhấn để nhảy
            }
        }
        return true
    }
}