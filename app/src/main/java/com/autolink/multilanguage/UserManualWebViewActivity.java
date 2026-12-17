package com.autolink.multilanguage;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.autolink.manual.util.StatusBarUtil;
import com.autolink.manual.utils.CarSystemUtils;

public class UserManualWebViewActivity extends BaseActivity {

    private static final String EXTRA_H5_PATH = "h5_path";
    private static final String EXTRA_TITLE = "title";
    private WebView webView;
    private ImageView ivBack;
    private TextView tvTitle;

    public static Intent newIntent(Context context, String h5Path, String title) {
        Intent intent = new Intent(context, UserManualWebViewActivity.class);
        intent.putExtra(EXTRA_H5_PATH, h5Path);
        intent.putExtra(EXTRA_TITLE, title);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
//        getWindow().setFlags(
//                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
//                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
//        );
//
//        // 强制在 attach 前透明
//        getWindow().getDecorView().setSystemUiVisibility(
//                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
//                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
//                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
//        );
//
//        // 背景透明
//        getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        super.onCreate(savedInstanceState);
        // 设置全屏显示，不显示标题栏
        setContentView(R.layout.activity_user_manual_webview);
        StatusBarUtil.setColor(this, getColor(R.color.color_statue_bar));

        // 获取传递过来的数据
        String h5Path = getIntent().getStringExtra(EXTRA_H5_PATH);
        String title = getIntent().getStringExtra(EXTRA_TITLE);

        // 初始化返回按钮
        ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> onBackPressed());

        tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText(title);

        // 初始化WebView
        webView = findViewById(R.id.webView);
        initWebView();

        // 加载H5页面
        if (h5Path != null) {
            loadH5Page(h5Path);
        }
    }

    private void initWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        // 启用混合内容模式，确保在安全环境中也能加载非安全内容
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        // 修复切换网页时闪烁问题：设置视口和缩放模式
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setLayoutAlgorithm(WebSettings.LayoutAlgorithm.NORMAL);
        
        // 禁用WebView的长按功能，防止出现复制、分享等选项
        webView.setOnLongClickListener(v -> true);
        // 禁用文本选择
        webView.setLongClickable(false);
        webView.setBackgroundColor(0x00000000);
        updateWebViewTheme();
        
        // 设置WebViewClient，监听页面加载状态和错误
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                Log.d("UserManualWebView", "Starting to load URL: " + url);
            }
            
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                Log.d("UserManualWebView", "Finished loading URL: " + url);
                // 页面加载完成后，注入JavaScript以适配当前主题
//                applyThemeToWebContent();
            }
            
            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                Log.e("UserManualWebView", "WebView error - Code: " + errorCode + ", Description: " + description + ", URL: " + failingUrl);
            }
            
            @Override
            public void onReceivedHttpError(WebView view, android.webkit.WebResourceRequest request, android.webkit.WebResourceResponse errorResponse) {
                super.onReceivedHttpError(view, request, errorResponse);
                Log.e("UserManualWebView", "HTTP error - Status code: " + errorResponse.getStatusCode() + ", URL: " + request.getUrl());
            }
        });
    }
    
    /**
     * 更新WebView的背景色以适配当前主题
     */
    private void updateWebViewTheme() {
//        webView.setBackgroundColor(getResources().getColor(R.color.bg_main_web_color));
    }
    
    /**
     * 向WebView注入JavaScript以更新网页内容的主题
     */
    private void applyThemeToWebContent() {
        // 检查当前是否为暗黑模式
        int currentNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDarkMode = currentNightMode == Configuration.UI_MODE_NIGHT_YES;

        // 注入JavaScript代码，动态修改网页的样式以适配当前主题
        String jsCode = "javascript: " +
                "(function() {" +
                "try {" +
                "if (" + isDarkMode + ") {" +
                "  document.body.classList.add('night');" +
                "} else {" +
                "  document.body.classList.remove('night');" +
                "}" +
                // 获取文本颜色
                "var textColor = " + (isDarkMode ? "'#1A1A1B'" : "'#FFFFFF'") + ";" +
                "var bgColor = " + ("'#00000000'") + ";" +

//                "document.body.style.backgroundColor = bgColor;" +
                "document.body.style.color = textColor;" +

                // 处理常规文本元素
                "var textElements = document.querySelectorAll(" +
                "'div, p, h1, h2, h3, h4, h5, h6, span, " +
                ".topictitle1, .p, ul, ol, li, dl, dt, dd, table td, table th'" +
                ");" +
                "for (var i = 0; i < textElements.length; i++) {" +
                "  if (" + isDarkMode + ") {" +
                "    textElements[i].classList.add('night');" +
                "  } else {" +
                "    textElements[i].classList.remove('night');" +
                "  }" +
                "}" +

                // 处理有序列表(ol)的序号颜色
                "var olElements = document.querySelectorAll('ol');" +
                "for(var i = 0; i < olElements.length; i++) {" +
                "olElements[i].style.color = textColor;" +
                "olElements[i].style.listStyleColor = textColor;" +
                "}" +

                // 处理无序列表(ul)的圆点颜色
                "var ulElements = document.querySelectorAll('ul');" +
                "for(var i = 0; i < ulElements.length; i++) {" +
                "ulElements[i].style.color = textColor;" +
                "ulElements[i].style.listStyleColor = textColor;" +
                "}" +

                // 处理列表项(li)内部的文本颜色
                "var liElements = document.querySelectorAll('li');" +
                "for(var i = 0; i < liElements.length; i++) {" +
                "liElements[i].style.color = textColor;" +
                // 尝试通过::marker伪元素修改（某些浏览器支持）
                "try {" +
                "liElements[i].style.setProperty('--list-marker-color', textColor);" +
                "} catch(e) {}" +
                "}" +

                // 处理可能使用CSS变量定义的列表样式
                "var style = document.createElement('style');" +
                "style.textContent = " +
                "'ol, ul { color: ' + textColor + '; list-style-color: ' + textColor + '; } ' +" +
                "'li::marker { color: ' + textColor + '; }';" +
                "document.head.appendChild(style);" +
                "setTimeout(function() { document.head.removeChild(style); }, 100);" +

                "console.log('Theme applied successfully. Dark mode: ' + " + isDarkMode + ");" +
                "}" +
                "catch(error) {" +
                "console.error('Error applying theme: ' + error.message);" +
                "}" +
                "})();";

        webView.evaluateJavascript(jsCode, null);
        Log.d("N80KS", "Applied theme to web content. Dark mode: " + isDarkMode);
        Log.d("N80KS", "jsCode: " + jsCode);
    }

    private void loadH5Page(String h5Path) {
        if (h5Path == null || h5Path.isEmpty()) return;

        // 1. 获取根目录 (userguide 或 N50AS)
        boolean isExtendedRange = CarSystemUtils.isExtendedRangeVehicle();
//        String resourceFolder = isExtendedRange ? "N50AS" : "userguide";
        String resourceFolder = "userguide";

        // 2. 清理路径：只去掉冗余的前缀，保留子目录结构
        String cleanPath = h5Path.replace("file:///android_asset/", "")
                .replace(resourceFolder + "/", "")
                .replace("//", "/");

        // 3. 关键修复：确保 content/ 目录存在
        // 如果文件名直接开始且不带路径，或者原本就在 content 下但被误删了前缀
        if (!cleanPath.contains("/")) {
            cleanPath = "content/" + cleanPath;
        }

        // 4. 拼接最终 URL
        int currentNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDarkMode = currentNightMode == Configuration.UI_MODE_NIGHT_YES;

        String fullUrl = "file:///android_asset/" + resourceFolder + "/" + cleanPath + "?onModeChanged=" + (isDarkMode ? 1 : 0);

        Log.d("N80KS", "Final URL: " + fullUrl);
        webView.loadUrl(fullUrl);
    }

    @Override
    public void onBackPressed() {
        // 如果WebView可以返回，则返回上一页
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            // 否则返回搜索页面
            super.onBackPressed();
        }
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Log.d("UserManualWebView", "Configuration changed: updating UI for new theme mode");
        StatusBarUtil.setColor(this, getColor(R.color.color_statue_bar));
        // 1️⃣ 根背景
        View root = findViewById(R.id.content);
        root.setBackgroundColor(getColor(R.color.color_voice_main_bg));

        ImageView iv_back=root.findViewById(R.id.iv_back);
        iv_back.setImageResource(R.drawable.ic_back);

        TextView tvTitle=root.findViewById(R.id.tvTitle);
        tvTitle.setTextColor(getColor(R.color.color_voice_skill_category));

        View bg_content = findViewById(R.id.bg_content);
        bg_content.setBackground(getDrawable(R.drawable.bg_white_radio20));

        // 4️⃣ WebView 内容
        if (webView != null) {
            applyThemeToWebContent();
        }

//        // 检查是否切换了暗黑模式
//        int currentNightMode = newConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK;
//        if (currentNightMode == Configuration.UI_MODE_NIGHT_YES ||
//            currentNightMode == Configuration.UI_MODE_NIGHT_NO) {
//            // 更新WebView背景色
//            updateWebViewTheme();
//            // 重新应用主题到WebView内容
//            if (webView != null && webView.getUrl() != null) {
//                applyThemeToWebContent();
//            }
//        }
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
    }
}