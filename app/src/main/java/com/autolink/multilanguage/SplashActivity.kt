package com.autolink.multilanguage

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import com.autolink.manual.util.Constants.KEY_PATH
import com.autolink.manual.util.Constants.TAG_DEFAULT
import com.autolink.manual.util.StatusBarUtil
import kotlin.apply
import kotlin.jvm.java
import kotlin.text.isNotEmpty

class SplashActivity : BaseActivity() {

    private val openTime = 300L
    private val exitTime = 600L
    private var path = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        path = intent?.getStringExtra(KEY_PATH)
            ?: intent?.getStringExtra("page")
                    ?: ""

        Log.i(TAG_DEFAULT, "Splash onCreate path = $path, isTaskRoot = $isTaskRoot")

        // 修改点 1：只要不是根 Activity 就设为透明，防止视觉闪烁
        if (!isTaskRoot) {
            Log.i(TAG_DEFAULT, "Not task root, setting transparent theme")
            setTheme(android.R.style.Theme_NoDisplay)
        }

        super.onCreate(savedInstanceState)

// 修改点 2：只要应用已在后台（!isTaskRoot），就直接处理跳转或关闭
        if (!isTaskRoot) {
            if (path.isNotEmpty()) {
                Log.i(TAG_DEFAULT, "Hot start with path, redirecting to Main")
                val mainIntent = Intent(this, MainActivity::class.java)
                mainIntent.putExtra(KEY_PATH, path)
                mainIntent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                startActivity(mainIntent)
            } else {
                Log.i(TAG_DEFAULT, "Hot start by icon, finishing to show previous activity")
            }
            finish()
            overridePendingTransition(0, 0)
            return
        }

        // 冷启动或无 path 参数，正常显示 Splash
        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )

        // 强制在 attach 前透明
        window.apply {
            // 沉浸式
            decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

            // 背景透明
            setBackgroundDrawableResource(R.color.transparent)
        }

        setContentView(R.layout.activity_splash)

        // 再设置导航栏透明
        StatusBarUtil.setNavigationBarImmersive(this, Color.TRANSPARENT, true)

        Log.i(TAG_DEFAULT, "Cold start, showing Splash")
        loadActivity()
    }

    private fun loadActivity(isHotStart: Boolean = false) {
        val delayTime = if (isHotStart) 0L else openTime
        val finishDelay = if (isHotStart) 0L else exitTime

        // 打开 Main
        window.decorView.postDelayed({
            val intent = Intent(this, MainActivity::class.java)
            if (path.isNotEmpty()) {
                intent.putExtra(KEY_PATH, path)
            }

            // 热启动使用 REORDER_TO_FRONT 将已存在的 MainActivity 提到前台
            intent.flags = if (isHotStart) {
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            } else {
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

            startActivity(intent)
        }, delayTime)

        // 关闭 Splash
        window.decorView.postDelayed({
            finish()
        }, finishDelay)
    }

    override fun onNewIntent(intent: Intent?) {
        // 不调用 super.onNewIntent，避免不必要的处理
        setIntent(intent)

        path = intent?.getStringExtra(KEY_PATH)
            ?: intent?.getStringExtra("page")
                    ?: ""

        Log.i(TAG_DEFAULT, "Splash onNewIntent path = $path")

        // 热启动时直接跳转到 MainActivity，不显示 Splash
        val mainIntent = Intent(this, MainActivity::class.java)
        if (path.isNotEmpty()) {
            mainIntent.putExtra(KEY_PATH, path)
        }
        mainIntent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        startActivity(mainIntent)
        // 立即 finish，不显示 logo，添加无动画
        finish()
        overridePendingTransition(0, 0)
    }
}