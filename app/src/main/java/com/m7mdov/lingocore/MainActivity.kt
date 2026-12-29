package com.m7mdov.lingocore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.m7mdov.lingocore.ui.AppRoot
import com.m7mdov.lingocore.ui.AppViewModel

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppRoot(vm) }
    }

    override fun onStart() { super.onStart(); vm.onForeground(true) }

    override fun onStop() {
        vm.onForeground(false)
        vm.flushNow()
        super.onStop()
    }
}
