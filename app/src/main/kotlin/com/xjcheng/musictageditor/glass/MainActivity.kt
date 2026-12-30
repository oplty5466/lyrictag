package com.xjcheng.musictageditor.glass

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.xjcheng.musictageditor.glass.data.ErrorLog
import com.xjcheng.musictageditor.glass.data.LinkStore
import com.xjcheng.musictageditor.glass.ui.LyricTagApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LinkStore.init(this)
        LinkStore.prefetchAsync(null)
        ErrorLog.event(this, "应用启动", "v${AppInfo.VERSION_NAME}", true)
        setContent { LyricTagApp(this) }
    }
}
