package com.autolink.manual.fragment;

import static com.autolink.manual.util.Constants.TAG_DEFAULT;

import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;

import com.autolink.manual.model.ModuleType;
import com.autolink.manual.repository.DataRepository;
import com.autolink.manual.utils.CarSystemUtils;
import com.autolink.manual.util.VoiceSearchHelper;

import java.util.List;
import java.util.Locale;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.autolink.multilanguage.R;
import com.autolink.multilanguage.MainActivity;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.autolink.manual.adapter.HierarchicalManualNavAdapter;
import com.autolink.manual.model.HierarchicalManualSection;
import com.autolink.manual.model.ModuleData;

public class UserManualFragment extends Fragment {
    private static final String TAG = TAG_DEFAULT;

    private static final String ARG_MODULE_DATA = "module_data";
    private static final String ARG_PATH = "path"; // 从搜索结果传递的H5路径
    private boolean hasPreloadedDefaultPage = false;
    // 🔥 deepLink 支持：pending 标志，通知 Fragment 跳过默认页加载
    public static String pendingDeepLinkPath = null;
    // 🔥 deepLink 支持：标记 Fragment 已处理 deepLink，防止 postDelayed 加载默认页
    public boolean hasHandledDeepLink = false;
    private boolean hasOpenedDetailDeepLink;
    private ModuleData moduleData;
    private String searchResultPath; // 保存搜索结果传递的H5路径

    private String currentSelectedTitle;
    private WebView webView;
    private HierarchicalManualNavAdapter adapter; // 使用层级导航适配器
    private boolean hasNavigatedToEnergyCenter = false; // 标记是否已导航到能量中心
    private String lastRequestedHtmlPath = null; // 保存最后请求的HTML路径，用于应用启动时的延迟加载
    private boolean isNavigationSelectionPending = false; // 标记是否有导航选中操作正在等待执行
    private LinearLayout llManualNav;
    private View bg_content;
    private boolean isListReady = false;
    private String pendingTitle;
    private RecyclerView recyclerView;
    private int keepFirstVisiblePos = RecyclerView.NO_POSITION;
    private int keepFirstVisibleOffset = 0;
    private HierarchicalManualSection currentSelectedSection;

    // 🔥 指定页面跳转（搜索结果/deepLink）进行中标记。
    // refreshData() 会用 currentSelectedSection 重新导航，但搜索跳转不会立即更新该状态
    // （要等 30ms 后的 selectNavigationItemByHtmlPath 才更新），
    // 不拦住的话会在十几毫秒后把刚加载的目标页覆盖成旧的默认页。
    private boolean isExplicitNavigationPending = false;
    private long explicitNavigationStartMs = 0L;
    private static final long EXPLICIT_NAV_TIMEOUT_MS = 1000L; // 兜底超时，避免标志永久卡住

    private void onManualListReady() {
        isListReady = true;
        Log.d(TAG, "onManualListReady: searchResultPath=" + searchResultPath);

        if (getActivity() instanceof MainActivity) {
            String mainPending = ((MainActivity) getActivity()).getAndClearPendingManualTitle();
            if (!TextUtils.isEmpty(mainPending)) {
                this.pendingTitle = mainPending;
            }
        }

        if (!TextUtils.isEmpty(pendingTitle)) {
            Log.d(TAG, "onManualListReady: 有跳转指令，直接定位：" + pendingTitle);
            navigateBySearchTitle(pendingTitle);
            pendingTitle = null;
        } else if (searchResultPath != null && !searchResultPath.isEmpty()) {
            // 🔥 优化：判断 path 格式，:: 开头说明是标题格式（如 userguide::中控屏简介），走标题搜索
            if (searchResultPath.contains("::")) {
                String[] parts = searchResultPath.split("::");
                if (parts.length >= 2) {
                    String title = parts[1];
                    Log.d(TAG, "onManualListReady: 检测到标题格式 path，直接定位标题：" + title);
                    navigateBySearchTitle(title);
                } else {
                    navigateBySearchTitle(searchResultPath);
                }
            } else {
                selectNavigationItemByHtmlPath(searchResultPath);
            }
            searchResultPath = null;
        } else if (!hasPendingDetailDeepLink()) {
            Log.d(TAG, "onManualListReady: 无指令，加载默认首页");
            loadDefaultHomePage();
        }
    }

    private void selectAndOpenByTitle(String title) {
        if (adapter == null || recyclerView == null) return;

        int position = adapter.findPositionByTitle(title);
        if (position < 0) {
            Log.w(TAG, "No manual item matched title: " + title);
            return;
        }

        HierarchicalManualSection section = adapter.getItem(position);
        adapter.setSelectedSection(section);
        currentSelectedSection = section;

        scrollToPositionAndCenter(position);

        if (section == null) return;

        if (!section.hasChildren()) {
            loadH5Page(section.getH5Path());
        }
    }

    public static UserManualFragment newInstance(ModuleData moduleData) {
        UserManualFragment fragment = new UserManualFragment();
        Bundle args = new Bundle();
        args.putParcelable(ARG_MODULE_DATA, (Parcelable) moduleData);
        fragment.setArguments(args);
        return fragment;
    }

    private int findSectionPositionDirectly(String title) {
        if (adapter == null) {
            return -1;
        }
        RecyclerView navRecyclerView = getView().findViewById(R.id.rvManualNav);
        if (navRecyclerView != null) {
            for (int i = 0; i < navRecyclerView.getAdapter().getItemCount(); i++) {
                try {
                    if (i == 0) {
                        return adapter.findSectionPositionByTitle(null, title);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error in direct search: " + e.getMessage());
                }
            }
        }
        return -1;
    }

    @Override
    public void onStart() {
        super.onStart();
        String mainPending = (getActivity() instanceof MainActivity)
                ? ((MainActivity) getActivity()).getAndClearPendingManualTitle()
                : null;
        if (!TextUtils.isEmpty(mainPending)) {
            this.pendingTitle = mainPending;
        }

        boolean hasPendingNav = !TextUtils.isEmpty(pendingTitle)|| !TextUtils.isEmpty(searchResultPath);
        // 🔥 优化：有 path 参数时跳过默认页预加载，避免闪跳
        if (webView != null
                && getContext() != null
                && webView.getUrl() == null
                && !hasPendingNavigation()) {
            updateWebViewTheme();
            int currentNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            boolean isDarkMode = currentNightMode == Configuration.UI_MODE_NIGHT_YES;
            String firstTopicPath = getFirstTopicH5Path();
            if (firstTopicPath == null || firstTopicPath.isEmpty()) {
                boolean isExtendedRange = CarSystemUtils.isExtendedRangeVehicle();
//                String resourceFolder = isExtendedRange ? "N50AS" : "userguide";
                String resourceFolder = "userguide";
                firstTopicPath = resourceFolder + "/content/n80ks_om_010101.html";
            }
            String defaultPageUrl = "file:///android_asset/" + firstTopicPath + "?onModeChanged=" + (isDarkMode ? 1 : 0);

            webView.loadUrl(defaultPageUrl);
            hasPreloadedDefaultPage = true;

            webView.postDelayed(() -> {
                if (adapter != null && moduleData != null && !hasNavigatedToEnergyCenter
                        && !hasOpenedDetailDeepLink && !hasPendingDetailDeepLink()) {
                    selectNavigationItemByHtmlPath(defaultPageUrl);
                }
            }, 30);
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            moduleData = getArguments().getParcelable(ARG_MODULE_DATA);
            searchResultPath = getArguments().getString(ARG_PATH);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_user_manual, container, false);

        llManualNav = rootView.findViewById(R.id.llManualNav);
        bg_content = rootView.findViewById(R.id.bg_content);
        webView = rootView.findViewById(R.id.webViewManual);
        webView.setBackgroundColor(Color.TRANSPARENT);
        if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.R) {
            webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }
        initWebView();

        if (moduleData != null) {
            recyclerView = rootView.findViewById(R.id.rvManualNav);
            recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
            recyclerView.setHasFixedSize(true);
            adapter = new HierarchicalManualNavAdapter(moduleData.getHierarchicalManualSections(),
                    (section, position) -> {

                        freezeWebView();
                        saveRecyclerViewPosition();
                        currentSelectedSection = section;

                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).onManualItemSwitched();
                        }

                        if ("topic".equals(section.getType())) {
                            loadH5Page(section.getH5Path());
                        }

                        recyclerView.post(() -> unfreezeWebView());
                    });

            recyclerView.setAdapter(adapter);
            onManualListReady();

            // 🔥 优化：有 path 参数时跳过默认第一项加载
            if (!hasPendingNavigation()) {
                recyclerView.post(() -> {
                    if (hasOpenedDetailDeepLink || hasPendingDetailDeepLink()) return;
                    if (adapter.getItemCount() == 0) return;
                    HierarchicalManualSection first = adapter.getItem(0);
                    if (first == null) return;

                    adapter.setSelectedSection(first);
                    currentSelectedSection = first;
                    adapter.notifyItemChanged(0);

                    scrollToPositionAndCenter(0);

                    if (!first.hasChildren()) {
                        loadH5Page(first.getH5Path());
                    }
                });
            }

            recyclerView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                if (keepFirstVisiblePos != RecyclerView.NO_POSITION) {
                    LinearLayoutManager lm =
                            (LinearLayoutManager) recyclerView.getLayoutManager();
                    if (lm != null) {
                        lm.scrollToPositionWithOffset(
                                keepFirstVisiblePos,
                                keepFirstVisibleOffset
                        );
                    }
                    keepFirstVisiblePos = RecyclerView.NO_POSITION;
                }
            });
            recyclerView.setItemAnimator(null);

        } else {
            Log.e(TAG, "moduleData is null! Cannot initialize navigation.");
        }

        // 🔥 优化：只处理 HTML 路径格式的 searchResultPath，标题格式（含 ::）在 onManualListReady 中处理
        if (searchResultPath != null && !searchResultPath.isEmpty() && !searchResultPath.contains("::")) {
            loadH5Page(searchResultPath);
        }
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).onUserManualFragmentCreated(this);
        }

        webView.postDelayed(() -> {
            if (lastRequestedHtmlPath != null && !lastRequestedHtmlPath.isEmpty()) {
                loadAndSelectByHtmlPath(lastRequestedHtmlPath);
                lastRequestedHtmlPath = null;
            }
            // 🔥 优化：有 path 参数时跳过默认页加载
            else if (moduleData != null && !hasPendingNavigation() && !hasNavigatedToEnergyCenter && !hasPreloadedDefaultPage && !moduleData.getHierarchicalManualSections().isEmpty()) {
                String defaultTopicPath = null;
                if (!moduleData.getHierarchicalManualSections().isEmpty() &&
                        "topic".equals(moduleData.getHierarchicalManualSections().get(0).getType())) {
                    defaultTopicPath = moduleData.getHierarchicalManualSections().get(0).getH5Path();
                }

                if (defaultTopicPath != null) {
                    loadH5Page(defaultTopicPath);
                }
            }
        }, 30);

        return rootView;
    }

    private void initWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setBuiltInZoomControls(false);
        settings.setSupportZoom(false);
        settings.setDisplayZoomControls(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setCacheMode(WebSettings.LOAD_CACHE_ELSE_NETWORK);
        settings.setDatabaseEnabled(true);
        settings.setRenderPriority(WebSettings.RenderPriority.HIGH);
        settings.setLoadsImagesAutomatically(true);
        settings.setLoadWithOverviewMode(true);
        // ⭐ 关键：开启硬件加速（如果被关了）
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        webView.getSettings().setUseWideViewPort(true);
        webView.getSettings().setLoadWithOverviewMode(true);

        // 禁用WebView的长按功能，防止长按弹出菜单或分享选项
        webView.setOnLongClickListener(v -> true);
        webView.setLongClickable(false);

        webView.setClickable(false);
        webView.setFocusable(false);
        webView.setFocusableInTouchMode(false);
        webView.setOnTouchListener((v, event) -> true);
        webView.setBackgroundResource(0);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        updateWebViewTheme();

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                Log.d("selectNavigationItemByHtmlPath", "Finished loading URL: " + url);
                // 页面加载完成后，注入JavaScript以适配当前主题
//                applyThemeToWebContent();

                view.setClickable(true);
                view.setFocusable(true);
                view.setFocusableInTouchMode(true);
                view.setOnTouchListener(null);

                // applyThemeToWebContent(); // 🔥 注释掉，只在 onConfigurationChanged 中调用

                if (url != null && url.contains("content/") && !isNavigationSelectionPending) {
                    String fileName = url.substring(url.lastIndexOf('/') + 1);
                    if (lastRequestedHtmlPath != null && lastRequestedHtmlPath.contains(fileName)) {
                        isNavigationSelectionPending = true;
                        view.postDelayed(() -> {
                            if (adapter != null && moduleData != null) {
                                selectNavigationItemByHtmlPath(lastRequestedHtmlPath);
                                isNavigationSelectionPending = false;
                            }
                        }, 200);
                    }
                }
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
            }

            @Override
            public void onReceivedHttpError(WebView view, android.webkit.WebResourceRequest request, android.webkit.WebResourceResponse errorResponse) {
                super.onReceivedHttpError(view, request, errorResponse);
            }
        });
    }

    private void updateWebViewTheme() {
//        Log.d(TAG, "Updating WebView theme");
//        if (isAdded() && getContext() != null && webViewContainer != null) {
//            webViewContainer.setBackgroundColor(getContext().getResources().getColor(R.color.bg_main_web_color));
//            Log.d(TAG, "WebView background color updated successfully");
//        } else {
//            Log.w(TAG, "Cannot update WebView theme - fragment not added or context is null or webView is null");
//        }
    }

    private void applyThemeToWebContent() {
        if (!isAdded() || getContext() == null || webView == null) return;
        int currentNightMode = getContext().getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDarkMode = currentNightMode == Configuration.UI_MODE_NIGHT_YES;

        String jsCode = "javascript: " +
                "(function() {" +
                "try {" +
                "if (" + isDarkMode + ") {" +
                "  document.body.classList.add('night');" +
                "} else {" +
                "  document.body.classList.remove('night');" +
                "}" +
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
                // 🔥 关键修复：只处理 marker 颜色，不覆盖 ul/ol/li 的 color 样式
                "var liElements = document.querySelectorAll('li');" +
                "for(var i = 0; i < liElements.length; i++) {" +
                "try {" +
                "liElements[i].style.setProperty('--list-marker-color', " + (isDarkMode ? "'#FBFEFF'" : "'#1A1A1B'") + ");" +
                "} catch(e) {}" +
                "}" +
                "console.log('Theme applied successfully. Dark mode: ' + " + isDarkMode + ");" +
                "}" +
                "catch(error) {" +
                "console.error('Error applying theme: ' + error.message);" +
                "}" +
                "})();";

        webView.evaluateJavascript(jsCode, null);
        Log.d(TAG, "Applied theme to web content. Dark mode: " + isDarkMode);
    }

    private void loadH5Page(String h5Path) {
        if (h5Path == null || h5Path.isEmpty()) {
            return;
        }

        boolean isExtendedRange = CarSystemUtils.isExtendedRangeVehicle();
//        String resourceFolder = isExtendedRange ? "N50AS" : "userguide";
        String resourceFolder = "userguide";

        boolean isEnergyCenter = h5Path.contains("n50ai_om_101101.html");
        String cleanPath = h5Path;

        cleanPath = cleanPath.replaceFirst("^file:///android_asset/", "");
        cleanPath = cleanPath.replaceFirst("^\\./", "");

        if (isEnergyCenter) {
            cleanPath = "content/n50ai_om_101101.html";
        } else {
            if (cleanPath.contains("userguide/content/")) {
                cleanPath = cleanPath.substring(cleanPath.indexOf("content/"));
            } else if (!cleanPath.startsWith("content/") && cleanPath.contains(".html")) {
                String fileName = cleanPath.substring(cleanPath.lastIndexOf('/') + 1);
                if (fileName.contains(".html")) {
                    cleanPath = "content/" + fileName;
                }
            }
            cleanPath = cleanPath.replaceFirst("^(N50AS|userguide)/", "");
            cleanPath = cleanPath.replaceFirst("^userguide/", "");
        }

        int currentNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDarkMode = currentNightMode == Configuration.UI_MODE_NIGHT_YES;
        String fullUrl = "file:///android_asset/" + resourceFolder + "/" + cleanPath+"?onModeChanged="+(isDarkMode?1:0);

        try {
            if (webView != null) {
                if (webView.getUrl() != null && webView.getUrl().equals(fullUrl)) {
                    Log.d(TAG, "URL already loaded, skipping reload: " + fullUrl);
                } else {
                    webView.loadUrl(fullUrl);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to load URL: " + fullUrl, e);
        }
    }

    public void loadSpecificSection(String h5Path) {
        if (webView != null && h5Path != null && !h5Path.isEmpty()) {
            loadH5Page(h5Path);
        }
    }

    public boolean openDetailDeepLink(String target) {
        if (!isListReady || webView == null || adapter == null) return false;

        hasOpenedDetailDeepLink = true;
        lastRequestedHtmlPath = null;
        markExplicitNavigation();

        List<HierarchicalManualSection> sections = moduleData.getHierarchicalManualSections();
        HierarchicalManualSection section;
        if (target.matches(".*[a-zA-Z0-9_].*") && !target.matches(".*[\\u4e00-\\u9fa5].*")) {
            String fileName = target.endsWith(".html") ? target : target + ".html";
            fileName = fileName.substring(fileName.lastIndexOf('/') + 1);
            section = findSectionByFileNameDirect(sections, fileName).section;
        } else {
            section = findByManualTitle(target.replace("*", "").trim());
        }

        if (section == null) {
            loadDefaultHomePage();
            return true;
        }

        expandParentChapters(section);
        if ("container".equals(section.getType())) {
            section.setExpanded(true);
            adapter.refreshFlattenedSectionsWithoutResetSelected();
        } else {
            currentSelectedSection = section;
            currentSelectedTitle = section.getTitle();
            adapter.setSelectedSection(section);
            loadH5Page(section.getH5Path());
        }
        scrollToPositionAndCenter(adapter.findPositionBySection(section));
        return true;
    }

    private HierarchicalManualSection findByManualTitle(String title) {
        HierarchicalManualSection section = findSectionByTitle(moduleData.getHierarchicalManualSections(), title);
        return section != null ? section : findSectionByFuzzyTitle(title);
    }

    public void loadAndSelectByHtmlPath(String htmlPath) {
        if (htmlPath == null || htmlPath.isEmpty()) {
            return;
        }

        // 🔥 清除 pending deepLink 标志（deepLink 导航已开始处理）
        if (pendingDeepLinkPath != null && !pendingDeepLinkPath.isEmpty()) {
            Log.d(TAG, "🔥 Clearing pendingDeepLinkPath: " + pendingDeepLinkPath);
            pendingDeepLinkPath = null;
        }

        String fileName = htmlPath.substring(htmlPath.lastIndexOf('/') + 1);
        if (fileName.contains("?")) {
            fileName = fileName.split("\\?")[0];
        }

        String sectionTitle = findSectionTitleByFileName(moduleData.getHierarchicalManualSections(), fileName);
        if (sectionTitle == null) {
            loadDefaultHomePage();
            return;
        }

        this.lastRequestedHtmlPath = htmlPath;

        // 🔥 标记"指定页面跳转进行中"，阻止 refreshData() 用旧的 currentSelectedSection 覆盖目标页
        markExplicitNavigation();

        if (webView != null) {
            loadH5Page(htmlPath);

            if (adapter != null && moduleData != null && moduleData.getHierarchicalManualSections() != null) {
                webView.postDelayed(() -> selectNavigationItemByHtmlPath(htmlPath), 30);
            }
        }
    }

    private void selectNavigationItemByHtmlPath(String htmlPath) {
        if (adapter == null || getView() == null || moduleData == null || moduleData.getHierarchicalManualSections() == null) {
            return;
        }

        // 🔥 优化：提取文件名，修复 Arrays.toString() bug
        String fileName = htmlPath.substring(htmlPath.lastIndexOf('/') + 1);
        if (fileName.contains("?")) {
            fileName = fileName.split("\\?")[0];
        }

        // 🔥 优化：一次遍历同时获取 title 和 section，避免两次递归
        SectionMatchResult result = findSectionByFileNameDirect(moduleData.getHierarchicalManualSections(), fileName);

        // Fallback: 尝试 VoiceSearchHelper
        if (result.section == null) {
            HierarchicalManualSection fallbackSection = VoiceSearchHelper.findSectionByHtmlPath(
                    moduleData.getHierarchicalManualSections(), htmlPath);
            if (fallbackSection != null && fallbackSection.getTitle() != null) {
                result.section = fallbackSection;
                result.title = fallbackSection.getTitle();
            }
        }

        if (result.section == null) {
            loadDefaultHomePage();
            return;
        }

        this.currentSelectedTitle = result.title;
        this.currentSelectedSection = result.section;

        // 🔥 关键优化：冻结布局，禁用所有动画，直接设置最终状态
        disableRecyclerViewScrollAnimation();
        recyclerView.stopScroll();

        // 1. 先展开父章节（这会刷新列表）
        expandParentChapters(result.section);

        // 2. 立即查找位置
        int targetPosition = adapter.findPositionByTitle(result.title);
        if (targetPosition == -1) {
            enableRecyclerViewScrollAnimation();
            loadDefaultHomePage();
            return;
        }

        // 3. 设置选中状态
        HierarchicalManualSection s = adapter.getItem(targetPosition);
        adapter.setSelectedSection(s);

        // 🔥 4. 直接设置滚动位置，禁用平滑滚动
        LinearLayoutManager lm = (LinearLayoutManager) recyclerView.getLayoutManager();
        if (lm != null) {
            // 🔥 计算居中偏移量，一次性设置最终位置
            int recyclerHeight = recyclerView.getHeight();
            int itemHeight = (int) (60 * getResources().getDisplayMetrics().density);
            View child = lm.findViewByPosition(targetPosition);
            if (child != null) {
                itemHeight = child.getHeight();
            }
            int offset = (recyclerHeight - itemHeight) / 2;

            // 🔥 直接设置，不触发滚动动画
            lm.scrollToPositionWithOffset(targetPosition, Math.max(0, offset));
        }

        // 🔥 5. 恢复布局（在下一帧，确保所有操作已完成）
        recyclerView.post(() -> enableRecyclerViewScrollAnimation());
    }

    // 🔥 新增：一次遍历同时返回 title 和 section
    private static class SectionMatchResult {
        String title;
        HierarchicalManualSection section;
    }

    private SectionMatchResult findSectionByFileNameDirect(
            List<HierarchicalManualSection> sections, String fileName) {
        SectionMatchResult result = new SectionMatchResult();
        if (sections == null) return result;

        for (HierarchicalManualSection section : sections) {
            if (section.getH5Path() != null && section.getH5Path().contains(fileName)) {
                result.title = section.getTitle();
                result.section = section;
                return result;
            }
            SectionMatchResult childResult = findSectionByFileNameDirect(section.getChildren(), fileName);
            if (childResult.section != null) {
                return childResult;
            }
        }
        return result;
    }

    private String findSectionTitleByFileName(List<HierarchicalManualSection> sections, String fileName) {
        if (sections == null) return null;
        for (HierarchicalManualSection section : sections) {
            if (section.getH5Path() != null && section.getH5Path().contains(fileName)) {
                return section.getTitle();
            }
            String title = findSectionTitleByFileName(section.getChildren(), fileName);
            if (title != null) {
                return title;
            }
        }
        return null;
    }

    private HierarchicalManualSection findSectionByTitle(List<HierarchicalManualSection> sections, String title) {
        if (sections == null || title == null) return null;

        for (HierarchicalManualSection section : sections) {
            if (title.equals(section.getTitle())) {
                return section;
            }
            HierarchicalManualSection foundSection = findSectionByTitle(section.getChildren(), title);
            if (foundSection != null) {
                return foundSection;
            }
        }
        return null;
    }

    private void expandParentChapters(HierarchicalManualSection targetSection) {
        if (adapter != null && moduleData != null && moduleData.getHierarchicalManualSections() != null) {
            // 🔥 批量操作：先折叠所有，再展开路径，最后一次性刷新
            collapseAllChapters();
            if (targetSection != null) {
                HierarchicalManualSection topParent = findTopLevelParent(
                        moduleData.getHierarchicalManualSections(), targetSection);
                if (topParent != null) {
                    topParent.setExpanded(true);
                    expandPathToSection(topParent, targetSection);
                }
            }

            // 🔥 只刷新一次，移除 requestLayout() 让 RecyclerView 自己处理
            adapter.refreshFlattenedSectionsWithoutResetSelected();
        }
    }

    // 🔥 新增：禁用 RecyclerView 滚动动画
    private void disableRecyclerViewScrollAnimation() {
        if (recyclerView != null) {
            recyclerView.setHasFixedSize(true);
            recyclerView.setItemAnimator(null);
            recyclerView.setLayoutFrozen(true);
        }
    }

    // 🔥 新增：恢复 RecyclerView 滚动动画
    private void enableRecyclerViewScrollAnimation() {
        if (recyclerView != null) {
            recyclerView.setLayoutFrozen(false);
        }
    }

    private void collapseAllChapters() {
        if (moduleData != null && moduleData.getHierarchicalManualSections() != null) {
            for (HierarchicalManualSection section : moduleData.getHierarchicalManualSections()) {
                collapseSectionRecursively(section);
            }
        }
    }

    private void collapseSectionRecursively(HierarchicalManualSection section) {
        if (section != null) {
            section.setExpanded(false);
            if (section.getChildren() != null) {
                for (HierarchicalManualSection child : section.getChildren()) {
                    collapseSectionRecursively(child);
                }
            }
        }
    }

    private HierarchicalManualSection findTopLevelParent(List<HierarchicalManualSection> topLevelSections, HierarchicalManualSection targetSection) {
        if (topLevelSections == null || targetSection == null) return null;
        for (HierarchicalManualSection topLevel : topLevelSections) {
            if (isSectionInHierarchy(topLevel, targetSection)) {
                return topLevel;
            }
        }
        return null;
    }

    private boolean isSectionInHierarchy(HierarchicalManualSection parentSection, HierarchicalManualSection targetSection) {
        if (parentSection == null || targetSection == null) return false;
        if (parentSection.equals(targetSection)) {
            return true;
        }
        if (parentSection.getChildren() != null) {
            for (HierarchicalManualSection child : parentSection.getChildren()) {
                if (isSectionInHierarchy(child, targetSection)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean expandPathToSection(HierarchicalManualSection currentSection, HierarchicalManualSection targetSection) {
        if (currentSection == null || targetSection == null) return false;
        if (currentSection.equals(targetSection)) {
            return true;
        }
        if (currentSection.getChildren() != null) {
            for (HierarchicalManualSection child : currentSection.getChildren()) {
                if (expandPathToSection(child, targetSection)) {
                    currentSection.setExpanded(true);
                    return true;
                }
            }
        }
        return false;
    }

    public void navigateToEnergyCenter() {
        String energyCenterPath = "userguide/content/n50ai_om_101101.html";
        hasNavigatedToEnergyCenter = true;

        if (webView != null) {
            webView.postDelayed(() -> loadH5Page(energyCenterPath), 30);
        } else {
            loadH5Page(energyCenterPath);
        }

        if (webView != null) {
            webView.postDelayed(() -> {
                if (isAdded() && getActivity() != null && adapter != null) {
                    boolean isExtendedRange = CarSystemUtils.isExtendedRangeVehicle();
                    int targetPosition = -1;
                    String parentTitle = "智慧出行";
                    String childTitle = isExtendedRange ? "能量中心" : "充电中心";

                    targetPosition = adapter.findSectionPositionByTitle(parentTitle, childTitle);
                    if (targetPosition == -1 && !isExtendedRange) {
                        String backupTitle = "充电指南";
                        targetPosition = adapter.findSectionPositionByTitle(parentTitle, backupTitle);
                        if (targetPosition != -1) {
                            childTitle = backupTitle;
                        }
                    }
                    if (targetPosition == -1) {
                        targetPosition = findSectionPositionDirectly(childTitle);
                    }
                    if (targetPosition != -1) {
                        HierarchicalManualSection s = adapter.getItem(targetPosition);
                        adapter.setSelectedSection(s);
                        currentSelectedSection = s;

                        scrollToPositionAndCenter(targetPosition);
                    }
                }
            }, 50);
        }
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Log.d("UserManualFragment", "Configuration changed: updating UI for new theme mode");

        final Parcelable recyclerViewState;
        RecyclerView navRecyclerView = getView().findViewById(R.id.rvManualNav);
        if (navRecyclerView != null && navRecyclerView.getLayoutManager() != null) {
            recyclerViewState = navRecyclerView.getLayoutManager().onSaveInstanceState();
        } else {
            recyclerViewState = null;
        }

        int currentNightMode = newConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDarkMode = currentNightMode == Configuration.UI_MODE_NIGHT_YES;

        if (getView() != null) {
            getView().post(() -> {
                if (llManualNav != null) {
                    llManualNav.setBackgroundDrawable(
                            ContextCompat.getDrawable(requireContext(), R.drawable.bg_white_radio20)
                    );
                }

                if (bg_content != null) {
                    bg_content.setBackgroundDrawable(
                            ContextCompat.getDrawable(requireContext(), R.drawable.bg_white_radio20)
                    );
                }

                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
            });
        }

        if (currentNightMode == Configuration.UI_MODE_NIGHT_YES ||
                currentNightMode == Configuration.UI_MODE_NIGHT_NO) {
            updateWebViewTheme();

            if (webView != null && webView.getUrl() != null) {
                applyThemeToWebContent();
                Log.d(TAG, "Theme reapplied to WebView content");
            }

            if (adapter != null) {
                adapter.refreshFlattenedSections();

                if (currentSelectedSection != null) {
                    expandParentChapters(currentSelectedSection);
                    adapter.refreshFlattenedSections();

                    int pos = adapter.getPosition(currentSelectedSection);
                    if (pos != -1) {
                        adapter.setSelectedSection(currentSelectedSection);
                        scrollToPositionAndCenter(pos);
                    }
                }

                if (navRecyclerView != null && adapter != null) {
                    final String webViewHtmlPath = webView != null ? webView.getUrl() : null;
                    navRecyclerView.post(() -> {
                        if (moduleData != null && moduleData.getHierarchicalManualSections() != null && webViewHtmlPath != null) {
                            try {
                                String fileName = webViewHtmlPath.replaceFirst(".*[\\/]", "");
                                if (fileName.contains("?")) fileName = fileName.split("\\?")[0];

                                String sectionTitle = findSectionTitleByFileName(moduleData.getHierarchicalManualSections(), fileName);
                                if (sectionTitle != null) {
                                    HierarchicalManualSection section = findSectionByTitle(moduleData.getHierarchicalManualSections(), sectionTitle);
                                    if (section != null) expandParentChapters(section);

                                    int position = adapter.findSectionPositionByTitle(null, sectionTitle);
                                    if (position != -1) {
                                        adapter.setSelectedSection(adapter.getItem(position));
                                        if (recyclerViewState != null) {
                                            if (navRecyclerView.getLayoutManager() != null) {
                                                navRecyclerView.getLayoutManager().onRestoreInstanceState(recyclerViewState);
                                            }
                                        } else {
                                            scrollToPositionAndCenter(position);
                                        }
                                    }
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "Theme change restore error", e);
                            }
                        }
                    });
                }
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        hasOpenedDetailDeepLink = false;
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
    }

    public void navigateBySearchTitle(String title) {
        if (TextUtils.isEmpty(title)) return;

        // 🔥 清除 pending deepLink 标志
        if (pendingDeepLinkPath != null && !pendingDeepLinkPath.isEmpty()) {
            Log.d(TAG, "🔥 Clearing pendingDeepLinkPath in navigateBySearchTitle: " + pendingDeepLinkPath);
            pendingDeepLinkPath = null;
        }

        String cleanTitle = title.replace("*", "").trim();

        if (!isListReady || adapter == null || recyclerView == null) {
            pendingTitle = title;
            if (recyclerView != null) {
                recyclerView.postDelayed(() -> {
                    if (isListReady && adapter != null) {
                        navigateBySearchTitle(title);
                    }
                }, 50);
            }
            return;
        }

        // 🔥 优先用 Fragment 自己的 moduleData 搜索，不依赖 DataRepository
        // 避免系统语言切换时 DataRepository 初始化时序差异导致搜索失败
        HierarchicalManualSection target = null;
        if (moduleData != null && moduleData.getHierarchicalManualSections() != null) {
            target = findSectionByTitle(moduleData.getHierarchicalManualSections(), cleanTitle);
        }
        if (target == null) {
            target = findSectionByFuzzyTitle(cleanTitle);
        }

        if (target == null) {
            loadDefaultHomePage();
            return;
        }

        boolean isAlreadyExpanded = target.isExpanded();

        if (isAlreadyExpanded) {
            HierarchicalManualSection previouslySelected = currentSelectedSection;
            target.setExpanded(false);
            adapter.refreshFlattenedSectionsWithoutResetSelected();
            if (previouslySelected != null) {
                adapter.setSelectedSection(previouslySelected);
                currentSelectedSection = previouslySelected;
            }
            recyclerView.postDelayed(() -> {
                int pos = adapter.findPositionByTitle(cleanTitle);
                if (pos >= 0) {
                    scrollToPositionAndCenter(pos);
                }
            }, 50);
            return;
        }

        expandParentChapters(target);

        if ("container".equals(target.getType()) && target.hasChildren()) {
            target.setExpanded(true);
            adapter.refreshFlattenedSectionsWithoutResetSelected();
        }

        final HierarchicalManualSection finalTarget = target;

        recyclerView.postDelayed(() -> {
            int pos = adapter.findPositionByTitle(finalTarget.getTitle());
            if (pos < 0) return;

            HierarchicalManualSection s = adapter.getItem(pos);

            if ("container".equals(finalTarget.getType())) {
                scrollToPositionAndCenter(pos);
            } else {
                adapter.setSelectedSection(s);
                currentSelectedSection = s;

                scrollToPositionAndCenter(pos);

                recyclerView.postDelayed(() -> {
                    loadH5Page(finalTarget.getH5Path());
                }, 1);
            }
        }, 1);
    }

    public void navigateBySearchResult(HierarchicalManualSection target) {
        if (target == null || adapter == null || recyclerView == null) return;
        adapter.expandToSection(target);
        adapter.refreshFlattenedSectionsWithoutResetSelected();
        recyclerView.post(() -> {
            int pos = adapter.getPosition(target);
            if (pos >= 0) {
                scrollToPositionAndCenter(pos);
                adapter.simulateClick(target);
            }
        });
    }

    private void saveRecyclerViewPosition() {
        LinearLayoutManager lm =
                (LinearLayoutManager) recyclerView.getLayoutManager();
        if (lm == null) return;

        keepFirstVisiblePos = lm.findFirstVisibleItemPosition();
        View firstView = lm.findViewByPosition(keepFirstVisiblePos);
        if (firstView != null) {
            keepFirstVisibleOffset = firstView.getTop();
        }
    }

    /**
     * 🔥 重写了极高鲁棒性的居中逻辑
     * 解决了 Offset=0 导致高亮项刚好在顶部被阴影和 Padding 遮挡到屏幕外的问题。
     */
    private void scrollToPositionAndCenter(int position) {
        if (recyclerView == null || position < 0) return;

        recyclerView.post(() -> {
            LinearLayoutManager lm = (LinearLayoutManager) recyclerView.getLayoutManager();
            if (lm == null) return;

            int recyclerHeight = recyclerView.getHeight();
            // 防止由于未测量完毕导致高度获取为 0 而定位失败
            if (recyclerHeight == 0) {
                recyclerView.postDelayed(() -> scrollToPositionAndCenter(position), 30);
                return;
            }

            // 估算单个 item 的高度。如果是动态渲染完毕的则精确获取。
            int itemHeight = (int) (60 * getResources().getDisplayMetrics().density);
            View child = lm.findViewByPosition(position);
            if (child != null) {
                itemHeight = child.getHeight();
            }

            // 通过高度算出能够完全居中在屏幕内部的安全 Offset
            int offset = (recyclerHeight - itemHeight) / 2;

            // 确保终止多余手势
            recyclerView.stopScroll();
            lm.scrollToPositionWithOffset(position, Math.max(0, offset));
            Log.d(TAG, "scrollToPositionAndCenter: 成功居中定位至位置 " + position + "，偏移量: " + offset);
        });
    }

    private boolean webViewFrozen = false;

    private void freezeWebView() {
        if (webView == null || webViewFrozen) return;
        webViewFrozen = true;
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            webView.suppressLayout(true);
        }
    }

    private void unfreezeWebView() {
        if (webView == null || !webViewFrozen) return;
        webViewFrozen = false;
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            webView.suppressLayout(false);
        }
    }

    private HierarchicalManualSection findSectionByFuzzyTitle(String cleanTitle) {
        if (TextUtils.isEmpty(cleanTitle) || moduleData == null) return null;

        HierarchicalManualSection exactMatch = findRecursively(moduleData.getHierarchicalManualSections(), cleanTitle);
        if (exactMatch != null) return exactMatch;

        HierarchicalManualSection containsMatch = findByContains(moduleData.getHierarchicalManualSections(), cleanTitle);
        if (containsMatch != null) return containsMatch;

        HierarchicalManualSection prefixMatch = findByPrefix(moduleData.getHierarchicalManualSections(), cleanTitle);
        if (prefixMatch != null) return prefixMatch;

        return null;
    }

    private HierarchicalManualSection findRecursively(List<HierarchicalManualSection> sections, String title) {
        if (sections == null) return null;
        for (HierarchicalManualSection section : sections) {
            if (title.equals(section.getTitle())) {
                return section;
            }
            HierarchicalManualSection found = findRecursively(section.getChildren(), title);
            if (found != null) return found;
        }
        return null;
    }

    private HierarchicalManualSection findByContains(List<HierarchicalManualSection> sections, String keyword) {
        if (sections == null) return null;
        for (HierarchicalManualSection section : sections) {
            if (section.getTitle() != null && section.getTitle().contains(keyword)) {
                return section;
            }
            HierarchicalManualSection found = findByContains(section.getChildren(), keyword);
            if (found != null) return found;
        }
        return null;
    }

    private HierarchicalManualSection findByPrefix(List<HierarchicalManualSection> sections, String prefix) {
        if (sections == null) return null;
        for (HierarchicalManualSection section : sections) {
            if (section.getTitle() != null && section.getTitle().startsWith(prefix)) {
                return section;
            }
            HierarchicalManualSection found = findByPrefix(section.getChildren(), prefix);
            if (found != null) return found;
        }
        return null;
    }

    public void navigateByChapterCode(String chapterCode) {
        if (TextUtils.isEmpty(chapterCode)) return;

        // 🔥 清除 pending deepLink 标志
        if (pendingDeepLinkPath != null && !pendingDeepLinkPath.isEmpty()) {
            Log.d(TAG, "🔥 Clearing pendingDeepLinkPath in navigateByChapterCode: " + pendingDeepLinkPath);
            pendingDeepLinkPath = null;
        }

        HierarchicalManualSection targetSection = findSectionByChapterCode(moduleData.getHierarchicalManualSections(), chapterCode);
        if (targetSection != null) {
            expandParentChapters(targetSection);

            recyclerView.postDelayed(() -> {
                int pos = adapter.findPositionByTitle(targetSection.getTitle());
                if (pos >= 0) {
                    HierarchicalManualSection s = adapter.getItem(pos);
                    adapter.setSelectedSection(s);
                    currentSelectedSection = s;
                    scrollToPositionAndCenter(pos);
                    recyclerView.postDelayed(() -> {
                        loadH5Page(s.getH5Path());
                    }, 50);
                }
            }, 80);
        } else {
            loadDefaultHomePage();
        }
    }

    public void navigateByPath(String path) {
        if (TextUtils.isEmpty(path)) return;
        if (path.endsWith(".html")) {
            loadAndSelectByHtmlPath(path);
            return;
        }
        navigateBySearchTitle(path);
    }

    public void navigateByFNum(String fNum, String type) {
        if (TextUtils.isEmpty(fNum)) return;

        if (fNum.startsWith("SF-0400600_")) {
            String chapterCode = fNum.substring("SF-0400600_".length());

            HierarchicalManualSection targetSection = findSectionByChapterCode(moduleData.getHierarchicalManualSections(), chapterCode);
            if (targetSection != null) {
                expandParentChapters(targetSection);

                recyclerView.postDelayed(() -> {
                    int pos = adapter.findPositionByTitle(targetSection.getTitle());
                    if (pos >= 0) {
                        HierarchicalManualSection s = adapter.getItem(pos);
                        adapter.setSelectedSection(s);
                        currentSelectedSection = s;
                        scrollToPositionAndCenter(pos);
                        recyclerView.postDelayed(() -> {
                            loadH5Page(s.getH5Path());
                        }, 50);
                    }
                }, 80);
            } else {
                loadDefaultHomePage();
            }

        } else if (fNum.startsWith("SF-10044789_")) {
            String subCode = fNum.substring("SF-10044789_".length());

            if ("f6507".equals(subCode)) {
                Log.d(TAG, "Navigate to highlight function");
            } else if ("f6508".equals(subCode)) {
                Log.d(TAG, "Navigate to voice skill");
            } else if ("f6509".equals(subCode)) {
                loadDefaultHomePage();
            }
        } else {
            loadDefaultHomePage();
        }
    }

    private HierarchicalManualSection findSectionByChapterCode(List<HierarchicalManualSection> sections, String chapterCode) {
        if (sections == null || chapterCode == null) return null;

        for (HierarchicalManualSection section : sections) {
            if (section.getH5Path() != null && section.getH5Path().contains(chapterCode)) {
                return section;
            }
            HierarchicalManualSection found = findSectionByChapterCode(section.getChildren(), chapterCode);
            if (found != null) return found;
        }
        return null;
    }

    private String getFirstTopicH5Path() {
        if (moduleData == null) {
            return null;
        }

        List<HierarchicalManualSection> sections = moduleData.getHierarchicalManualSections();
        if (sections == null || sections.isEmpty()) {
            return null;
        }

        for (HierarchicalManualSection section : sections) {
            String path = findFirstTopicInTree(section);
            if (path != null) {
                return path;
            }
        }
        return null;
    }

    private String findFirstTopicInTree(HierarchicalManualSection section) {
        if (section == null) return null;

        if (section.isLeaf()) {
            return section.getH5Path();
        }

        if (section.hasChildren()) {
            for (HierarchicalManualSection child : section.getChildren()) {
                String path = findFirstTopicInTree(child);
                if (path != null) {
                    return path;
                }
            }
        }
        return null;
    }

    public void refreshData() {
        if (!isAdded() || getContext() == null) return;

        String lastH5Path = (currentSelectedSection != null) ? currentSelectedSection.getH5Path() : null;
        String tempFileName = (lastH5Path != null && lastH5Path.contains("/"))
                ? lastH5Path.substring(lastH5Path.lastIndexOf("/") + 1) : null;
        if (tempFileName != null && tempFileName.contains("?")) {
            tempFileName = tempFileName.split("\\?")[0];
        }
        final String lastFileName = tempFileName;

        DataRepository repository = DataRepository.getInstance(requireContext());
        List<ModuleData> moduleDataList = repository.getModuleDataList();

        if (moduleDataList != null && !moduleDataList.isEmpty()) {
            for (ModuleData data : moduleDataList) {
                if (data.getModuleType() == ModuleType.USER_MANUAL) {
                    if (data == moduleData && hasOpenedDetailDeepLink && isExplicitNavigationInFlight()) {
                        return;
                    }
                    this.moduleData = data;
                    break;
                }
            }

            if (adapter != null && moduleData != null) {
                adapter.setNewData(moduleData.getHierarchicalManualSections());

                if (lastFileName != null) {
                    recyclerView.post(() -> {
                        // 🔥 守卫必须放在 lambda 内部：
                        //    refreshData() 往往在"搜索跳转"之前就被 onResume 调用，
                        //    提交那一刻标志还没置位，放在外面拦不住，lambda 真正执行时才是正确时机。
                        final String staleCheckFileName = lastFileName;
                        if (isExplicitNavigationInFlight()) {
                            Log.d(TAG, "refreshData: 指定页面跳转进行中，跳过旧状态重新导航，避免覆盖目标页");
                            return;
                        }
                        navigateByH5FileName(staleCheckFileName);
                    });
                }
            }
        }

        // 🔥 HTML 文件名带语言后缀（如 n80ks_om_010101_zh.html / _en.html），
        // 不能直接重载旧 URL——那还是旧语言的文件。
        // lastFileName 命中时上面的 navigateByH5FileName 已加载新语言页面；
        // 未命中（currentSelectedSection 为空）时回退到新语言的默认首页。
        if (lastFileName == null && !hasPendingDetailDeepLink()
                && !isExplicitNavigationInFlight() && webView != null) {
            loadDefaultHomePage();
        }
    }

    private void navigateByH5FileName(String fileName) {
        if (moduleData == null || TextUtils.isEmpty(fileName)) return;

        HierarchicalManualSection targetSection = findSectionByFileName(moduleData.getHierarchicalManualSections(), fileName);

        if (targetSection != null) {
            expandParentChapters(targetSection);
            this.currentSelectedSection = targetSection;
            adapter.setSelectedSection(targetSection);
            loadH5Page(targetSection.getH5Path());

            int pos = adapter.findPositionBySection(targetSection);
            if (pos != -1) {
                scrollToPositionAndCenter(pos);
            }
        }
    }

    /** 标记一次"指定页面"导航开始（搜索结果 / deepLink / 按文件名跳转） */
    private void markExplicitNavigation() {
        isExplicitNavigationPending = true;
        explicitNavigationStartMs = System.currentTimeMillis();
    }

    /** 指定页面导航是否仍在进行中。
     *  只用超时兜底解除（不在 onPageFinished 里解除）：
     *  目标页往往几十毫秒就加载完，但 refreshData() 那些"旧状态"的 lambda 还在消息队列里排队，
     *  提前解除会正好漏掉它们，导致目标页被覆盖。 */
    private boolean isExplicitNavigationInFlight() {
        if (!isExplicitNavigationPending) return false;
        if (System.currentTimeMillis() - explicitNavigationStartMs > EXPLICIT_NAV_TIMEOUT_MS) {
            isExplicitNavigationPending = false;
            return false;
        }
        return true;
    }

    private HierarchicalManualSection findSectionByFileName(List<HierarchicalManualSection> sections, String fileName) {
        if (sections == null) return null;
        String targetBase = normalizeManualFileName(fileName);
        for (HierarchicalManualSection section : sections) {
            if (section.getH5Path() != null) {
                String sectionFile =
                        section.getH5Path().substring(section.getH5Path().lastIndexOf("/") + 1);
                String sectionBase = normalizeManualFileName(sectionFile);
                if (targetBase.equals(sectionBase)) {
                    return section;
                }
            }
            HierarchicalManualSection childHit =
                    findSectionByFileName(section.getChildren(), fileName);
            if (childHit != null) return childHit;
        }
        return null;
    }

    private String normalizeManualFileName(String fileName) {
        if (TextUtils.isEmpty(fileName)) return fileName;
        fileName = fileName.replace(".html", "");
        int index = fileName.lastIndexOf("_");
        if (index > 0) {
            fileName = fileName.substring(0, index);
        }
        return fileName;
    }

    private void loadDefaultHomePage() {
        String firstTopicPath = getFirstTopicH5Path();
        if (firstTopicPath == null || firstTopicPath.isEmpty()) {
            boolean isExtendedRange = CarSystemUtils.isExtendedRangeVehicle();
//            String resourceFolder = isExtendedRange ? "N50AS" : "userguide";
            String resourceFolder = "userguide";
            firstTopicPath = resourceFolder + "/content/n80ks_om_010101.html";
        }

        int currentNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDarkMode = currentNightMode == Configuration.UI_MODE_NIGHT_YES;

        String defaultUrl = "file:///android_asset/" + firstTopicPath + "?onModeChanged=" + (isDarkMode ? 1 : 0);

        if (webView != null) {
            webView.loadUrl(defaultUrl);
        }

        if (adapter != null && recyclerView != null && moduleData != null) {
            HierarchicalManualSection first = adapter.getItemCount() > 0 ? adapter.getItem(0) : null;
            if (first != null) {
                adapter.setSelectedSection(first);
                currentSelectedSection = first;
                adapter.notifyDataSetChanged();
                scrollToPositionAndCenter(0);
            }
        }
    }
    private boolean hasPendingDetailDeepLink() {
        return getActivity() instanceof MainActivity
                && ((MainActivity) getActivity()).hasPendingDetailDeepLink();
    }

    /**
     * 判断当前是否有待执行的跳转指令。
     * 覆盖两个通道：
     *  1. searchResultPath —— Fragment args 传入（搜索结果）
     *  2. MainActivity.pendingManualTitle —— ADB/deepLink 冷启动
     */
    private boolean hasPendingNavigation() {
        if (hasOpenedDetailDeepLink || hasPendingDetailDeepLink()) return true;
        if (!TextUtils.isEmpty(searchResultPath)) return true;
        if (!TextUtils.isEmpty(pendingTitle)) return true;
        // 🔥 deepLink: 如果有 pending deepLink 路径，视为有导航指令
        if (pendingDeepLinkPath != null && !pendingDeepLinkPath.isEmpty()) return true;
        if (hasHandledDeepLink) return true;
        if (getActivity() instanceof MainActivity) {
            String mp = ((MainActivity) getActivity()).getPendingManualTitle(); // 只读，不清除
            if (!TextUtils.isEmpty(mp)) return true;
        }
        return false;
    }

}