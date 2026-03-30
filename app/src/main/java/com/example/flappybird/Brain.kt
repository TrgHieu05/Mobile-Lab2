package com.example.flappybird

import kotlin.math.tanh
import java.util.Random

class Brain {
    var weightsInputHidden = Array(4) { FloatArray(6) { (Random().nextFloat() * 2 - 1) } }
    var weightsHiddenOutput = FloatArray(6) { (Random().nextFloat() * 2 - 1) }

    fun predict(inputs: FloatArray): Boolean {
        val hidden = FloatArray(6)
        for (i in 0 until 6) {
            var sum = 0f
            for (j in 0 until 4) {
                sum += inputs[j] * weightsInputHidden[j][i]
            }
            hidden[i] = tanh(sum)
        }

        var outputSum = 0f
        for (i in 0 until 6) {
            outputSum += hidden[i] * weightsHiddenOutput[i]
        }
        return tanh(outputSum) > 0.5f
    }

    // Tạo một bản sao chính xác của bộ não
    fun copy(): Brain {
        val newBrain = Brain()
        for (i in 0 until 4) {
            newBrain.weightsInputHidden[i] = this.weightsInputHidden[i].copyOf()
        }
        newBrain.weightsHiddenOutput = this.weightsHiddenOutput.copyOf()
        return newBrain
    }

    // Gây đột biến ngẫu nhiên để học cái mới
    fun mutate(rate: Float) {
        val rand = java.util.Random()
        for (i in weightsInputHidden.indices) {
            for (j in weightsInputHidden[i].indices) {
                if (rand.nextFloat() < rate) {
                    // Thay vì cộng thêm một lượng nhỏ, thử thay đổi hẳn giá trị
                    weightsInputHidden[i][j] += rand.nextGaussian().toFloat() * 0.2f
                }
            }
        }
        // Đột biến lớp đầu ra
        for (i in 0 until 6) {
            if (rand.nextFloat() < rate) {
                weightsHiddenOutput[i] += rand.nextGaussian().toFloat() * 0.1f
            }
        }
    }
}