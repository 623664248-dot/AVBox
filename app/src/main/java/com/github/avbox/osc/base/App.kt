package com.github.avbox.osc.base

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.StrictMode
import android.os.SystemClock

import com.github.catvod.crawler.JsLoader
import com.github.avbox.osc.BuildConfig
import com.github.avbox.osc.boot.BootGuard
import com.github.avbox.osc.data.AppDataManager
import com.github.avbox.osc.io.FileUtils
import com.github.avbox.osc.music.MusicWarmStart
import com.github.avbox.osc.net.HttpClients
import com.github.avbox.osc.server.ControlManager
import com.github.avbox.osc.util.AppContextHolder
import com.github.avbox.osc.music.MusicCrashLog
import com.github.avbox.osc.util.DefaultConfig
import com.github.avbox.osc.util.ActivityStack
import com.github.avbox.osc.util.AppForeground
import com.github.avbox.osc.util.EpgUtil
import com.github.avbox.osc.util.KVKeys
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.AppLog
import com.github.avbox.osc.util.LanguageManager
import com.github.avbox.osc.util.Probe
import com.github.avbox.osc.util.VodImages
import com.whl.quickjs.android.QuickJSLoader

import me.jessyan.autosize.AutoSizeConfig
import me.jessyan.autosize.unit.Subunits

class App : Application() {

    override fun attachBaseContext(base: Context) {
        Probe.step("kvInit") { KV.init(base) }
        super.attachBaseContext(LanguageManager.wrap(base))
    }

    private var bootLastMs = 0L

    private fun bootMark(step: String) {
        if (!BuildConfig.DEBUG) return
        val now = SystemClock.elapsedRealtime()
        AppLog.i("echo-boot $step dt=" + (now - bootLastMs) + "ms")
        bootLastMs = now
    }

    override fun onCreate() {
        super.onCreate()
        bootLastMs = SystemClock.elapsedRealtime()
        installStrictMode()
        bootMark("installStrictMode")
        instance = this
        AppContextHolder.install(this)
        AppForeground.install(this)
        // v1.36.1 crash evidence for the whole app: MusicCrashLog was
        // only installed from the music player Activity/service, so it
        // never ran on the video/home path, and its trace went to
        // internal filesDir only. Install here so a home-content crash
        // (2026-12-02, 17RIP[py]) leaves a retrievable trace. The
        // "app start" line proves which build wrote the file.
        // Installed BEFORE BootGuard so both handlers chain:
        // BootGuard captures this handler as its `previous`.
        MusicCrashLog.install(this)
        MusicCrashLog.log(
            this,
            "app start " + (DefaultConfig.appVersionName(this)
                .takeIf { !it.isNullOrEmpty() } ?: "?"),
        )
        BootGuard.install()
        // Warm the remembered music source in the background so
        // the music tab opens ready instead of loading on entry.
        MusicWarmStart.warm(this)
        bootMark("bootGuard")
        initParams()
        bootMark("initParams")
        Probe.trace("boot:httpClients") { HttpClients.init() }
        bootMark("httpClients")
        Probe.trace("boot:epgUtil") { EpgUtil.init() }
        bootMark("epgUtil")
        Probe.trace("boot:controlManager") { ControlManager.init(this) }
        bootMark("controlManager")
        Probe.trace("boot:appDataManager") { AppDataManager.init() }
        bootMark("appDataManager")
        Probe.trace("boot:autoSize") {
            AutoSizeConfig.getInstance().setCustomFragment(true).unitsManager
                .setSupportDP(false)
                .setSupportSP(false)
                .setSupportSubunits(Subunits.MM)
        }
        bootMark("autoSize")
        Probe.trace("boot:quickJSLoader") { loadQuickJs() }
        bootMark("quickJSLoader")
        Probe.trace("boot:vodImages") { VodImages.init() }
        bootMark("vodImages")
        Thread({
            FileUtils.ensureNoMediaMarker()
            Probe.trace("boot:cleanPlayerCache") { FileUtils.cleanPlayerCache() }
        }, "exo-cache-boot").start()
        bootMark("onCreateDone")
    }

    private fun loadQuickJs() {
        val previous = StrictMode.allowThreadDiskReads()
        try {
            QuickJSLoader.init()
        } finally {
            StrictMode.setThreadPolicy(previous)
        }
    }

    private fun initParams() {
        KV.put(KVKeys.PLAYER_IS_LIVE, false)
        if (!KV.contains(KVKeys.PLAY_TYPE)) {
            KV.put(KVKeys.PLAY_TYPE, 2)
        } else {
            val playType = KV.get(KVKeys.PLAY_TYPE, 2)
            if (playType == 0 || playType == 1 || (playType > 2 && playType != 13)) {
                KV.put(KVKeys.PLAY_TYPE, 2)
            }
        }
    }

    private fun installStrictMode() {
        if (!BuildConfig.DEBUG) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .penaltyLog()
                .build()
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedSqlLiteObjects()
                .detectLeakedClosableObjects()
                .detectActivityLeaks()
                .detectFileUriExposure()
                .penaltyLog()
                .build()
        )
    }

    override fun onTerminate() {
        super.onTerminate()
        JsLoader.destroy()
    }

    fun getCurrentActivity(): Activity {
        return ActivityStack.getInstance().currentActivity()
    }


    companion object {
        private var instance: App? = null

        var dashData: String? = null

        @JvmStatic
        fun getInstance(): App? {
            return instance
        }
    }
}
