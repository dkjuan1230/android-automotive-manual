package com.autolink.multilanguage

import android.app.Application
import android.os.Debug
import android.util.Log
import com.autolink.manual.util.Constants.TAG_DEFAULT
import com.autolink.manual.util.TrackUtil
import com.autolink.manual.util.TrackUtil.isNetworkAvailable
import java.io.File
import java.io.IOException

class MyApplication : Application() {

    companion object {
        private const val OOM_TAG = "OOM_Handler"
        // 全局变量示例
        var userToken: String? = null
        var mDeviceID: String? = null
        var mAppCode: String? = "N80KS"   //app_code(如C37TB)
        var mPackage: String? = null
        var terminal: Int = 1   //1：车机；2：手机；


        var hasNet: Boolean = false
        var needSubmit: Boolean = true

    }

    override fun onCreate() {
        super.onCreate()
        // 这里可以初始化一些全局状态或工具类
        // 比如日志、CrashHandler、第三方SDK等
        // 【关键新增】拦截全局未捕获异常，专门捕获并处理 OOM
        setupOOMCrashHandler()

        if(needSubmit&&isNetworkAvailable(this)){
            hasNet = true
            mDeviceID= TrackUtil.getDeviceID(this)
            mPackage=packageName

            TrackUtil.appLoginAsync(this,)
        }

        Log.e(TAG_DEFAULT, "-------------------  hasNet: $hasNet  mDeviceID: $mDeviceID")
    }

    /**
     * 设置未捕获异常监听器：当发生 OOM 时自动 Dump 内存快照
     * 闪退时使用命令拉取日志：adb pull /sdcard/Android/data/com.autolink.manual/files/OOM_DUMP_CRASH.hprof  D:\OOM_Dump_Files\
     * 将生成的 OOM_DUMP_CRASH.hprof 文件发送给开发定位
     */
    private fun setupOOMCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            // 1. 判断当前异常或其根源异常是否为 OutOfMemoryError
            val isOOM = throwable is OutOfMemoryError || throwable.cause is OutOfMemoryError

            if (isOOM) {
                Log.e(OOM_TAG, "检测到应用发生严重 OOM 内存溢出，开始自动抓取 Heap Dump 快照...")
                try {
                    // 2. 获取外部私有存储目录: /sdcard/Android/data/com.autolink.manual/files/
                    // 该目录无需申请读写权限，且极大方便测试拉取
                    val targetDir = getExternalFilesDir(null)
                    if (targetDir != null) {
                        val dumpFile = File(targetDir, "OOM_DUMP_CRASH.hprof")

                        // 清理旧的快照，保证保留最新一次崩溃的快照
                        if (dumpFile.exists()) {
                            dumpFile.delete()
                        }

                        // 3. 强行 Dump 当前进程的完整堆内存
                        Debug.dumpHprofData(dumpFile.absolutePath)
                        Log.e(OOM_TAG, "内存快照自动保存成功！文件绝对路径: ${dumpFile.absolutePath}")
                    }
                } catch (e: IOException) {
                    Log.e(OOM_TAG, "自动保存快照文件失败: ${e.message}")
                    e.printStackTrace()
                }
            }

            // 4. 无论是否处理了 OOM，必须将异常交还给系统默认处理器，维持原有的闪退和日志上报流程
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_MODERATE) {
            Log.w(TAG_DEFAULT, "onTrimMemory: clearing WebView cache, level=$level")
            System.gc()
        }
    }
}