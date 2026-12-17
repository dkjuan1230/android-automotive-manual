package com.autolink.manual.util

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.alibaba.fastjson2.JSON
import com.alibaba.fastjson2.TypeReference
import com.autolink.multilanguage.MyApplication
import com.autolink.multilanguage.MyApplication.Companion.mDeviceID
import com.autolink.manual.util.Constants.Net_API_LOGIN
import com.autolink.manual.util.Constants.Net_API_SAVELOG
import com.autolink.manual.util.Constants.TAG_DEFAULT
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit


object TrackUtil {

    private const val TAG = TAG_DEFAULT

    private const val SP_TRACK_NAME = "sp_track_cache"
    private const val SP_KEY_EVENT_LIST = "track_event_list"

    private const val UPLOAD_INTERVAL = 5 * 60 * 1000L
    private const val MAX_CACHE_COUNT = 200

    private const val HTTP_TIMEOUT = 10L

    // 文件日志相关常量
    private const val LOG_FILE_NAME = "userClick.log"
    private const val MAX_LOG_SIZE = 10 * 1024 * 1024L // 10MB
    private val Net_API_UPLOAD_CLICK_LOG = Net_API_SAVELOG.replace("saveLog", "uploadClickLog") // 上传点击日志接口

/*
    // 普通按钮点击
    button.setOnClickListener {
        TrackUtil.logClick(this, "btn_login")
    }

// 带自定义参数
    button.setOnClickListener {
        val params = mapOf(
            "page" to "manual",
            "position" to "top"
        )
        TrackUtil.logClick(this, "btn_next", params)
    }

    APP 退到后台、或者马上上传
    override fun onPause() {
        super.onPause()
        TrackUtil.manualUpload(this)


        // 在按钮点击事件中调用
        button.setOnClickListener {
            // 原有功能：JSON 格式埋点（保持不变）
            TrackUtil.logClick(this, "btn_manual")

            // 新增功能：文件日志记录
            TrackUtil.logClickToFile(
                context = this,
                eventId = "EVT001",
                eventName = "页面跳转",
                moduleName = "用户手册",
                btnName = "中控屏简介"
            )
        }

        2. 应用启动时检
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            // 检测日志文件大小，超过 10M 自动上传并清空
            TrackUtil.checkAndUploadLogFile(this)
            setContentView(R.layout.activity_main)
        }

        日志位置：/data/data/com.autolink.fztapp/files/click_logs/userClick.log
}
*/

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(HTTP_TIMEOUT, TimeUnit.SECONDS)
            .readTimeout(HTTP_TIMEOUT, TimeUnit.SECONDS)
            .writeTimeout(HTTP_TIMEOUT, TimeUnit.SECONDS)
            .build()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var uploadJob: Job? = null

    private val cacheLock = Any()

    // ==================== 外部调用 ====================

    /**
     * 记录按钮点击事件（原有功能）
     */
    fun logClick(
        context: Context,
        btnId: String?,
        customParams: Map<String?, String?>? = null
    ) {
        val params = buildParams(context, "click", btnId, customParams)

        scope.launch {
            cacheEvent(context, params)
        }

        startUploadLoop(context)
    }

    /**
     * 手动上传（原有功能）
     */
    fun manualUpload(context: Context) {
        scope.launch {
            uploadOnce(context)
        }
    }

    /**
     * 记录用户点击到本地文件日志
     * @param context 上下文
     * @param eventId 事件编号（如 "EVT001"）
     * @param eventName 事件名称（如 "页面跳转"）
     * @param moduleName 模块名称（如 "用户手册"）
     * @param btnName 按钮名称（如 "中控屏简介"）
     */
    fun logClickToFile(
        context: Context,
        eventId: String,
        eventName: String,
        moduleName: String,
        btnName: String
    ) {
        scope.launch {
            writeClickLog(context, eventId, eventName, moduleName, btnName)
        }
    }

    /**
     * 应用启动时检测日志文件大小，超过 10M 则上传并清空
     */
    fun checkAndUploadLogFile(context: Context) {
        scope.launch {
            checkFileSizeAndUpload(context)
        }
    }

    // ==================== 参数构建 ====================

    private fun buildParams(
        context: Context,
        event: String,
        btnId: String?,
        custom: Map<String?, String?>?
    ): MutableMap<String?, String?> {

        val map = mutableMapOf<String?, String?>()

        map["package"] = context.packageName
        map["device"] = "${Build.BRAND} ${Build.MODEL}"
        map["event"] = event
        map["timestamp"] = System.currentTimeMillis().toString()

        btnId?.let { map["btn_id"] = it }
        custom?.let { map.putAll(it) }

        return map
    }

    // ==================== 本地缓存 ====================

    private fun cacheEvent(context: Context, event: Map<String?, String?>) {
        synchronized(cacheLock) {

            val sp = sp(context)

            val json = sp.getString(SP_KEY_EVENT_LIST, "[]") ?: "[]"

            val list = JSON.parseObject(
                json,
                object : TypeReference<MutableList<Map<String?, String?>>>() {}
            ) ?: mutableListOf()


            if (list.size >= MAX_CACHE_COUNT) {
                list.removeAt(0)
            }

            list.add(event)

            sp.edit().putString(SP_KEY_EVENT_LIST, JSON.toJSONString(list)).apply()

            Log.d(TAG, "缓存事件=${list.size}")
        }
    }

    // ==================== 定时上传 ====================

    private fun startUploadLoop(context: Context) {
        if (uploadJob?.isActive == true) return

        uploadJob = scope.launch {

            while (isActive) {
                uploadOnce(context)
                delay(UPLOAD_INTERVAL)
            }
        }
    }

    // ==================== 真正上传 ====================

    private suspend fun uploadOnce(context: Context) {

        val json = synchronized(cacheLock) {
            sp(context).getString(SP_KEY_EVENT_LIST, "[]") ?: "[]"
        }

        val list = JSON.parseObject(
            json,
            object : TypeReference<List<Map<String?, String?>>>() {}
        ) ?: emptyList()

        if (list.isEmpty()) return

        // 调用 OkHttpUtil 同步 POST
        val success = OkHttpUtil.postJsonSync(Net_API_SAVELOG, json)

        if (success) {
            synchronized(cacheLock) {
                sp(context).edit().remove(SP_KEY_EVENT_LIST).apply()
            }
            Log.d(TAG, "上传成功=${list.size}")
        } else {
            Log.e(TAG, "上传失败，保留本地缓存")
        }
    }

    private fun sp(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(SP_TRACK_NAME, Context.MODE_PRIVATE)

    // ==================== 文件日志相关 ====================

    /**
     * 获取日志文件路径
     */
    private fun getLogFile(context: Context): File {
        val dir = File(context.filesDir, "click_logs")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return File(dir, LOG_FILE_NAME)
    }

    /**
     * 写入点击日志到文件
     * 格式：事件编号，事件名称，模块名称，按钮名称
     */
    private fun writeClickLog(
        context: Context,
        eventId: String,
        eventName: String,
        moduleName: String,
        btnName: String
    ) {
        synchronized(cacheLock) {
            val logFile = getLogFile(context)
            val timestamp = System.currentTimeMillis()
            val logLine = "$eventId,$eventName,$moduleName,$btnName,$timestamp\n"

            try {
                logFile.appendText(logLine, Charsets.UTF_8)
                Log.d(TAG, "写入点击日志：$logLine")
            } catch (e: Exception) {
                Log.e(TAG, "写入点击日志失败", e)
            }
        }
    }

    /**
     * 检测文件大小，超过 10M 则上传并清空
     */
    private fun checkFileSizeAndUpload(context: Context) {
        synchronized(cacheLock) {
            val logFile = getLogFile(context)

            if (!logFile.exists()) {
                Log.d(TAG, "日志文件不存在，跳过检测")
                return
            }

            val fileSize = logFile.length()
            Log.d(TAG, "日志文件大小：${fileSize / 1024 / 1024}MB")

            if (fileSize > MAX_LOG_SIZE) {
                Log.d(TAG, "日志文件超过 10M，开始上传...")
                uploadLogFile(context, logFile)
            }
        }
    }

    /**
     * 上传日志文件到服务器
     */
    private fun uploadLogFile(context: Context, logFile: File) {
        try {
            val params = mapOf(
                "device_code" to (mDeviceID ?: ""),
                "app_code" to (MyApplication.mAppCode ?: ""),
                "file_name" to LOG_FILE_NAME
            )

            OkHttpUtil.uploadFile(
                url = Net_API_UPLOAD_CLICK_LOG,
                params = params,
                fileParamName = "file",
                file = logFile
            ) { success, code ->
                if (success) {
                    Log.d(TAG, "日志文件上传成功，清空文件")
                    synchronized(cacheLock) {
                        logFile.writeText("", Charsets.UTF_8)
                    }
                } else {
                    Log.e(TAG, "日志文件上传失败，code=$code")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "上传日志文件异常", e)
        }
    }

    /**
     * 获取设备唯一ID，兼容 Android 10+
     * 如果无法获取 ANDROID_ID，会生成并保存一个 UUID
     */
    fun getDeviceID(context: Context): String {
        // 尝试获取 ANDROID_ID
        var deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)

        if (deviceId.isNullOrBlank()) {
            // 如果为空，则从 SharedPreferences 读取
            val sp = context.applicationContext.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            deviceId = sp.getString("device_uuid", null)

            if (deviceId.isNullOrBlank()) {
                // 还为空，则生成一个新的 UUID 并保存
                deviceId = UUID.randomUUID().toString()
                sp.edit().putString("device_uuid", deviceId).apply()
            }
        }

        return deviceId
    }

    /**
     * 判断网络状态
     * @return "WIFI"、"MOBILE"、"NONE"
     */
    fun getNetworkType(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "NONE"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            cm.allNetworks.forEach { network ->
                val caps = cm.getNetworkCapabilities(network) ?: return@forEach
                when {
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> return "WIFI"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> return "MOBILE"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> return "ETH"
                }
            }
            return "NONE"
        } else {
            val info = cm.activeNetworkInfo
            return when {
                info?.isConnected != true -> "NONE"
                info.type == ConnectivityManager.TYPE_WIFI -> "WIFI"
                info.type == ConnectivityManager.TYPE_MOBILE -> "MOBILE"
                else -> "NONE"
            }
        }
    }

    /**
     * 是否有网络连接
     */
    fun isNetworkAvailable(context: Context): Boolean {
        return getNetworkType(context) != "NONE"
    }


    /**
     * 用户登录
     */
    fun appLoginAsync(context: Context) {
        MyApplication.userToken = ""
        val headers = mapOf("token" to (MyApplication.userToken ?: ""))
        val params = mapOf(
            "app_code" to (MyApplication.mAppCode ?: ""),
            "device_code" to (mDeviceID ?: ""),
            "terminal" to MyApplication.terminal.toString()
        )

        OkHttpUtil.postFormWithHeaderAsync(Net_API_LOGIN, headers, params) { success, code,body ->
            if (!success || body.isNullOrEmpty()) {
                Log.e(TAG, "登录失败 http=$code")
                return@postFormWithHeaderAsync
            }

            try {
                val json = JSON.parseObject(body)
                val resultCode = json.getIntValue("code")

                if (json.getIntValue("code") == 1) {

                    val token = json
                        .getJSONObject("data")
                        ?.getString("token")

                    MyApplication.userToken = token
                    Log.d(TAG, "登录成功 token=$token")
                } else {
                    Log.e(TAG, "-登录业务失败 msg=${json.getString("msg")}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "-登录解析失败 body=$body", e)
            }
        }
    }

}