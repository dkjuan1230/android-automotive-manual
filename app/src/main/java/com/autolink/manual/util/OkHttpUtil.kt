package com.autolink.manual.util


import android.os.Handler
import android.os.Looper
import android.util.Log
import com.autolink.manual.util.Constants.TAG_DEFAULT
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

object OkHttpUtil {

    private const val TAG = "OkHttpUtil"
    private const val TIMEOUT = 10L

    private val client by lazy {

        val logging = okhttp3.logging.HttpLoggingInterceptor { msg ->
            Log.d(TAG_DEFAULT, msg)
        }.apply {
            level = okhttp3.logging.HttpLoggingInterceptor.Level.BODY
        }

        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(TIMEOUT, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT, TimeUnit.SECONDS)
            .build()
    }


    /**
     * 同步 POST 请求 JSON
     *
     * val postUrl = "https://api.example.invalid/posts"
     * val jsonBody = """
     *     {
     *         "title": "foo",
     *         "body": "bar",
     *         "userId": 1
     *     }
     * """.trimIndent()
     *
     * val success = OkHttpUtil.postJsonSync(postUrl, jsonBody)
     * if (success) {
     *     Log.d("Demo", "同步 POST 成功")
     * } else {
     *     Log.e("Demo", "同步 POST 失败")
     * }
     *
     *
     */
    fun postJsonSync(url: String, json: String): Boolean {
        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(url).post(body).build()

        return try {
            client.newCall(request).execute().use { resp ->
                resp.isSuccessful
            }
        } catch (e: Exception) {
            Log.e(TAG, "POST JSON 请求失败", e)
            false
        }
    }

    /**
     * 异步 POST 请求 JSON
     *
     * OkHttpUtil.postJsonAsync(postUrl, jsonBody) { success, code ->
     *     if (success) {
     *         Log.d("Demo", "异步 POST 成功, code=$code")
     *     } else {
     *         Log.e("Demo", "异步 POST 失败, code=$code")
     *     }
     * }
     *
     */
    fun postJsonAsync(url: String, json: String, callback: (success: Boolean, code: Int, body: String?) -> Unit) {
        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(url).post(body).build()

        client.newCall(request).enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) {
                callback(response.isSuccessful, response.code,response.body?.string() ?: "")
                response.close()
            }

            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "POST JSON 异步请求失败", e)
                callback(false, -1,"")
            }
        })
    }

    /**
     * application/x-www-form-urlencoded 同步
     *
     * val url = "https://api.example.invalid/login"
     *
     * val params = mapOf(
     *     "username" to "dkjuan",
     *     "password" to "123456"
     * )
     *
     * val success = OkHttpUtil.postFormSync(url, params)
     *
     * if (success) {
     *     Log.d("Demo", "同步表单提交成功")
     * } else {
     *     Log.e("Demo", "同步表单提交失败")
     * }
     *
     *
     */
    fun postFormSync(url: String, params: Map<String, String>): Boolean {

        val builder = FormBody.Builder()
        params.forEach { (k, v) ->
            builder.add(k, v)
        }

        val request = Request.Builder()
            .url(url)
            .post(builder.build())
            .build()

        return try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            Log.e(TAG, "postFormSync error", e)
            false
        }
    }

    /**
     * application/x-www-form-urlencoded 异步
     *
     * val url = "https://api.example.invalid/login"
     *
     * val params = mapOf(
     *     "username" to "dkjuan",
     *     "password" to "123456"
     * )
     *
     * OkHttpUtil.postFormAsync(url, params) { success, code ->
     *
     *     if (success) {
     *         Log.d("Demo", "异步提交成功 code=$code")
     *     } else {
     *         Log.e("Demo", "异步提交失败 code=$code")
     *     }
     * }
     *
     */
    fun postFormAsync(
        url: String,
        params: Map<String, String>,
        callback: (success: Boolean, code: Int, body: String?) -> Unit
    ) {

        val builder = FormBody.Builder()
        params.forEach { (k, v) ->
            builder.add(k, v)
        }

        val request = Request.Builder()
            .url(url)
            .post(builder.build())
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) {
                callback(response.isSuccessful, response.code,response.body?.string() ?: "")
                response.close()
            }

            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "postFormAsync error", e)
                callback(false, -1,"")
            }
        })
    }

    /**
     *带 Header 的 Form
     */
    fun postFormWithHeaderSync(
        url: String,
        headers: Map<String, String>,
        params: Map<String, String>
    ): Boolean {

        val formBuilder = FormBody.Builder()
        params.forEach { (k, v) ->
            formBuilder.add(k, v)
        }

        val requestBuilder = Request.Builder().url(url)

        headers.forEach { (k, v) ->
            requestBuilder.addHeader(k, v)
        }

        val request = requestBuilder.post(formBuilder.build()).build()

        return try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            Log.e(TAG, "postFormWithHeaderSync error", e)
            false
        }
    }
    /**
     * 异步 POST 表单（带 Header）
     *
     * OkHttpUtil.postFormWithHeaderAsync(
     *     url = Net_API_LOGIN,
     *     headers = mapOf("token" to "xxx"),
     *     params = mapOf(
     *         "app_code" to "N80KS",
     *         "device_code" to "xxxx",
     *         "terminal" to "1"
     *     )
     * ) { success, code ->
     *     if (success) Log.d("Demo", "登录成功, code=$code")
     *     else Log.e("Demo", "登录失败, code=$code")
     * }
     */
    /**
     * 异步 POST 表单（带 Header）
     */
    fun postFormWithHeaderAsync(
        url: String,
        headers: Map<String, String>,
        params: Map<String, String>,
        callback: (success: Boolean, code: Int, body: String?) -> Unit
    ) {
        // 构建表单
        val formBuilder = FormBody.Builder()
        params.forEach { (k, v) -> formBuilder.add(k, v) }

        // ⭐ 打印参数
        Log.d(TAG_DEFAULT, "POST URL=$url")
        Log.d(TAG_DEFAULT, "POST PARAMS=$params")

        // 构建请求
        val requestBuilder = Request.Builder().url(url)
        headers.forEach { (k, v) -> requestBuilder.addHeader(k, v) }

        val request = requestBuilder.post(formBuilder.build()).build()

        // 异步请求
        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                try {
                    val bodyString = response.body?.string() ?: ""
                    Log.d(TAG, "postFormWithHeaderAsync onResponse body: $bodyString")
                    Handler(Looper.getMainLooper()).post {
                        callback(response.isSuccessful, response.code, bodyString)
                    }
                } finally {
                    response.close()
                }
            }

            override fun onFailure(call: okhttp3.Call, e: IOException) {
                Log.e(TAG, "postFormWithHeaderAsync error", e)
                Handler(Looper.getMainLooper()).post {
                    callback(false, -1,"")
                }
            }
        })
    }



    /**
     * 同步 GET 请求
     *
     * val url = "https://api.example.invalid/posts/1"
     * val result = OkHttpUtil.getSync(url)
     * if (result != null) {
     *     Log.d("Demo", "同步 GET 成功: $result")
     * } else {
     *     Log.e("Demo", "同步 GET 失败")
     * }
     *
     */
    fun getSync(url: String): String? {
        val request = Request.Builder().url(url).get().build()
        return try {
            client.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        } catch (e: Exception) {
            Log.e(TAG, "GET 请求失败", e)
            null
        }
    }

    /**
     * 异步 GET 请求
     *
     * OkHttpUtil.getAsync(url) { success, result ->
     *     if (success) {
     *         Log.d("Demo", "异步 GET 成功: $result")
     *     } else {
     *         Log.e("Demo", "异步 GET 失败")
     *     }
     * }
     *
     */
    fun getAsync(url: String, callback: (success: Boolean, result: String?) -> Unit) {
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) {
                val result = response.body?.string()
                callback(response.isSuccessful, result)
                response.close()
            }

            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "GET 异步请求失败", e)
                callback(false, null)
            }
        })
    }

    /**
     * 上传文件（POST multipart/form-data）
     * @param url 接口地址
     * @param params 普通参数
     * @param fileParamName 文件表单字段名
     * @param file 上传的文件
     *
     * val uploadUrl = "https://api.example.invalid/upload"
     * val file = File("/sdcard/test.png")
     *
     * val params = mapOf(
     *     "userId" to "123",
     *     "description" to "测试上传"
     * )
     *
     * OkHttpUtil.uploadFile(uploadUrl, params, "file", file) { success, code ->
     *     if (success) {
     *         Log.d("Demo", "文件上传成功, code=$code")
     *     } else {
     *         Log.e("Demo", "文件上传失败, code=$code")
     *     }
     * }
     *
     */
    fun uploadFile(url: String, params: Map<String, String>? = null, fileParamName: String, file: File, callback: (success: Boolean, code: Int) -> Unit) {
        val builder = MultipartBody.Builder().setType(MultipartBody.FORM)

        // 添加文本参数
        params?.forEach { (k, v) -> builder.addFormDataPart(k, v) }

        // 添加文件
        builder.addFormDataPart(fileParamName, file.name, file.asRequestBody("application/octet-stream".toMediaType()))

        val request = Request.Builder()
            .url(url)
            .post(builder.build())
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) {
                callback(response.isSuccessful, response.code)
                response.close()
            }

            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "文件上传失败", e)
                callback(false, -1)
            }
        })
    }
}
