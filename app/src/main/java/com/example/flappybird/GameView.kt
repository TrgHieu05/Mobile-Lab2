package com.example.flappybird

import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

class GameView(context: Context) : SurfaceView(context), Runnable {
    private val birdPopulation = mutableListOf<Bird>()
    private val totalBirds = 30
    private val deadBirds = mutableListOf<Bird>()
    private var generationCount = 1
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

    private fun resetAI() {
        generationCount = 1 // Đưa số thế hệ về 1
        score = 0           // Reset điểm hiện tại
        deadBirds.clear()   // Xóa danh sách chim chết của thế hệ trước

        // Gọi lại initGame để tạo mới hoàn toàn 30 con chim với bộ não ngẫu nhiên
        initGame()
    }
    private fun evolveNewGeneration() {
        generationCount++

        // 1. Tìm con chim giỏi nhất (Fitness cao nhất)
        val bestBird = deadBirds.maxByOrNull { it.fitness }

        birdPopulation.clear()

        if (bestBird != null) {
            // 2. Giữ lại "nhà vô địch" (Elite) - không đột biến
            val elite = Bird(resources, screenHeight)
            elite.brain = bestBird.brain.copy()
            birdPopulation.add(elite)

            // 3. Tạo ra các con chim còn lại dựa trên gen của con giỏi nhất
            for (i in 1 until totalBirds) {
                val child = Bird(resources, screenHeight)
                child.brain = bestBird.brain.copy()
                child.brain.mutate(0.15f) // Đột biến 10% để thử sai
                birdPopulation.add(child)
            }
        } else {
            // Nếu không có dữ liệu (lỗi), tạo mới hoàn toàn
            initGame()
        }

        // Reset môi trường game
        deadBirds.clear()
        pipes.clear()
        score = 0
    }

    private fun initGame() {
        birdPopulation.clear()
        deadBirds.clear()
        for (i in 0 until totalBirds) {
            birdPopulation.add(Bird(resources, screenHeight))
        }

        pipes.clear()
        // Tạo ống đầu tiên ở vị trí xa hơn: screenWidth + 500f
        pipes.add(Pipe(resources, screenWidth, screenHeight, screenWidth.toFloat() + 500f))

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
        if (pipes.isEmpty()) {
            pipes.add(Pipe(resources, screenWidth, screenHeight))
            return
        }
        // 1. Xác định ống cống mục tiêu (ống gần nhất mà chim chưa vượt qua)
        val targetPipe = pipes.find { it.x + it.width > 100f } ?: return
        if (targetPipe == null) return
        // 2. Duyệt qua danh sách các con chim đang còn sống
        val iterator = birdPopulation.iterator()
        while (iterator.hasNext()) {
            val b = iterator.next()

            // 3. Chuẩn bị dữ liệu đầu vào (Input) cho bộ não AI
            // Các giá trị được chia cho screenHeight/screenWidth để đưa về khoảng [0, 1]
            val inputs = floatArrayOf(
                b.y / screenHeight,                         // Vị trí Y hiện tại của chim
                (targetPipe.x - b.x) / screenWidth,         // Khoảng cách ngang tới ống
                targetPipe.topPipeY / screenHeight,         // Độ cao của ống trên
                (targetPipe.topPipeY + targetPipe.gap) / screenHeight, // Độ cao của ống dưới
                b.velocity / 30f                            // Vận tốc rơi của chim
            )

            // 4. AI quyết định nhảy hay không và cập nhật tọa độ
            b.updateAI(inputs)

            // 5. Kiểm tra va chạm cho từng con chim
            if (Rect.intersects(b.getRect(), targetPipe.getTopRect()) ||
                Rect.intersects(b.getRect(), targetPipe.getBottomRect()) ||
                b.y < 0 || b.y > screenHeight) {
                deadBirds.add(b)
                iterator.remove()
            }
        }
        val referenceBird = birdPopulation.firstOrNull()

        if (referenceBird != null && !targetPipe.isPassed) {
            // Nếu mép trái của ống đã đi qua khỏi tâm của con chim (x + width/2)
            if (targetPipe.x + targetPipe.width < referenceBird.x + Bird.width / 2) {
                score++
                targetPipe.isPassed = true

                // Cập nhật kỷ lục
                if (score > highScore) {
                    highScore = score
                    prefs.edit().putInt("high_score", highScore).apply()
                }

                // Thưởng fitness để AI ham học hơn
                for (b in birdPopulation) {
                    b.fitness += 500
                }
            }
        }
        // 7. Nếu tất cả chim đã chết, thực hiện tiến hóa thế hệ mới
        if (birdPopulation.isEmpty()) {
            evolveNewGeneration()
        }

        if (pipes.isEmpty()) {
            pipes.add(Pipe(resources, screenWidth, screenHeight, screenWidth.toFloat() + 500f))
        } else if (pipes.last().x < screenWidth - 1000) {
            // 1000 là khoảng cách ngang giữa các ống, bạn có thể tăng số này nếu muốn các ống thưa hơn
            pipes.add(Pipe(resources, screenWidth, screenHeight))
        }

        val pipeIterator = pipes.iterator()
        while (pipeIterator.hasNext()) {
            val pipe = pipeIterator.next()
            pipe.update()
            if (pipe.x + pipe.width < 0) pipeIterator.remove()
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
            val canvas = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                holder.lockHardwareCanvas()
            } else {
                holder.lockCanvas()
            }

            canvas.drawBitmap(background, 0f, 0f, paint)

            // VẼ TOÀN BỘ ĐÀN CHIM CÒN SỐNG
            for (b in birdPopulation) {
                canvas.drawBitmap(b.bitmap, b.x, b.y, paint)
            }

            // Vẽ ống cống (Giữ nguyên)
            for (pipe in pipes) {
                canvas.drawBitmap(pipe.bmpTop, pipe.x, pipe.topPipeY - pipe.bmpTop.height, paint)
                canvas.drawBitmap(pipe.bmpBottom, pipe.x, pipe.topPipeY + pipe.gap, paint)
            }

            // 1. Vẽ Score hiện tại (Ở giữa trên cùng)
            textPaint.textSize = 80f
            textPaint.color = Color.WHITE
            canvas.drawText("Score: $score", (screenWidth / 2).toFloat(), 150f, textPaint)

            // 2. Vẽ Best Score (Nhỏ hơn, nằm phía dưới Score một chút)
            textPaint.textSize = 50f
            textPaint.color = Color.YELLOW // Màu vàng cho nổi bật kỷ lục
            canvas.drawText("Best: $highScore", (screenWidth / 2).toFloat(), 220f, textPaint)

            // 3. Vẽ thông số Thế hệ (Góc trái)
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Gen: $generationCount", 50f, 100f, textPaint)
            canvas.drawText("Alive: ${birdPopulation.size}", 50f, 160f, textPaint)

            // Reset lại textAlign về Center để không ảnh hưởng các hàm vẽ khác
            textPaint.textAlign = Paint.Align.CENTER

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