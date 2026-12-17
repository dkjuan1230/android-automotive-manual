package com.autolink.manual.util

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowInsetsControllerCompat
import com.autolink.multilanguage.R

object StatusBarUtil {

    /**
     * 设置状态栏背景色 + 自动适配字体颜色（原有方法，保留）
     *
     * @param activity Activity
     * @param color 状态栏背景色
     */
    @JvmStatic
    fun setColor(activity: Activity, @ColorInt color: Int) {
        val window = activity.window

        // 1️⃣ 必须先清理这些 flag（Android 11 的坑）
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

        // 2️⃣ 取消 layoutFullscreen，否则 Android 11 会吞掉颜色
        val decorView = window.decorView
        var ui = decorView.systemUiVisibility
        ui = ui and View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN.inv()
        decorView.systemUiVisibility = ui

        // 3️⃣ 设置颜色
        window.statusBarColor = color

        // 4️⃣ 自动切换字体颜色
        val light = isLightColor(color)
        setStatusBarTextColor(window, decorView, light)
    }

    /**
     * 设置沉浸式状态栏（状态栏透明，页面背景延伸至状态栏，保留状态栏交互）
     * @param activity Activity
     * @param lightText 是否显示浅色状态栏文字（true=黑色文字，false=白色文字）
     */
    @JvmStatic
    fun setTransparent(activity: Activity, lightText: Boolean = true) {
        val window = activity.window
        val decorView = window.decorView

        // 1️⃣ 基础配置：透明状态栏 + 允许布局延伸到状态栏
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = Color.TRANSPARENT // 状态栏透明

        // 2️⃣ 开启布局全屏（让页面背景从屏幕顶端绘制）
        var ui = decorView.systemUiVisibility
        ui = ui or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        decorView.systemUiVisibility = ui

        // 3️⃣ 设置状态栏文字颜色
        setStatusBarTextColor(window, decorView, lightText)
    }

    /**
     * 根据主题自动设置（推荐）（原有方法，保留）
     */
    @JvmStatic
    fun setColorByTheme(activity: Activity) {
        // 直接用主题背景色（夜间模式自动切换）
        val color = activity.getColor(R.color.color_front_seekbar)
        setColor(activity, color)
    }

    /**
     * 统一设置状态栏文字颜色（抽离公共逻辑）
     */
    private fun setStatusBarTextColor(window: android.view.Window, decorView: View, light: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsControllerCompat(window, decorView)
                .isAppearanceLightStatusBars = light
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            decorView.systemUiVisibility = if (light) {
                decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            } else {
                decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
            }
        }
    }

    /**
     * 判断是否亮色（决定字体颜色）（原有方法，保留）
     */
    private fun isLightColor(@ColorInt color: Int): Boolean {
        return ColorUtils.calculateLuminance(color) > 0.5
    }
    /**
     * 设置沉浸式导航栏（导航栏透明 / 可隐藏，页面延伸到底部）
     *
     * @param activity Activity
     * @param hide 是否隐藏导航栏（车机一般传 true）
     */
    @SuppressLint("WrongConstant")
    @JvmStatic
    fun setNavigationTransparent(activity: Activity, hide: Boolean = true) {
        val window = activity.window
        val decorView = window.decorView

        // 1️⃣ 允许内容延伸到导航栏区域
        var ui = decorView.systemUiVisibility
        ui = ui or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        decorView.systemUiVisibility = ui

        // 2️⃣ 导航栏透明
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.navigationBarColor = Color.TRANSPARENT

        // 3️⃣ 是否隐藏导航栏（沉浸模式）
        if (hide) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowInsetsControllerCompat(window, decorView)
                    .hide(android.view.WindowInsets.Type.navigationBars())
            } else {
                decorView.systemUiVisibility =
                    decorView.systemUiVisibility or
                            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            }
        }
    }
    /**
     * 状态栏 + 导航栏 全沉浸（车机推荐）
     */
    @JvmStatic
    fun setFullImmersive(activity: Activity, lightStatusText: Boolean = true) {
        // 状态栏沉浸（你原有的）
        setTransparent(activity, lightStatusText)

        // 导航栏沉浸（新增的）
        setNavigationTransparent(activity, hide = true)
    }
    /**
     * 设置导航栏背景色（不隐藏导航栏）
     *
     * @param activity Activity
     * @param color 导航栏颜色（可传 Color.TRANSPARENT 实现沉浸效果）
     * @param lightIcon 是否使用深色按钮(true=黑色按钮 false=白色按钮)
     */
    @JvmStatic
    fun setNavigationBarColor(
        activity: Activity,
        @ColorInt color: Int,
        lightIcon: Boolean = true
    ) {
        val window = activity.window
        val decorView = window.decorView

        // 1️⃣ 允许系统绘制导航栏背景
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

        // 2️⃣ 设置导航栏颜色
        window.navigationBarColor = color

        // 3️⃣ 设置导航栏按钮颜色
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsControllerCompat(window, decorView)
                .isAppearanceLightNavigationBars = lightIcon
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            decorView.systemUiVisibility = if (lightIcon) {
                decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            } else {
                decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
            }
        }
    }
    /**
     * 导航栏沉浸显示（不隐藏，只是内容延伸 + 可设置颜色）
     * StatusBarUtil.setNavigationBarColor(this, Color.BLACK, false)
     *
     * 同时添加
     *
    @Override
    protected void onResume() {
    super.onResume();
    // 1. 强制显示导航栏（防止系统/别的页面改掉）
    StatusBarUtil.showNavigationBar(this);

    // 2. 设置你想要的颜色/沉浸效果
    StatusBarUtil.setNavigationBarColor(this, Color.TRANSPARENT, false);
     */
    @JvmStatic
    fun setNavigationBarImmersive(
        activity: Activity,
        @ColorInt color: Int,
        lightIcon: Boolean = true
    ) {
        val window = activity.window
        val decorView = window.decorView

        // 1. 内容延伸到导航栏区域
        var ui = decorView.systemUiVisibility
        ui = ui or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        decorView.systemUiVisibility = ui

        // 🔥 核心逻辑：拦截深色模式下的透明设置
        var finalColor = color
        val isNightMode = (activity.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        if (isNightMode && color == Color.TRANSPARENT) {
            finalColor = Color.BLACK // 强制黑色，不再透视底层
        }

        setNavigationBarColor(activity, finalColor, if(isNightMode) false else lightIcon)
    }

    @SuppressLint("WrongConstant")
    @JvmStatic
    fun showNavigationBar(activity: Activity) {
        val window = activity.window
        val decorView = window.decorView

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsControllerCompat(window, decorView).apply {
                show(android.view.WindowInsets.Type.navigationBars())
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_BARS_BY_TOUCH
            }
        } else {
            var ui = decorView.systemUiVisibility
            ui = ui and View.SYSTEM_UI_FLAG_HIDE_NAVIGATION.inv()
            ui = ui and View.SYSTEM_UI_FLAG_IMMERSIVE.inv()
            ui = ui and View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY.inv()
            decorView.systemUiVisibility = ui
        }
    }

}