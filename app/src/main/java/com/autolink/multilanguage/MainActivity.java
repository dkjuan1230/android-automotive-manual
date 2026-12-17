package com.autolink.multilanguage;

import static com.autolink.manual.util.Constants.TAG_DEFAULT;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.autolink.manual.fragment.DetailFragment;
import com.autolink.manual.fragment.HighLightFragment;
import com.autolink.manual.fragment.UserManualFragment;
import com.autolink.manual.fragment.VoiceSkillFragment;
import com.autolink.manual.model.FunctionCard;
import com.autolink.manual.model.ModuleData;
import com.autolink.manual.repository.DataRepository;
import com.autolink.manual.util.StatusBarUtil;
import com.autolink.manual.util.VoiceSearchHelper;
import com.autolink.manual.view.TitleButton;

import java.util.List;
import java.util.Locale;

public class MainActivity extends BaseActivity {
    private static final String TAG = TAG_DEFAULT;
    private ViewPager2 viewPager2;
    private View container;
    private ImageView searchIcon;
    //    private TitleButton tbQuickStart;
    private TitleButton tbHighlight;
    private TitleButton tbVoiceSkill;
    private TitleButton tbUserManual;
    private String pendingSearchKeyword = null;
    private boolean navigateToEnergyCenter = false;
    private DetailFragment detailFragment;
    private String pendingManualTitle;
    private String pendingDetailDeepLink;
    private Runnable pendingNavigateRunnable = null;
    // 🔥 deepLink 立即导航：Fragment 就绪后立即执行，不等 500ms
    private String pendingDeepLinkFNum = null;
    private boolean pendingDeepLinkIsHtmlFilename = false;
    private boolean pendingDeepLinkIsChapterCode = false;
    // 🔥 标志位：防止双重执行（onUserManualFragmentCreated 和 200ms runnable 互斥）
    private boolean deepLinkNavigationExecuted = false;
    private static final String TAG_VOICE_DETAIL = "VOICE_DETAIL";
    private boolean showingDetail = false;
    private boolean justReturnedFromDetail = false;
    // 🔥 deepLink type 参数：type=5 表示合作方 app 跳转，返回直接退出
    private int mDeepLinkType = -1;
    // 🔥 追踪用户是否手动切换过 tab（如果切换过，返回逻辑恢复为 type≠5）
    private boolean mUserManuallySwitchedTab = false;
    // ================= 🔥 新增: ADB语言切换广播 =================
    private static final String ACTION_SWITCH_LANGUAGE = "com.autolink.multilanguage.action.SWITCH_LANGUAGE";
    public String getPendingManualTitle() {
        return pendingManualTitle;
    }
    private final BroadcastReceiver languageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_SWITCH_LANGUAGE.equals(intent.getAction())) {
                String lang = intent.getStringExtra("lang");
                if (lang != null && !lang.isEmpty()) {
                    Log.d(TAG, "🔥 Received ADB language switch broadcast: " + lang);
                    updateAppLocale(lang); // 1. 强制修改 App 上下文的语言
                    performLanguageRefresh(); // 2. 触发 UI 刷新
                }
            }
        }
    };

    private void updateAppLocale(String lang) {
        Locale locale = new Locale(lang);
        Locale.setDefault(locale);

        // 更新 Activity 的 Locale
        Configuration config = new Configuration(getResources().getConfiguration());
        config.setLocale(locale);
        getResources().updateConfiguration(config, getResources().getDisplayMetrics());

        // 更新 Application 的 Locale (DataRepository 中使用的是 application context)
        Configuration appConfig = new Configuration(getApplicationContext().getResources().getConfiguration());
        appConfig.setLocale(locale);
        getApplicationContext().getResources().updateConfiguration(appConfig, getApplicationContext().getResources().getDisplayMetrics());
    }

    private void performLanguageRefresh() {
        // ⭐检测语言变化并刷新 Repository
        DataRepository repository = DataRepository.getInstance(this);
        List<ModuleData> moduleDataList = repository.getModuleDataList();

        refreshTitleButtons();
        
        // 🔥 更新顶部标签文本以响应语言变化
        updateTopLabel();

        // ⭐分别通知各个已创建的 Fragment 刷新自身内容

        // 1. 刷新用户手册
        UserManualFragment manualFragment = getUserManualFragment();
        if (manualFragment != null) {
            manualFragment.refreshData();
        }

        // 2. 刷新语音技能
        VoiceSkillFragment voiceSkillFragment = getVoiceSkillFragment();
        if (voiceSkillFragment != null) {
            voiceSkillFragment.refreshData();
        }

        // 3. 刷新亮点功能
        HighLightFragment highLightFragment = getHighLightFragment();
        if (highLightFragment != null) {
            highLightFragment.refreshData();
        }
    }
    // =========================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 初始化控件
        viewPager2 = findViewById(R.id.view_pager);
        container = findViewById(R.id.container);
        searchIcon = findViewById(R.id.iv_search);
        tbHighlight = findViewById(R.id.tb_highlight);
        tbVoiceSkill = findViewById(R.id.tb_voice_skill);
        tbUserManual = findViewById(R.id.tb_user_manual);

        StatusBarUtil.setColor(this, getColor(R.color.color_statue_bar));

        if (savedInstanceState != null) {
            // 🔥 状态一致性：BaseActivity 会丢弃体积超限的 Fragment 状态（见 BaseActivity#onSaveInstanceState），
            //    这种情况下 DETAIL_FRAGMENT 并没有被恢复出来；若仍按 showingDetail=true 把 ViewPager2 隐藏掉，
            //    就会留下一个空白的 container（有壳无内容）。这里以"Fragment 是否真的恢复了"为准。
            boolean savedShowingDetail = savedInstanceState.getBoolean("showingDetail", false);
            boolean detailRestored = savedShowingDetail
                    && getSupportFragmentManager().findFragmentByTag("DETAIL_FRAGMENT") != null;
            if (savedShowingDetail != detailRestored) {
                Log.w(TAG, "state mismatch: showingDetail=" + savedShowingDetail
                        + ", detail fragment restored=" + detailRestored
                        + " -> fall back to user manual page");
            }
            showingDetail = detailRestored;

            if (showingDetail) {
                viewPager2.setVisibility(View.GONE);
                container.setVisibility(View.VISIBLE);
            }
        }

        // 搜索图标点击事件
        searchIcon.setOnClickListener(v -> {
            Intent intent = new Intent(this, SearchActivity.class);
            searchLauncher.launch(intent);
        });

        // Register the target before the adapter can create the manual view.
        boolean hasDetailDeepLink = queueDetailDeepLink(getIntent());

        // 获取所有模块的数据列表
        List<ModuleData> moduleDataList = DataRepository.getInstance(this).getModuleDataList();
        Log.d(TAG, "Module count: " + moduleDataList.size());

        // 设置ViewPager2适配器
        viewPager2.setAdapter(new FragmentStateAdapter(this) {
            @Override
            public int getItemCount() {
                return moduleDataList.size();
            }

            @Override
            public Fragment createFragment(int position) {
                // 🔥 语言切换后 DataRepository 会重建列表对象，
                // 这里必须实时取最新数据，避免用 onCreate 时捕获的旧语言 moduleData 重建 Fragment
                List<ModuleData> latestList = DataRepository.getInstance(MainActivity.this).getModuleDataList();
                ModuleData moduleData = latestList.get(position);
                switch (moduleData.getModuleType()) {
                    case QUICK_START:
                    case HIGHLIGHT:
                        return HighLightFragment.newInstance(moduleData);
                    case VOICE_SKILL:
                        return VoiceSkillFragment.newInstance(moduleData);
                    case USER_MANUAL:
                        return UserManualFragment.newInstance(moduleData);
                    default:
                        return HighLightFragment.newInstance(moduleData);
                }
            }
        });
        viewPager2.setOffscreenPageLimit(moduleDataList.size());
        // 禁用ViewPager2的滑动功能，只允许通过按钮点击切换页面
        viewPager2.setUserInputEnabled(false);

        // 🔥 亮点功能已隐藏，禁用按钮点击（布局中已设置 visibility="gone"）
        // tbHighlight.setOnClickListener(v -> {
        //     Log.d(TAG, "Highlight button clicked");
        //     mUserManuallySwitchedTab = true;
        //     mDeepLinkType = -1;
        //     viewPager2.setCurrentItem(0);
        // });

        tbVoiceSkill.setOnClickListener(v -> {
            Log.d(TAG, "Voice skill button clicked");
            mUserManuallySwitchedTab = true;
            mDeepLinkType = -1;
            viewPager2.setCurrentItem(1);
        });

        tbUserManual.setOnClickListener(v -> {
            Log.d(TAG, "User manual button clicked");
            mUserManuallySwitchedTab = true;
            mDeepLinkType = -1;
            viewPager2.setCurrentItem(2);
        });

        // 添加ViewPager2页面切换监听器
        viewPager2.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                updateTabSelection(position);
            }
        });

        // 🔥 初始显示语音技能模块（亮点功能已隐藏，从 tab 1 开始）
        // 使用 false 禁用初始滑动动画，避免从 tab 0 滑到 tab 1
        int initialPage = hasDetailDeepLink ? 2 : 1;
        viewPager2.setCurrentItem(initialPage, false);
        updateTabSelection(initialPage);

        // 处理初始启动时的参数
        if (!hasDetailDeepLink) {
            handleFullScreenReturn(getIntent());
        }

        // 🔥 新增：注册语言切换广播
        IntentFilter filter = new IntentFilter(ACTION_SWITCH_LANGUAGE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(languageReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(languageReceiver, filter);
        }
    }

    /**
     * 🔥 首页输入法兜底（同步 N60AS 3ef3d65）：确保首页不显示软键盘。
     *
     * 背景：MainActivity 内没有任何输入框，但上游页面（SearchActivity）用
     * toggleSoftInput(SHOW_FORCED) 弹过键盘后可能存在"强制可见"状态残留，
     * 窗口重新获焦时被系统重新弹出键盘（N60AS 实车 9/13 复现，本工程同款）。
     *
     * 处理：获焦时先声明本窗口"从不自动弹"，再延迟兜底收起一次。
     * 只作用于 MainActivity 自身窗口，不改变 SearchActivity 的弹出逻辑。
     *
     * 延迟任务保存为成员变量并在 onDestroy 中移除，避免销毁后仍持有 Activity 引用。
     */
    private Runnable mHideImeRunnable;

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) return;

        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                        | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);

        if (mHideImeRunnable != null) {
            getWindow().getDecorView().removeCallbacks(mHideImeRunnable);
            mHideImeRunnable = null;
        }

        // 延迟兜底：时序为"窗口获焦 → 系统自动 show 键盘（约 0.4~0.5s）"，
        // 等系统动作结束后再收一次，双保险。
        mHideImeRunnable = () -> {
            if (isFinishing() || isDestroyed()) return;
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm == null) return;
            View focus = getCurrentFocus();
            if (focus != null && focus.getWindowToken() != null) {
                imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            }
        };
        getWindow().getDecorView().postDelayed(mHideImeRunnable, 300);
    }

    @Override
    protected void onDestroy() {
        // 🔥 移除尚未触发的输入法兜底任务，避免销毁后仍持有 Activity 引用
        if (mHideImeRunnable != null) {
            getWindow().getDecorView().removeCallbacks(mHideImeRunnable);
            mHideImeRunnable = null;
        }
        super.onDestroy();
        try {
            unregisterReceiver(languageReceiver); // 🔥 注销广播防止内存泄漏
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 显示详情页时调用
    public void showDetailFragment(Fragment fragment) {
        showingDetail = true;

        // 只显示 container，隐藏 ViewPager2
        viewPager2.setVisibility(View.GONE);
        container.setVisibility(View.VISIBLE);

        // replace 并 addToBackStack
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container, fragment, "DETAIL_FRAGMENT")
                .addToBackStack("DETAIL_FRAGMENT")
                .commit();
    }


    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (queueDetailDeepLink(intent)) {
            viewPager2.setCurrentItem(2, false);
            UserManualFragment fragment = getUserManualFragment();
            if (fragment != null) {
                dispatchDetailDeepLink(fragment);
            }
            return;
        }
        handleFullScreenReturn(intent);
    }

    private boolean queueDetailDeepLink(Intent intent) {
        android.net.Uri uri = intent == null ? null : intent.getData();
        if (uri == null || !"dhtipslangu".equals(uri.getScheme())
                || !"com.dhstapp.guide".equals(uri.getHost())
                || !"/detail".equals(uri.getPath())) {
            return false;
        }

        String target = uri.getQueryParameter("fNum");
        if (TextUtils.isEmpty(target)) {
            target = uri.getQueryParameter("funNum");
        }
        if (TextUtils.isEmpty(target) || target.startsWith("SF-0400600_")
                || target.startsWith("SF-10044789_") || target.startsWith("SF-1006666_")) {
            return false;
        }

        if (pendingNavigateRunnable != null) {
            viewPager2.removeCallbacks(pendingNavigateRunnable);
            pendingNavigateRunnable = null;
        }
        pendingDeepLinkFNum = null;
        UserManualFragment.pendingDeepLinkPath = null;
        pendingDetailDeepLink = target;

        try {
            mDeepLinkType = Integer.parseInt(uri.getQueryParameter("type"));
        } catch (NumberFormatException e) {
            mDeepLinkType = -1;
        }
        return true;
    }

    public boolean hasPendingDetailDeepLink() {
        return pendingDetailDeepLink != null;
    }

    private boolean dispatchDetailDeepLink(UserManualFragment fragment) {
        if (pendingDetailDeepLink == null || !fragment.openDetailDeepLink(pendingDetailDeepLink)) {
            return false;
        }
        pendingDetailDeepLink = null;
        return true;
    }

    private void handleFullScreenReturn(Intent intent) {
        if (intent == null) return;

        // ================= 🔥 NEW Huawei deepLink =================
        String dataString = intent.getDataString();
        if (dataString != null && (dataString.startsWith("hwtips://")||dataString.startsWith("dhtipslangu://"))) {
            Log.e(TAG, "🔥 Huawei deepLink received = " + dataString);

            // 🔥 重置标志位，允许新的 deepLink 导航
            deepLinkNavigationExecuted = false;

            android.net.Uri uri = android.net.Uri.parse(dataString);
            String path = uri.getPath();
            // 🔥 兼容两种参数名：fNum（华为实际使用）和 funNum（华为标准格式）
            String funNum = uri.getQueryParameter("fNum");
            if (funNum == null || funNum.isEmpty()) {
                funNum = uri.getQueryParameter("funNum");
            }
            String keyword = uri.getQueryParameter("keyword");
            // 🔥 新增：解析 type 参数，type=5 表示合作方 app 跳转
            String typeStr = uri.getQueryParameter("type");
            if (typeStr != null && !typeStr.isEmpty()) {
                try {
                    mDeepLinkType = Integer.parseInt(typeStr);
                } catch (NumberFormatException e) {
                    mDeepLinkType = -1;
                }
            } else {
                mDeepLinkType = -1;
            }

            Log.d(TAG, "deepLink path=" + path + ", funNum=" + funNum + ", keyword=" + keyword + ", type=" + mDeepLinkType);

            // Priority 1: Search path
            if ("/search".equals(path)) {
                if (keyword != null && !keyword.isEmpty()) {
                    Log.d(TAG, "🔥 Launching SearchActivity via searchLauncher with keyword: " + keyword);
                    Intent searchIntent = new Intent(this, SearchActivity.class);
                    searchIntent.putExtra("search_keyword", keyword);
                    searchLauncher.launch(searchIntent);
                    return;
                }
            }

            // Priority 2: Detail path with fNum
            if (funNum != null && !funNum.isEmpty()) {
                if (funNum.startsWith("SF-0400600_")) {
                    // 华为标准格式：SF-0400600_17500 → 章节编号
                    String chapterCode = funNum.substring("SF-0400600_".length());

                    int pageIndex = 2; // UserManualFragment
                    viewPager2.setCurrentItem(pageIndex, false);

                    if (pendingNavigateRunnable != null) {
                        viewPager2.removeCallbacks(pendingNavigateRunnable);
                    }

                    // 🔥 设置 pending deepLink 标志
                    UserManualFragment.pendingDeepLinkPath = chapterCode;
                    Log.d(TAG, "🔥 Set pendingDeepLinkPath = " + UserManualFragment.pendingDeepLinkPath);

                    // 🔥 保存 pending deepLink 信息，供 onUserManualFragmentCreated 立即执行
                    pendingDeepLinkFNum = chapterCode;
                    pendingDeepLinkIsHtmlFilename = false;
                    pendingDeepLinkIsChapterCode = true;

                    final String finalChapterCode = chapterCode;
                    pendingNavigateRunnable = () -> {
                        UserManualFragment fragment = getUserManualFragment();
                        if (fragment != null) {
                            fragment.navigateByChapterCode(finalChapterCode);
                        }
                    };
                    // 🔥 优化：500ms → 200ms，Fragment 就绪后 onUserManualFragmentCreated 会立即执行
                    viewPager2.postDelayed(pendingNavigateRunnable, 200);

                } else if (funNum.startsWith("SF-10044789_")) {
                    String subCode = funNum.substring("SF-10044789_".length());

                    int pageIndex = 0; // HighLightFragment
                    viewPager2.setCurrentItem(pageIndex, false);

                    if (pendingNavigateRunnable != null) {
                        viewPager2.removeCallbacks(pendingNavigateRunnable);
                    }

                    final String finalSubCode = subCode;
                    pendingNavigateRunnable = () -> {
                        HighLightFragment fragment = getHighLightFragment();
                        if (fragment != null) {
                            fragment.navigateByFNum("SF-10044789_" + finalSubCode, null);
                        }
                    };
                    viewPager2.postDelayed(pendingNavigateRunnable, 500);
                } else if (funNum.startsWith("SF-1006666_")) {
                    String subCode = funNum.substring("SF-1006666_".length());

                    int pageIndex = 1; // HighLightFragment (Voice Skill)
                    viewPager2.setCurrentItem(pageIndex, false);

                    if (pendingNavigateRunnable != null) {
                        viewPager2.removeCallbacks(pendingNavigateRunnable);
                    }

                    final String finalSubCode = subCode;
                    pendingNavigateRunnable = () -> {
                        HighLightFragment fragment = getHighLightFragment();
                        if (fragment != null) {
                            fragment.navigateByFNum("SF-1006666_" + finalSubCode, null);
                        }
                    };
                    viewPager2.postDelayed(pendingNavigateRunnable, 500);

                } else {
                    // 🔥 非 SF 前缀：区分文件名和中文标题
                    // 文件名特征：纯英文+数字+下划线（如 n80ks_om_040203）
                    // 中文标题：包含中文字符（如 检查安全带）
                    int pageIndex = 2; // UserManualFragment
                    viewPager2.setCurrentItem(pageIndex, false);

                    if (pendingNavigateRunnable != null) {
                        viewPager2.removeCallbacks(pendingNavigateRunnable);
                    }

                    final String finalFNum = funNum;
                    final boolean isHtmlFilename = finalFNum.matches(".*[a-zA-Z0-9_].*") && !finalFNum.matches(".*[\\u4e00-\\u9fa5].*");

                    // 🔥 关键修复：设置 pending deepLink 标志，通知 Fragment 跳过默认页加载
                    String htmlPath = isHtmlFilename ? (finalFNum.endsWith(".html") ? finalFNum : finalFNum + ".html") : null;
                    UserManualFragment.pendingDeepLinkPath = htmlPath != null ? htmlPath : finalFNum;
                    Log.d(TAG, "🔥 Set pendingDeepLinkPath = " + UserManualFragment.pendingDeepLinkPath);

                    // 🔥 保存 pending deepLink 信息，供 onUserManualFragmentCreated 立即执行
                    pendingDeepLinkFNum = finalFNum;
                    pendingDeepLinkIsHtmlFilename = isHtmlFilename;
                    pendingDeepLinkIsChapterCode = false;

                    pendingNavigateRunnable = () -> {
                        // 🔥 检查标志位：如果 onUserManualFragmentCreated 已经执行了，跳过
                        if (deepLinkNavigationExecuted) {
                            Log.d(TAG, "🔥 200ms runnable: deepLink already executed by onUserManualFragmentCreated, skipping");
                            return;
                        }
                        UserManualFragment fragment = getUserManualFragment();
                        if (fragment != null) {
                            if (isHtmlFilename) {
                                // 文件名 → 按路径匹配（自动补 .html）
                                fragment.loadAndSelectByHtmlPath(htmlPath);
                            } else {
                                // 中文标题 → 按标题搜索
                                fragment.navigateBySearchTitle(finalFNum);
                            }
                        } else {
                            viewPager2.postDelayed(pendingNavigateRunnable, 200);
                        }
                    };
                    // 🔥 优化：800ms → 200ms，Fragment 就绪后 onUserManualFragmentCreated 会立即执行
                    viewPager2.postDelayed(pendingNavigateRunnable, 200);
                }
            }
            return;
        }
        // ================= 🔥 END Huawei deepLink =================

        // ================= 🔥 NEW adb path =================
        String path = intent.getStringExtra("path");
        if (path != null && !path.isEmpty()) {

            Log.e(TAG, "🔥 adb path received = " + path);

            // path 格式: "userguide::能量中心"
            String[] parts = path.split("::", 2);
            if (parts.length == 2) {
                String moduleKey = parts[0];
                String modulePath = parts[1];

                int pageIndex = 0;
                switch (moduleKey.toLowerCase()) {
                    case "highlights":
                        pageIndex = 0;
                        break;
                    case "speechskill":
                        pageIndex = 1 ;
                        break;
                    case "userguide":
                        pageIndex = 2;
                        // 🔥 修复：ADB 跳转用户手册时设置 mDeepLinkType=5，返回键直接退出
                        mDeepLinkType = 5;
                        break;
                    default:
                        pageIndex = 0;
                }

                // path = "userguide::中控屏简介" 分支：
                viewPager2.setCurrentItem(pageIndex, false);

                int finalPageIndex = pageIndex;
                pendingNavigateRunnable = () -> {
                    UserManualFragment fragment = getUserManualFragment();
                    if (fragment != null) {
                        // 热启动：Fragment已存在，立即直接导航，不走缓存title
                        fragment.navigateBySearchTitle(modulePath);
                    } else {
                        // 冷启动：Fragment未创建，存入pending等列表就绪后处理
                        mPendingManualTitle = modulePath;
                        viewPager2.postDelayed(() -> {
                            UserManualFragment retryFragment =
                                    getUserManualFragment();
                            if (retryFragment != null) {
                                retryFragment.navigateBySearchTitle(modulePath);
                            }
                        }, 200);
                    }
                };
// 热启动 Fragment 已在，post 到下一帧即可；无需 500ms
                viewPager2.post(pendingNavigateRunnable);

            } else {
                viewPager2.setCurrentItem(0, false);
                viewPager2.postDelayed(() -> {
                    UserManualFragment fragment = getUserManualFragment();
                    if (fragment != null) {
                        fragment.navigateByPath(path);
                    } else {
                        pendingManualTitle = path;
                        viewPager2.postDelayed(() -> {
                            UserManualFragment retryFragment = getUserManualFragment();
                            if (retryFragment != null) {
                                retryFragment.navigateByPath(path);
                            }
                        }, 200);
                    }
                }, 500);
            }

            return;
        }
        // ================= 🔥 END adb path =================

        // ================= 🔥 新增 page 兼容 =================
        String page = intent.getStringExtra("page");
        if (page != null && !page.isEmpty()) {
            String mappedTitle = "";
            if (page.contains("n80ks_om_020101.html")) {
                mappedTitle = "行车前检查";
            } else if (page.contains("n80ks_om_0101.html")) {
                mappedTitle = "用户须知";
            }
            if (!mappedTitle.isEmpty()) {
                int pageIndex = 1;
                viewPager2.setCurrentItem(pageIndex, false);

                if (pendingNavigateRunnable != null) {
                    viewPager2.removeCallbacks(pendingNavigateRunnable);
                }

                final String finalTitle = mappedTitle;
                pendingNavigateRunnable = () -> {
                    UserManualFragment fragment = getUserManualFragment();
                    if (fragment != null) {
                        fragment.navigateByPath(finalTitle);
                    } else {
                        pendingManualTitle = finalTitle;
                    }
                };
                viewPager2.postDelayed(pendingNavigateRunnable, 500);
            } else {
                final String finalPage = page.replaceFirst("^\\./", "");
                viewPager2.setCurrentItem(1, false);

                if (pendingNavigateRunnable != null) {
                    viewPager2.removeCallbacks(pendingNavigateRunnable);
                }

                pendingNavigateRunnable = () -> {
                    UserManualFragment fragment = getUserManualFragment();
                    if (fragment != null) fragment.navigateByPath(finalPage);
                };
                viewPager2.postDelayed(pendingNavigateRunnable, 500);
            }
            return;
        }
        // ================= 🔥 END page 兼容 =================

        // 处理语音搜索请求
        if (VoiceSearchHelper.ACTION_VOICE_SEARCH.equals(intent.getAction())) {
            String searchKeyword = intent.getStringExtra(VoiceSearchHelper.EXTRA_SEARCH_KEYWORD);
            if (searchKeyword != null && !searchKeyword.isEmpty()) {
                viewPager2.setCurrentItem(2);
                Fragment currentFragment = getSupportFragmentManager().findFragmentByTag("f" + 2);
                if (currentFragment instanceof UserManualFragment) {
                    UserManualFragment userManualFragment = (UserManualFragment) currentFragment;
                    VoiceSearchHelper.searchAndNavigateToSection(this, userManualFragment, searchKeyword);
                } else {
                    saveSearchKeyword(searchKeyword);
                }
                return;
            }
        }

        // 处理能量中心跳转
        if ("autolink.energycenter.USER_GUIDE".equals(intent.getAction())) {
            viewPager2.setCurrentItem(2);
            Fragment currentFragment = getSupportFragmentManager().findFragmentByTag("f" + 2);
            if (currentFragment instanceof UserManualFragment) {
                UserManualFragment userManualFragment = (UserManualFragment) currentFragment;
                userManualFragment.navigateToEnergyCenter();
            } else {
                setNavigateToEnergyCenter(true);
            }
        }
    }

    private void saveSearchKeyword(String keyword) {
        this.pendingSearchKeyword = keyword;
    }

    private void setNavigateToEnergyCenter(boolean navigate) {
        this.navigateToEnergyCenter = navigate;
    }

    public void onUserManualFragmentCreated(UserManualFragment fragment) {
        if (dispatchDetailDeepLink(fragment)) {
            return;
        }
        if (pendingSearchKeyword != null) {
            VoiceSearchHelper.searchAndNavigateToSection(this, fragment, pendingSearchKeyword);
            pendingSearchKeyword = null;
        } else if (navigateToEnergyCenter) {
            // 导航到能量中心
            fragment.navigateToEnergyCenter();
            navigateToEnergyCenter = false;
        }
        // 🔥 关键优化：Fragment 就绪后立即执行 pending deepLink 导航，不等 500ms
        else if (pendingDeepLinkFNum != null) {
            String fNum = pendingDeepLinkFNum;
            boolean isHtmlFilename = pendingDeepLinkIsHtmlFilename;
            boolean isChapterCode = pendingDeepLinkIsChapterCode;
            pendingDeepLinkFNum = null;
            pendingDeepLinkIsHtmlFilename = false;
            pendingDeepLinkIsChapterCode = false;

            Log.d(TAG, "🔥 Executing pending deepLink immediately on Fragment created: " + fNum);

            // 🔥 标记已执行，200ms runnable 检查此标志后跳过
            deepLinkNavigationExecuted = true;

            // 🔥 标记 Fragment 已处理 deepLink，防止 postDelayed 加载默认页
            fragment.hasHandledDeepLink = true;

            // 🔥 关键修复：立即取消 200ms 兜底 runnable，防止双重执行导致页面被覆盖
            if (pendingNavigateRunnable != null) {
                viewPager2.removeCallbacks(pendingNavigateRunnable);
                Log.d(TAG, "🔥 Cancelled 200ms fallback runnable to prevent double navigation");
            }

            if (isChapterCode) {
                fragment.navigateByChapterCode(fNum);
            } else if (isHtmlFilename) {
                String htmlPath = fNum.endsWith(".html") ? fNum : fNum + ".html";
                fragment.loadAndSelectByHtmlPath(htmlPath);
            } else {
                fragment.navigateBySearchTitle(fNum);
            }
        }
    }

    private VoiceSkillFragment getVoiceSkillFragment() {
        for (Fragment f : getSupportFragmentManager().getFragments()) {
            if (f instanceof VoiceSkillFragment) {
                return (VoiceSkillFragment) f;
            }
        }
        return null;
    }

    @Override
    protected void onResume() {
        super.onResume();

        // ⭐检测语言变化并刷新 Repository
        DataRepository repository = DataRepository.getInstance(this);
        List<ModuleData> moduleDataList = repository.getModuleDataList();

        refreshTitleButtons();
        
        // 更新顶部标题文本以响应语言变化
        updateTopLabel();

        // ⭐刷新 ViewPager2
        if (viewPager2 != null && viewPager2.getAdapter() != null) {
            viewPager2.getAdapter().notifyDataSetChanged();
        }

        // ⭐通知 UserManualFragment 刷新
        UserManualFragment manualFragment = getUserManualFragment();
        if (manualFragment != null) {
            manualFragment.refreshData();
        }


        if (justReturnedFromDetail) {
            justReturnedFromDetail = false;

            // ⭐ 关键兜底
            int current = viewPager2.getCurrentItem();
            viewPager2.setCurrentItem(current, false);
            return;
        }

        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            viewPager2.setVisibility(View.GONE);
            container.setVisibility(View.VISIBLE);
        } else {
            viewPager2.setVisibility(View.VISIBLE);
            container.setVisibility(View.GONE);
        }
    }

    private void updateTabSelection(int position) {
        tbHighlight.setSelected(false);
        tbVoiceSkill.setSelected(false);
        tbUserManual.setSelected(false);

        switch (position) {
            case 0:
                tbHighlight.setSelected(true);
                break;
            case 1:
                tbVoiceSkill.setSelected(true);
                break;
            case 2:
                tbUserManual.setSelected(true);
                break;
        }
    }

    @Override
    public void onBackPressed() {
        if (showingDetail) {
            showingDetail = false;
            justReturnedFromDetail = true;

            getSupportFragmentManager().popBackStackImmediate();

            int current = viewPager2.getCurrentItem();
            viewPager2.setCurrentItem(current, false);

            viewPager2.setVisibility(View.VISIBLE);
            container.setVisibility(View.GONE);
            return;
        }

        if (mDeepLinkType == 5) {
            if (!mUserManuallySwitchedTab) {
                finish();
                return;
            }
        }

        // 🔥 亮点功能已隐藏，首页为 tab 1（语音技能），返回逻辑相应调整
        int currentItem = viewPager2.getCurrentItem();
        if (currentItem != 1) {
            viewPager2.setCurrentItem(1, false);
            return;
        }

        super.onBackPressed();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        StatusBarUtil.setColor(this, getColor(R.color.color_statue_bar));
        tbHighlight.updateForThemeChange();
        tbVoiceSkill.updateForThemeChange();
        tbUserManual.updateForThemeChange();

        refreshTitleButtons();

        // 🔥 manifest 声明了 locale 的 configChanges，语言切换时 Activity 不会重建，
        // 只走这里。切后台改语言再拉起时，必须在这里主动刷新 Fragment 数据，
        // 否则用户手册的导航列表和 WebView 内容仍是旧语言。
        performLanguageRefresh();

        View root = findViewById(R.id.content);
        root.setBackgroundColor(getColor(R.color.color_voice_main_bg));

        TextView tv_label=root.findViewById(R.id.tv_label);
        tv_label.setTextColor(getColor(R.color.text_main_black));
        tv_label.setText(R.string.app_name); // 更新文本以响应语言变化
        applyTopLabelAlignment(tv_label);    // 阿拉伯语等 RTL 语言的对齐实时调整

        ImageView iv_search=root.findViewById(R.id.iv_search);
        iv_search.setImageResource(R.drawable.help_btn_search_n);
    }

    public static Intent createVoiceSearchIntent(Context context, String keyword) {
        return VoiceSearchHelper.createVoiceSearchIntent(context, keyword);
    }

    private void handleSearchResult(Intent data) {
        int type = data.getIntExtra(SearchActivity.RESULT_TYPE, -1);
        String title = data.getStringExtra(SearchActivity.RESULT_TITLE);
        String h5Path = data.getStringExtra(SearchActivity.RESULT_H5_PATH);  // 🔥 新增：获取 H5 路径

        if (title == null) return;

        pendingManualTitle = title;

        viewPager2.setCurrentItem(2, true);

        viewPager2.post(() -> {
            UserManualFragment fragment = getUserManualFragment();
            if (fragment != null) {
                // 🔥 优先使用 H5 路径定位（更可靠），fallback 到标题匹配
                if (h5Path != null && !h5Path.isEmpty()) {
                    Log.d(TAG, "handleSearchResult: Navigate by H5 path: " + h5Path);
                    fragment.loadAndSelectByHtmlPath(h5Path);
                } else {
                    Log.d(TAG, "handleSearchResult: Navigate by title: " + title);
                    fragment.navigateBySearchTitle(pendingManualTitle);
                }
                pendingManualTitle = null;
            }
        });
    }

    private final ActivityResultLauncher<Intent> searchLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            handleSearchResult(result.getData());
                        }
                    }
            );

    private void refreshTitleButtons() {
        if (tbHighlight != null) tbHighlight.setTitleText(R.string.tab_highlight);
        if (tbVoiceSkill != null) tbVoiceSkill.setTitleText(R.string.tab_voice_skill);
        if (tbUserManual != null) tbUserManual.setTitleText(R.string.tab_user_manual);
    }

    // 更新顶部标签文本以响应语言变化
    private void updateTopLabel() {
        TextView topLabel = findViewById(R.id.tv_label);
        if (topLabel != null) {
            topLabel.setText(R.string.app_name);
            applyTopLabelAlignment(topLabel);
        }
    }

    /**
     * 顶部 App 标题（车主指南）的水平对齐与起始内边距，按当前语言实时设置。
     *
     * 中文等语言：按设计稿左对齐，保留 64px 起始内边距。
     * 阿拉伯语：文本是 RTL，左对齐会贴着标题框左边显得空；而系统默认排版（ALIGN_NORMAL
     *           跟随段落方向）又会把整行推到框的右侧。所以统一改为在标题框内居中，
     *           同时把起始内边距归零，否则视觉上会偏右半个内边距。
     *
     * ⚠️ 必须在这里实时设置，不能用 values-ar 的样式覆盖：Activity 声明了 locale 的
     *    configChanges，语言切换只走 updateConfiguration，不会重建 View，
     *    样式类属性始终是首次 inflate 时那个语言的版本。
     */
    private void applyTopLabelAlignment(TextView tv) {
        if (tv == null) return;
        boolean isArabic = "ar".equals(
                tv.getResources().getConfiguration().getLocales().get(0).getLanguage());
        int top = tv.getPaddingTop();
        int bottom = tv.getPaddingBottom();
        if (isArabic) {
            tv.setPaddingRelative(0, top, 0, bottom);
            tv.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        } else {
            tv.setPaddingRelative(
                    tv.getResources().getDimensionPixelSize(R.dimen.m64), top, 0, bottom);
            tv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        }
    }

    private UserManualFragment getUserManualFragment() {
        for (Fragment f : getSupportFragmentManager().getFragments()) {
            if (f instanceof UserManualFragment) {
                return (UserManualFragment) f;
            }
        }
        return null;
    }

    private HighLightFragment getHighLightFragment() {
        for (Fragment f : getSupportFragmentManager().getFragments()) {
            if (f instanceof HighLightFragment) {
                return (HighLightFragment) f;
            }
        }
        return null;
    }

    public void onMiddleCardClicked(FunctionCard card) {
        Intent fakeResult = new Intent();
        fakeResult.putExtra(SearchActivity.RESULT_TYPE, card.getType());
        fakeResult.putExtra(SearchActivity.RESULT_TITLE, card.getTextTitle());
        handleSearchResult(fakeResult);
    }

    public void showVoiceSkillDetail(Fragment fragment) {
        showingDetail = true;

        viewPager2.setVisibility(View.GONE);
        container.setVisibility(View.VISIBLE);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container, fragment, TAG_VOICE_DETAIL)
                .addToBackStack(TAG_VOICE_DETAIL)
                .commit();
    }

    public void onManualItemSwitched() {
        mDeepLinkType = -1;
        mUserManuallySwitchedTab = true;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("showingDetail", showingDetail);
    }

    private String mPendingManualTitle = null;

    public String getAndClearPendingManualTitle() {
        String title = mPendingManualTitle;
        mPendingManualTitle = null;
        return title;
    }

    private void handleIntent(Intent intent) {

        if (intent == null) return;

        String path = intent.getStringExtra("path");

        if (!TextUtils.isEmpty(path) && path.contains("::")) {

            String[] parts = path.split("::", 2);

            if (parts.length > 1) {

                mPendingManualTitle = parts[1]; // ✅ 取"中控屏简介"

            }

        }
    }

}