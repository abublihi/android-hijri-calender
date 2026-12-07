package com.hijricalendar

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModelProvider
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // On a phone on its side the app draws beside the camera cut-out too (in its own background colour)
        // instead of the system leaving a black strip there; the content keeps clear of it.
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        lifecycleScope.launch { Reminders.scheduleNext(applicationContext) }
        setContent {
            val vm: AppViewModel = viewModel()
            CalendarApp(vm)
        }
        handleShared(intent)
    }

    override fun onStop() {
        super.onStop()
        ViewModelProvider(this)[AppViewModel::class.java].flushSync()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShared(intent)
    }

    /** A calendar (.ics) file opened with, or shared to, the app. */
    private fun handleShared(intent: Intent?) {
        if (intent?.action == "com.hijricalendar.OPEN_DAY") {
            intent.data?.lastPathSegment?.toLongOrNull()?.let { ViewModelProvider(this)[AppViewModel::class.java].openDayRequest.value = it }
            intent.action = null
        }
        if (intent?.action == "com.hijricalendar.NEW_EVENT") {
            ViewModelProvider(this)[AppViewModel::class.java].newEventRequest.value++
            intent.action = null
        }
        val uri: Uri? = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND ->
                if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
            else -> null
        }
        if (uri != null) {
            val vm = ViewModelProvider(this)[AppViewModel::class.java]
            vm.readIcs(uri)
            intent?.action = null
        }
    }
}
