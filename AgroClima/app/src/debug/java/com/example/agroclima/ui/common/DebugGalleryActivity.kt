package com.example.agroclima.ui.common

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.agroclima.R

class DebugGalleryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.gallery_title)
        setContentView(R.layout.activity_debug_gallery)
    }
}
