package com.autolink.manual.util

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import android.util.DisplayMetrics
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.content.res.Configuration
import android.graphics.Point
import com.autolink.multilanguage.R

object ScreenUtil {
    /**
     * 获取屏幕密度（dpi）      //屏幕密度：160  模拟器真机都是160
     * 例：mdpi=160，hdpi=240，xhdpi=320，xxhdpi=480，xxxhdpi=640
     */
    fun getScreenDpi(context: Context): Int {
        return context.resources.displayMetrics.densityDpi
    }

    /**
     * 获取屏幕密度比（density）      //屏幕密度比例：1.0  模拟器真机都是1.0
     * 例：mdpi=1.0，hdpi=1.5，xhdpi=2.0，xxhdpi=3.0，xxxhdpi=4.0
     */
    fun getScreenDensity(context: Context): Float {
        return context.resources.displayMetrics.density
    }

    /**
     * 获取字体缩放比例（scaledDensity）
     * 适配系统字体大小调整（不同于 density，会随字体设置变化）
     */
    fun getScaledDensity(context: Context): Float {
        return context.resources.displayMetrics.scaledDensity
    }

    // ====================== 屏幕分辨率（物理像素） ======================
    /**
     * 获取屏幕物理宽度（px）- 含状态栏/导航栏（全屏幕分辨率）
     */
    fun getScreenWidthPx(context: Context): Int {
        return getScreenSizePx(context).x
    }

    /**
     * 获取屏幕物理高度（px）- 含状态栏/导航栏（全屏幕分辨率）
     */
    fun getScreenHeightPx(context: Context): Int {
        return getScreenSizePx(context).y
    }

    /**
     * 核心方法：获取屏幕物理尺寸（Point.x=宽，Point.y=高）
     * 适配 Android 4.1+，兼容全面屏、折叠屏
     */
    private fun getScreenSizePx(context: Context): Point {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val display = windowManager.defaultDisplay
        val point = Point()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            // Android 4.2+ 推荐方式，直接获取真实分辨率
            display.getRealSize(point)
        } else {
            // Android 4.1 及以下，通过 DisplayMetrics 间接获取
            val metrics = DisplayMetrics()
            display.getMetrics(metrics)
            point.x = metrics.widthPixels
            point.y = metrics.heightPixels
        }
        return point
    }

    // ====================== 屏幕可用区域（不含导航栏/状态栏） ======================
    /**
     * 获取屏幕可用宽度（px）- 不含导航栏/状态栏（应用实际可用宽度）
     */
    fun getAppUsableWidthPx(context: Context): Int {
        return getAppUsableSizePx(context).x
    }

    /**
     * 获取屏幕可用高度（px）- 不含导航栏/状态栏（应用实际可用高度）
     */
    fun getAppUsableHeightPx(context: Context): Int {
        return getAppUsableSizePx(context).y
    }

    /**
     * 获取应用可用区域尺寸（不含导航栏/状态栏）
     */
    private fun getAppUsableSizePx(context: Context): Point {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val display = windowManager.defaultDisplay
        val point = Point()
        display.getSize(point) // 注意：getSize() 获取的是可用区域，不含导航栏/状态栏
        return point
    }

    // ====================== dp/px 单位转换（关联屏幕密度） ======================
    /**
     * dp 转 px（根据屏幕密度计算）
     */
    fun dp2px(context: Context, dpValue: Float): Int {
        val density = getScreenDensity(context)
        return (dpValue * density + 0.5f).toInt() // +0.5f 四舍五入
    }

    /**
     * px 转 dp（根据屏幕密度计算）
     */
    fun px2dp(context: Context, pxValue: Float): Float {
        val density = getScreenDensity(context)
        return pxValue / density
    }

    // ====================== 额外：判断屏幕方向 ======================
    /**
     * 判断是否为横屏
     */
    fun isLandscape(context: Context): Boolean {
        return context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    /**
     * 判断是否为竖屏
     */
    fun isPortrait(context: Context): Boolean {
        return context.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
    }

    fun transparentStatusBar(window: Window) {
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        window.statusBarColor = Color.TRANSPARENT
    }

    fun transparentNaviBar(window: Window) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.navigationBarColor = Color.TRANSPARENT
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        }
        val decorView = window.decorView
        val vis = decorView.systemUiVisibility
        val option = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        decorView.systemUiVisibility = vis or option
    }

    /**
     * 沉浸式
     */
    fun translucentStatusBar(window: Window) {
        //window?.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        //添加Flag把系统栏设为可绘制模式
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.getDecorView ().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        )
        //如果为全透明模式，取消设置Window半透明的Flag
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.setStatusBarContrastEnforced(false);
        window.setNavigationBarContrastEnforced(false);
        //设置系统栏为透明
        window.setStatusBarColor(Color.TRANSPARENT)
        window.setNavigationBarColor(Color.TRANSPARENT)
    }

    fun fullScreen(activity: Activity) {
        activity.window?.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )

        var uiOptions = (View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            uiOptions = uiOptions or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        }
        activity.window?.decorView?.systemUiVisibility = uiOptions

    }

    /**
     * 退出全屏
     */
    fun normalScreen(activity: Activity) {
        activity.window?.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)

        val uiOptions = (View.SYSTEM_UI_FLAG_VISIBLE
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_IMMERSIVE
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        activity.window?.decorView?.systemUiVisibility = uiOptions

    }

    /**
     * 设置状态栏 背景颜色
     */
    fun setStatusBarColor111(activity: Activity, color: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val decorView = activity.window.decorView
            val option = (View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
            if (option != decorView.systemUiVisibility) {
                decorView.systemUiVisibility = option
            }
            if (color != activity.window.statusBarColor) {
                activity.window.statusBarColor = color
            }
        }
    }

    /**
     * 状态栏自定义背景颜色,6.0以上可修改状态栏字体颜色，icon颜色
     *
     * @param activity
     * @param color
     */
    fun setStatusBarColor(activity: Activity, color: Int) {
        val window = activity.window
        //去除statusbar不填充的标志
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        var ui = window.decorView.systemUiVisibility
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            ui = if (lightColor(color)) {
                ui or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR //设置状态栏中字体的颜色为黑色
            } else {
                ui and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv() //设置状态栏中字体颜色为白色
            }
        }
        window.decorView.systemUiVisibility = ui
        window.statusBarColor = color
    }

    /**
     * 判断颜色是否为亮色
     * @param color
     * @return
     */
    fun lightColor(color: Int): Boolean {
        val darkness = 1 - (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255
        return darkness < 0.5
    }

    /**
     * * 状态栏不填充，布局会填充到状态栏底部，有些手机有阴影
     *
     * @param activity
     */
    fun setStatusBarNoFill(activity: Activity) {
        val window = activity.window
        var ui = window.decorView.systemUiVisibility
        ui = ui or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        window.decorView.systemUiVisibility = ui
    }

    /**
     * * 导航栏全透明，布局会填充到导航栏底部，有些手机有阴影
     *
     * @param activity
     */
    fun setNavigationBarTransparent(activity: Activity) {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
    }

    /**设置导航栏颜色，和setNavigationBarTransparent互斥，要么选择自定义导航栏颜色，要么选择导航栏全透明
     * @param activity
     * @param color
     */
    fun setNavigationBarColor(activity: Activity, color: Int) {
        val window = activity.window
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        val ui = window.decorView.systemUiVisibility
        window.decorView.systemUiVisibility = ui
        window.navigationBarColor = color
    }

    /**
     * 隐藏状态栏、导航栏，全屏
     * @param activity
     */
    fun setFullScreen(activity: Activity) {
        val decorView = activity.window.decorView
        var ui = decorView.systemUiVisibility
        ui = ui or (View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        decorView.systemUiVisibility = ui
    }

    /**
     * 去除隐藏状态栏、导航栏，全屏的标志
     * @param activity
     */
    fun setClearFullScreen(activity: Activity) {
        val decorView = activity.window.decorView
        var ui = decorView.systemUiVisibility
        ui = ui and (View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                and View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                and View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                and View.SYSTEM_UI_FLAG_FULLSCREEN
                and View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        decorView.systemUiVisibility = ui
    }

    /**
     * 隐藏状态栏
     * @param activity
     */
    fun setHideStatusBar(activity: Activity) {
        val decorView = activity.window.decorView
        var ui = decorView.systemUiVisibility
        ui = ui or (View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        decorView.systemUiVisibility = ui
    }

    /**
     * 去除隐藏状态栏的标志
     * @param activity
     */
    fun setClearHideStatusBar(activity: Activity) {
        val decorView = activity.window.decorView
        var ui = decorView.systemUiVisibility
        ui = ui and (View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                and View.SYSTEM_UI_FLAG_FULLSCREEN
                and View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        decorView.systemUiVisibility = ui
    }

    /**
     * 隐藏导航栏
     * @param activity
     */
    fun setHideNavigationBar(activity: Activity) {
        val decorView = activity.window.decorView
        var ui = decorView.systemUiVisibility
        ui = ui or (View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        decorView.systemUiVisibility = ui
    }

    /**
     * 去除隐藏导航栏的标志
     * @param activity
     */
    fun setClearHideNavigationBar(activity: Activity) {
        val decorView = activity.window.decorView
        var ui = decorView.systemUiVisibility
        ui = ui and (View.SYSTEM_UI_FLAG_HIDE_NAVIGATION and View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        decorView.systemUiVisibility = ui
    }

    /**
     * 设置状态栏 文字图标颜色 深色或浅色
     *
     * @param dark true 深 false 浅
     */
    fun setAndroidNativeLightStatusBar(activity: Activity, dark: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val decor = activity.window.decorView
            if (dark) {
                decor.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            } else {
                decor.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            }
        }
    }

    fun getStatusBarHeight(context: Context): Int {
        val resources = context.resources
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return resources.getDimensionPixelSize(resourceId)
    }

    fun getNavigationBarHeight(context: Context): Int {
        val resources = context.resources
        val resourceId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return resources.getDimensionPixelSize(resourceId)
    }

    fun getScreenWidth(context: Context): Int {
        val displayMetrics = DisplayMetrics()
        val wm = context.getSystemService("window") as WindowManager
        if (Build.VERSION.SDK_INT <= 17) {
            wm.defaultDisplay.getMetrics(displayMetrics)
        } else {
            wm.defaultDisplay.getRealMetrics(displayMetrics)
        }
        return displayMetrics.widthPixels
    }

    fun getScreenHeight(context: Context): Int {
        val displayMetrics = DisplayMetrics()
        val wm = context.getSystemService("window") as WindowManager
        if (Build.VERSION.SDK_INT <= 17) {
            wm.defaultDisplay.getMetrics(displayMetrics)
        } else {
            wm.defaultDisplay.getRealMetrics(displayMetrics)
        }
        return displayMetrics.heightPixels
    }

    fun setYStart(context: Context, y: Float): Int {

//        if (isGroove(context)) {
        return (y * getScreenHeight(context)).toInt() + getStatusBarHeight(context)
//        } else {
//            return (int) (y * getScreenHeight(context));
//
//
//        }
    }

    /**
     * 获取当前界面可视区域的高度
     *
     * @param activity
     * @return
     */
    fun getVisibleFrameHeight(activity: Activity): Int {
        val r = Rect()
        //获取当前界面可视部分
        activity.window.decorView.getWindowVisibleDisplayFrame(r)

//        if (isGroove(activity)) {

//            return r.bottom - r.top - getStatusBarHeight(activity);
//        } else {
        return r.bottom - r.top
//
//        }
    }

    /**
     * 获取当前界面可视区域的宽度
     *
     * @param activity
     * @return
     */
    fun getVisibleFrameWidth(activity: Activity): Int {
        val r = Rect()
        //获取当前界面可视部分
        activity.window.decorView.getWindowVisibleDisplayFrame(r)
        return r.right - r.left
    }
    fun setStatusBarNoFillAndTransParent(activity: Activity) {
        setStatusBarNoFill(activity)
        setStatusBarColor(activity,0x00000000)
    }

    fun setStatusBarNoFillAndTransParentHalf(activity: Activity) {
        setStatusBarNoFill(activity)
        setStatusBarColor(activity,0x33000000)
    }
    /**
     * 根据主题的 mainWindowBackground 自动设置状态栏背景色
     * 与 activity_user_guide.xml 中 android:background="?attr/mainWindowBackground" 保持一致
     */
    @JvmStatic
    fun setStatusBarColorByTheme(activity: Activity) {
//        有attr文件
//        val typedArray = activity.theme.obtainStyledAttributes(intArrayOf(R.attr.mainWindowBackground))
//        val bgColor = typedArray.getColor(0, Color.BLACK)
//        typedArray.recycle()
//
//        // 设置状态栏颜色，并自动适配深色/浅色字体
//        setStatusBarColor(activity, bgColor)

//        只有根据主题获取color文件
//        // 判断是否是夜间模式
// 直接获取 color_voice_main_bg，系统会自动根据夜间模式选择对应值
        val bgColor = activity.getColor(R.color.color_voice_main_bg)

//        // 设置状态栏颜色，并自动适配深色/浅色字体
        setStatusBarColor(activity, bgColor)
    }
    @JvmStatic
    fun setStatusBarColorByTheme(activity: Activity,color: Int) {
        val bgColor = color

//        // 设置状态栏颜色，并自动适配深色/浅色字体
        setStatusBarColor(activity, bgColor)
    }


    /**
     * 设置布局填充系统状态栏和导航栏，同时避免任务管理器中缩略图底部黑屏问题
     * 等效于 MainActivity 中：
     *
     * window.decorView.systemUiVisibility =
     *     window.decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
     * binding.root.setOnApplyWindowInsetsListener { ... }
     *
     * @param rootView 需要应用 padding 的根布局 View（通常是 Activity 的 content view）
     */
    /**
     * 设置布局填充系统状态栏和导航栏，同时兼容 Android 10 以下
     */
    fun applySystemInsetsPadding(rootView: View) {
        // 1. 确保布局扩展到状态栏和导航栏
        rootView.systemUiVisibility = rootView.systemUiVisibility or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        // 2. 设置 WindowInsetsListener
        rootView.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Android 11+ 使用新的 WindowInsets.Type API
                val systemBars = insets.getInsets(android.view.WindowInsets.Type.systemBars())
                view.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
                )
            } else {
                // Android 10 及以下使用旧 API
                view.setPadding(
                    insets.systemWindowInsetLeft,
                    insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight,
                    insets.systemWindowInsetBottom
                )
            }
            insets
        }
    }
}