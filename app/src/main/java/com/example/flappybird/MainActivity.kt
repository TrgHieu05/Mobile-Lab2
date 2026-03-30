package com.example.flappybird

import android.os.Bundle
import androidx.activity.ComponentActivity // Change this

class MainActivity : ComponentActivity() { // Change this
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(GameView(this))
    }
}