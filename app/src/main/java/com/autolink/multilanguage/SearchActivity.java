package com.autolink.multilanguage;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.LinearInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.autolink.manual.adapter.SearchHistoryAdapter;
import com.autolink.manual.adapter.SearchResultAdapter;
import com.autolink.manual.model.SearchResult;
import com.autolink.manual.util.CustomTipDialog;
import com.autolink.manual.util.StatusBarUtil;
import com.autolink.manual.utils.FontUtils;
import com.autolink.manual.utils.SearchManager;
import com.autolink.manual.view.MaxLineFlexboxLayoutManager;
import com.google.android.flexbox.FlexDirection;
import com.google.android.flexbox.FlexWrap;
import com.google.android.flexbox.JustifyContent;

import java.util.ArrayList;
import java.util.List;

public class SearchActivity extends BaseActivity {

    // ================= 🔥 新增: ADB语言切换广播 =================
    private static final String ACTION_SWITCH_LANGUAGE = "com.autolink.multilanguage.action.SWITCH_LANGUAGE";
    private final BroadcastReceiver languageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_SWITCH_LANGUAGE.equals(intent.getAction())) {
                String lang = intent.getStringExtra("lang");
                if (lang != null && !lang.isEmpty()) {
                    Log.d("SearchActivity", "🔥 Received ADB language switch broadcast in SearchActivity: " + lang);
                    updateUIForLanguageChange(); // 更新UI以响应语言变化
                }
            }
        }
    };
    // =========================================================

    private static final String TAG = "n80search";
    // 🔥 用于检测语言环境变化
    private String lastKnownLanguage;
    private EditText etSearch;
    private RecyclerView rvResults;
    private RecyclerView rvHistory;
    private ConstraintLayout includeHistoryTitle, clNoSearchApp,searchHistoryContainer;
    private TextView tvHistoryClear;
    private ImageView ivHistoryExpand, ivDelete;
    private MaxLineFlexboxLayoutManager layoutManager;
    private ImageView ivBack;
    private ImageView ivClear;
    private TextView tv_empty_data;
    private ImageView img_no_result;
    private ConstraintLayout searchResultContainer;

    private SearchResultAdapter resultAdapter;
    private SearchHistoryAdapter historyAdapter;
    private List<SearchResult> searchResults = new ArrayList<>();
    private List<String> searchHistory = new ArrayList<>();
    private boolean isHistoryExpanded = false;
    private boolean hasShownKeyboard = false;
    private boolean wasDialogShowing = false;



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
        Log.d(TAG, "onCreate: Activity is creating");
        setContentView(R.layout.activity_search);
        StatusBarUtil.setColor(this, getColor(R.color.bg_main_color));

        // 初始化语言环境记录
        lastKnownLanguage = getResources().getConfiguration().locale.getLanguage();

        initViews();
        setupListeners();
        // 直接加载并显示搜索历史，由loadSearchHistory确定最终显示位置
        loadSearchHistory();
        // 处理 deepLink 传入的搜索关键词
        handleSearchDeepLink(getIntent());
        
        // 🔥 新增：注册语言切换广播
        IntentFilter filter = new IntentFilter(ACTION_SWITCH_LANGUAGE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(languageReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(languageReceiver, filter);
        }
    }

    private void initViews() {
        Log.d(TAG, "initViews: Initializing views");
        etSearch = findViewById(R.id.et_search_word);
        FontUtils.applyCnFont(etSearch);
        rvResults = findViewById(R.id.rv_search_result);
        ivBack = findViewById(R.id.iv_back);
        img_no_result=findViewById(R.id.img_no_result);
        clNoSearchApp = findViewById(R.id.cl_no_search_app);
        searchResultContainer = findViewById(R.id.search_result_container);
        // 初始化历史记录相关视图
        tv_empty_data = findViewById(R.id.tv_empty_data);
        rvHistory = findViewById(R.id.rv_history_list);
        ivDelete = findViewById(R.id.iv_delete);
        searchHistoryContainer = findViewById(R.id.search_history_container);
        ivDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDialog();
            }
        });
//        ivHistoryExpand = findViewById(R.id.iv_history_expand);
//        ivHistoryExpand.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View v) {
//                toggleHistoryExpandState();
//            }
//        });

        // 设置清空历史记录的点击事件
        if (includeHistoryTitle != null) {
            ImageView ivDelete = includeHistoryTitle.findViewById(R.id.iv_delete);
            if (ivDelete != null) {
                ivDelete.setOnClickListener(v -> showDialog());
            }
        }

        // 设置结果列表
        resultAdapter = new SearchResultAdapter(searchResults, this::onResultClick);
        rvResults.setLayoutManager(new LinearLayoutManager(this));
        rvResults.setAdapter(resultAdapter);

        // 设置历史记录列表
        historyAdapter = new SearchHistoryAdapter(searchHistory, new SearchHistoryAdapter.OnHistoryClickListener() {
            @Override
            public void onClick(String keyword) {
                onHistoryClick(keyword);
            }

            @Override
            public void onDeleteClick(int position) {
                String keyword = searchHistory.get(position);
                SearchManager.removeSearchHistoryItem(SearchActivity.this, keyword);
                searchHistory.remove(position);
                historyAdapter.updateData(searchHistory);
                updateHistoryUI();
            }
        });

        // 设置FlexboxLayoutManager实现流式布局
        layoutManager = new MaxLineFlexboxLayoutManager(this);
        layoutManager.setFlexDirection(FlexDirection.ROW);
        layoutManager.setFlexWrap(FlexWrap.WRAP);
        layoutManager.setJustifyContent(JustifyContent.FLEX_START);
        layoutManager.setMaxLine(3);
        rvHistory.setLayoutManager(layoutManager);

        // 不允许滑动
        rvHistory.setNestedScrollingEnabled(false);

        // 设置间距装饰器，间距为20px
        rvHistory.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(android.graphics.Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {
                super.getItemOffsets(outRect, view, parent, state);
                outRect.set(0, 0, 24, 20);
            }
        });

        rvHistory.setAdapter(historyAdapter);
    }

    // 计算并设置标题容器宽度的方法
    private void setupTitleContainerWidth() {
        if (includeHistoryTitle == null || historyAdapter == null) return;

        // 布局完成后计算并设置标题容器宽度
        includeHistoryTitle.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                // 移除监听器以避免重复调用
                includeHistoryTitle.getViewTreeObserver().removeOnGlobalLayoutListener(this);

                // 获取标题容器的实际宽度
                int titleWidth = includeHistoryTitle.getMeasuredWidth();
                if (titleWidth > 0) {
                    // 将标题容器宽度传递给适配器
                    historyAdapter.setTitleContainerWidth(titleWidth);
                    Log.d(TAG, "setupTitleContainerWidth: Title width set to " + titleWidth);
                    // 更新历史记录UI显示
                    if (historyAdapter != null && !searchHistory.isEmpty()) {
                        historyAdapter.updateData(searchHistory);
                    }
                }
            }
        });
    }

    // 加载并显示搜索历史，确定最终显示位置
    private void loadSearchHistory() {
        searchHistory = SearchManager.getSearchHistory(this);
        Log.d(TAG, "loadSearchHistory: Loaded " + searchHistory.size() + " history items");

        boolean hasHistory = !searchHistory.isEmpty();

        if(!hasHistory){
            tv_empty_data.setText(getString(R.string.no_search_history));
            clNoSearchApp.setVisibility(View.VISIBLE);
        }
        // 使用统一的容器管理历史记录相关视图的显示隐藏
        if (searchHistoryContainer != null) {
            searchHistoryContainer.setVisibility(hasHistory ? View.VISIBLE : View.GONE);
        }

        // 如果有历史记录，设置标题容器宽度并显示
        if (hasHistory && includeHistoryTitle != null && historyAdapter != null) {
            if (tvHistoryClear != null) {
                includeHistoryTitle.setVisibility(View.VISIBLE);
                tvHistoryClear.setVisibility(View.VISIBLE);
            }
            // 等待布局完成后获取正确的宽度并设置
            includeHistoryTitle.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    // 移除监听器以避免重复调用
                    includeHistoryTitle.getViewTreeObserver().removeOnGlobalLayoutListener(this);

                    // 获取标题容器的实际宽度
                    int titleWidth = includeHistoryTitle.getMeasuredWidth();
                    if (titleWidth > 0) {
                        // 将标题容器宽度传递给适配器
                        historyAdapter.setTitleContainerWidth(titleWidth);
                        Log.d(TAG, "loadSearchHistory: Title width set to " + titleWidth);
                        // 更新适配器数据
                        historyAdapter.updateData(searchHistory);
                    } else {
                        // 如果宽度获取失败，也更新数据，确保至少能显示
                        historyAdapter.updateData(searchHistory);
                    }
                }
            });
        }
    }

    private void setupListeners() {
        Log.d(TAG, "setupListeners: Setting up listeners");
        // 返回按钮
        ivBack.setOnClickListener(v -> {
            Log.d(TAG, "Back button clicked, finishing activity");
//            // 取消搜索埋点
//            Map<String, String> paramMap = new HashMap<>();
//            paramMap.put("Search_off", "取消搜索");
//            TrackManager.getInstance(SearchActivity.this).reportTrack("2008003", TrackConst.INTERACTIVE_WAY_MANUAL, "guide", paramMap);
            finish();
        });

        // 获取根布局
        ConstraintLayout rootLayout = findViewById(R.id.main);

        if (rootLayout != null) {
            // 为根布局添加触摸监听器，实现点击空白区域隐藏键盘并退出编辑模式
            rootLayout.setOnTouchListener((v, event) -> {
                Log.d(TAG, "rootLayout.setOnTouchListener Keyboard hidden by tapping outside");
                // 移除条件判断，确保每次点击根布局都执行操作
                hideKeyboard();
                exitEditMode();
                return false;
            });

            // 为 RecyclerView 添加触摸监听器，解决点击列表区域无法隐藏键盘的问题
            if (rvHistory != null) {
                rvHistory.setOnTouchListener((v, event) -> {
                    // 不消费事件，让事件继续传递，但可以触发隐藏键盘逻辑
                    if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                        Log.d(TAG, "rvHistory touched, hiding keyboard");
                        hideKeyboard();
                        exitEditMode();
                    }
                    return false; // 不消费事件，允许 RecyclerView 正常处理点击等
                });
            }

            // 初始化并添加清空按钮到布局
            ivClear = new ImageView(this);
            ivClear.setId(View.generateViewId());
            ivClear.setImageResource(R.drawable.ic_del_txt);
            ivClear.setVisibility(View.GONE);
            ivClear.setOnClickListener(v -> {
                Log.d(TAG, "Clear input button clicked");
                etSearch.setText("");
                ivClear.setVisibility(View.GONE);
                showSearchHistory();
            });

            // 将清除按钮添加到搜索框布局中
            ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                    ConstraintLayout.LayoutParams.WRAP_CONTENT,
                    ConstraintLayout.LayoutParams.WRAP_CONTENT);
            params.endToEnd = R.id.bg_search_box;
            params.topToTop = R.id.bg_search_box;
            params.bottomToBottom = R.id.bg_search_box;
            params.rightMargin = 20;
            rootLayout.addView(ivClear, params);
        }

        // 搜索输入监听
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String keyword = s.toString();
                // 禁止输入空格：过滤所有空格字符
                if (keyword.contains(" ")) {
                    String filtered = keyword.replace(" ", "");
                    etSearch.setText(filtered);
                    etSearch.setSelection(filtered.length());
                    return;
                }
                keyword = keyword.trim();
                if (keyword.length() > 100) {
                    // 超过字符限制
                    Log.d(TAG, "onTextChanged: trimming to 50 characters");
                    etSearch.setText(keyword.substring(0, 50));
                    etSearch.setSelection(50);
                    return;
                }

                // 显示/隐藏清除按钮
                if (ivClear != null) {
                    ivClear.setVisibility(keyword.isEmpty() ? View.GONE : View.VISIBLE);
                }

                if (keyword.isEmpty()) {
                    Log.d(TAG, "onTextChanged: Keyword is empty, showing search history");
                    // 隐藏搜索结果容器（关键）
                    if (searchResultContainer != null) {
                        searchResultContainer.setVisibility(View.GONE);
                    }
                    if (rvResults != null) {
                        rvResults.setVisibility(View.GONE);
                    }
                    showSearchHistory();
                } else {
                    Log.d(TAG, "onTextChanged: Performing search with keyword: " + keyword);
                    // 输入时执行搜索但不显示无结果页面，不保存搜索历史
                    performSearch(keyword, false, false);
                    // 确保隐藏历史记录
//                    if (searchHistoryContainer != null) {
//                        searchHistoryContainer.setVisibility(View.GONE);
//                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // 键盘回车键搜索
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                String keyword = etSearch.getText().toString().trim();
                if (!keyword.isEmpty()) {
                    Log.d(TAG, "Keyboard Enter pressed, performing search with keyword: " + keyword);
                    // 点击搜索按钮时执行搜索并可以显示无结果页面，保存搜索历史
                    performSearch(keyword, true, true);
                    Log.d(TAG, "performSearch Keyboard hidden by tapping outside");
                    hideKeyboard();
                    return true;
                }
            }
            return false;
        });
    }

    private void performSearch(String keyword, boolean showNoResultPage, boolean shouldSaveHistory) {
        // 退出编辑模式
//        exitEditMode();

        // 只有在需要保存历史记录时才保存（点击搜索按钮时）
        if (shouldSaveHistory) {
            Log.d(TAG, "performSearch: Saving search history for keyword: " + keyword);
            SearchManager.saveSearchHistory(this, keyword);

//            // 添加搜索埋点
//            Map<String, String> searchParamMap = new HashMap<>();
//            searchParamMap.put("Search_on", keyword);
//            TrackManager.getInstance(SearchActivity.this).reportTrack("2008002", TrackConst.INTERACTIVE_WAY_MANUAL, "guide", searchParamMap);
        }

        searchResults = SearchManager.performSearch(this, keyword);
        Log.d(TAG, "performSearch: Search results count for keyword '" + keyword + "': " + searchResults.size());

        resultAdapter.updateData(searchResults, keyword);
// 🔹 动态调整 RecyclerView 高度
        adjustSearchResultHeight();
        // 🔥 新增：滚动到顶部，确保第一条结果可见
        if (rvResults != null) {
            rvResults.scrollToPosition(0);
        }
        // 重新加载历史记录数据但不更新UI显示
        searchHistory = SearchManager.getSearchHistory(this);
        historyAdapter.updateData(searchHistory);

        // 控制搜索结果、历史记录和无结果页面的显示
        // 无论是否有结果，都隐藏历史记录
//        if (searchHistoryContainer != null) {
//            searchHistoryContainer.setVisibility(View.GONE);
//        }

        if (searchResults.isEmpty()) {
            // 当搜索没有结果时
            Log.d(TAG, "performSearch: No search results");
            if (showNoResultPage) {
                // 只有在点击搜索按钮时才显示无结果页面
                Log.d(TAG, "performSearch: Showing no result page");
                if (rvResults != null) {
                    rvResults.setVisibility(View.GONE);
                }
                if (searchResultContainer != null) searchResultContainer.setVisibility(View.GONE);
                // 显示无结果页面
                if (clNoSearchApp != null) {
                    tv_empty_data.setText(getString(R.string.no_search_result));
                    clNoSearchApp.setVisibility(View.VISIBLE);
                    img_no_result.setVisibility(View.VISIBLE);
                    tv_empty_data.setVisibility(View.VISIBLE);
                }
            } else {
                // 输入时无结果，显示空的结果列表，不显示无结果页面
                Log.d(TAG, "performSearch: Showing empty result list");
                if (rvResults != null) {
                    rvResults.setVisibility(View.VISIBLE);
                }
                if (searchResultContainer != null) searchResultContainer.setVisibility(View.GONE);
                // 确保隐藏无结果页面
                if (clNoSearchApp != null) {
                    clNoSearchApp.setVisibility(View.GONE);
                }
            }
        } else {
            // 有搜索结果时，显示搜索结果，隐藏历史记录和无结果页面
            Log.d(TAG, "performSearch: Has search results, showing results");
            if (rvResults != null) {
                rvResults.setVisibility(View.VISIBLE);
            }
            if (searchResultContainer != null) searchResultContainer.setVisibility(View.VISIBLE);
            // 确保隐藏无结果页面
            if (clNoSearchApp != null) {
                clNoSearchApp.setVisibility(View.GONE);
                img_no_result.setVisibility(View.GONE);
                tv_empty_data.setVisibility(View.GONE);
            }
        }

        updateHistoryUI();
    }

    private void showSearchHistory() {
        boolean hasHistory = !searchHistory.isEmpty();
        if (!hasHistory) {
            Log.d(TAG, "showSearchHistory: Search history is empty, hiding history views");
            if (searchHistoryContainer != null) {
                searchHistoryContainer.setVisibility(View.GONE);
            }
            if (rvResults != null) {
                rvResults.setVisibility(View.GONE);
            }
        } else {
            Log.d(TAG, "showSearchHistory: Search history is not empty, preparing to show history views");

            // 先显示容器但隐藏历史记录列表，等待获取准确宽度
            if (searchHistoryContainer != null) {
                searchHistoryContainer.setVisibility(View.VISIBLE);
            }
            if (rvResults != null) {
                rvResults.setVisibility(View.VISIBLE);
            }
            if (rvHistory != null) {
                // 如果宽度获取失败，也设置一个默认值并显示
//                historyAdapter.setTitleContainerWidth(40); // 默认值
                historyAdapter.updateData(searchHistory);
                rvHistory.setVisibility(View.VISIBLE);
                // 添加布局完成监听器，检查是否需要显示折叠图标
                checkAndUpdateExpandButtonVisibility();
            }

//            if (includeHistoryTitle != null) {
//                includeHistoryTitle.post(new Runnable() {
//                    @Override
//                    public void run() {
//                        if (rvHistory != null) {
//                            // 获取标题容器的实际宽度
//                            int titleWidth = includeHistoryTitle.getMeasuredWidth();
//                            if (titleWidth > 0) {
//                                // 将标题容器宽度传递给适配器
//                                historyAdapter.setTitleContainerWidth(titleWidth);
//                                Log.d(TAG, "setupTitleContainerWidth: Title width set to " + titleWidth);
//                                // 更新历史记录适配器数据
//                                if (historyAdapter != null && !searchHistory.isEmpty()) {
//                                    historyAdapter.updateData(searchHistory);
//                                }
//                                rvHistory.setVisibility(View.VISIBLE);
//                            } else {
//                                // 如果宽度获取失败，也设置一个默认值并显示
//                                historyAdapter.setTitleContainerWidth(40); // 默认值
//                                historyAdapter.updateData(searchHistory);
//                                rvHistory.setVisibility(View.VISIBLE);
//                            }
//
//                            // 添加布局完成监听器，检查是否需要显示折叠图标
//                            checkAndUpdateExpandButtonVisibility();
//                        }
//                    }
//                });
//            }
        }
        // 确保隐藏搜索结果列表
        if (rvResults != null) {
            rvResults.setVisibility(View.GONE);
        }
        // 确保隐藏无结果页面
        if (clNoSearchApp != null) {
            clNoSearchApp.setVisibility(View.GONE);
        }
    }


    // 切换历史记录的展开/折叠状态
    private void toggleHistoryExpandState() {
        if (layoutManager == null || ivHistoryExpand == null) {
            return;
        }
        isHistoryExpanded = !isHistoryExpanded;

        Log.d(TAG, "toggleHistoryExpandState: New state: " + (isHistoryExpanded ? "expanded" : "collapsed"));
        layoutManager.setMaxLine(isHistoryExpanded ? 3 : 1);

        if (ivHistoryExpand != null) {
            ivHistoryExpand.animate()
                    .setDuration(200)
                    .setInterpolator(new LinearInterpolator())
                    .rotation(isHistoryExpanded ? 360 : 180)
                    .start();
        }

        rvHistory.invalidate();
        rvHistory.requestLayout();
    }


    // 检查搜索历史是否超出一行，并根据结果更新折叠图标的显示/隐藏
    private void checkAndUpdateExpandButtonVisibility() {
        if (rvHistory == null || layoutManager == null || ivHistoryExpand == null) {
            return;
        }
        ivHistoryExpand.setVisibility(View.GONE);
        boolean wasExpanded = isHistoryExpanded;

        rvHistory.post(() -> {
            if (historyAdapter != null && historyAdapter.getItemCount() <= 1) {
                isHistoryExpanded = false;
                layoutManager.setMaxLine(1);
                return;
            }
            layoutManager.setMaxLine(3);

            rvHistory.measure(
                    View.MeasureSpec.makeMeasureSpec(rvHistory.getWidth(), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(rvHistory.getHeight(), View.MeasureSpec.AT_MOST)
            );
            rvHistory.layout(rvHistory.getLeft(), rvHistory.getTop(), rvHistory.getRight(), rvHistory.getBottom());
            boolean needsExpandButton = layoutManager.getFlexLines().size() > 1 && layoutManager.getFlexLines().size() <= 3;
            Log.d(TAG, "checkAndUpdateExpandButtonVisibility: History items need expand button: " + needsExpandButton);

            isHistoryExpanded = needsExpandButton && wasExpanded;
            layoutManager.setMaxLine(3);
//            layoutManager.setMaxLine(isHistoryExpanded ? 3 : 1);

            ivHistoryExpand.setVisibility(needsExpandButton ? View.VISIBLE : View.GONE);
            if (needsExpandButton) {
                ivHistoryExpand.setRotation(isHistoryExpanded ? 360 : 180);
            }
        });
    }

    private void updateHistoryUI() {
        boolean hasHistory = !searchHistory.isEmpty();
        if (!hasHistory) {
            Log.d(TAG, "updateHistoryUI: Search history is empty, hiding history views");
            if (searchHistoryContainer != null) {
                searchHistoryContainer.setVisibility(View.GONE);
            }
            if (ivHistoryExpand != null) {
                ivHistoryExpand.setVisibility(View.GONE);
            }





























































































































































































































































































































































































































































































































































































































































































            tv_empty_data.setText(getString(R.string.no_search_history));
            clNoSearchApp.setVisibility(View.VISIBLE);
            return;
        }

        Log.d(TAG, "updateHistoryUI: Updating history UI");
        if (searchHistoryContainer != null) {
            searchHistoryContainer.setVisibility(View.VISIBLE);
        }

        if (rvHistory != null && historyAdapter != null) {
            historyAdapter.notifyDataSetChanged();
            checkAndUpdateExpandButtonVisibility();
        }
    }

    /**
     * 清空所有搜索历史
     */
    private void clearAllHistory() {
        Log.d(TAG, "clearAllHistory: Clearing all search history");
        SearchManager.clearSearchHistory(this);
        searchHistory.clear();
        historyAdapter.updateData(searchHistory);
        updateHistoryUI();
    }

    public static final String RESULT_TYPE = "result_type";
    public static final String RESULT_H5_PATH = "result_h5_path";
    public static final String RESULT_TITLE = "result_title";
    private void onResultClick(SearchResult result) {
        Intent resultIntent = new Intent();
        resultIntent.putExtra(RESULT_TYPE, result.getType());
        resultIntent.putExtra(RESULT_TITLE, result.getTitle());

        // 🔥 修复：传递 H5 路径，支持非中文系统下的精确定位
        if (result.getType() == SearchResult.TYPE_USER_MANUAL) {
            String h5Path = result.getTargetPath();
            if (h5Path != null && !h5Path.isEmpty()) {
                resultIntent.putExtra(RESULT_H5_PATH, h5Path);
                Log.d(TAG, "onResultClick: User manual clicked, h5Path=" + h5Path);
            }
        }

        // 返回给 MainActivity
        setResult(RESULT_OK, resultIntent);
        finish();
    }

    private void onHistoryClick(String keyword) {
        exitEditMode();

        Log.d(TAG, "Search history clicked: keyword = " + keyword);
        etSearch.setText(keyword);
        performSearch(keyword, true, true);
        Log.d(TAG, "onHistoryClick Keyboard hidden by tapping outside");
        hideKeyboard();
//        if (!searchResults.isEmpty()) {
//            Log.d(TAG, "Auto-selecting first search result for history keyword: " + keyword);
//            onResultClick(searchResults.get(0));
//        }
    }

    private void showDialog() {
        showDialog(false);
    }

    private void showDialog(boolean forceShow) {
        Log.i(TAG, "showDialog: Showing dialog, forceShow=" + forceShow);
        // 1. 检查是否已经存在，避免重复弹出
        CustomTipDialog existingDialog = (CustomTipDialog) getSupportFragmentManager().findFragmentByTag("custom_tip");
        if (existingDialog != null && !forceShow) {
            Log.d(TAG, "showDialog: Dialog already exists, skipping");
            return;
        }
        // 如果 forceShow 为 true，先移除已存在的 fragment
        if (existingDialog != null && forceShow) {
            Log.d(TAG, "showDialog: Removing existing dialog for force show");
            getSupportFragmentManager().beginTransaction().remove(existingDialog).commitAllowingStateLoss();
        }

        CustomTipDialog dialog = CustomTipDialog.Companion.newInstance(
                getString(R.string.del_all),
                getString(R.string.confirm), // 左边通常是取消/返回
                getString(R.string.cancel) // 右边通常是确认
        );

        // 参考 1SearchActivity 的逻辑，确保回调在重建后依然有效（如果需要更严谨，建议在 onCreate 中重新 findFragment）
        dialog.setOnLeft(() -> {
            clearAllHistory(); // 确认：清除历史
            return null;
        });

        dialog.setOnRight(() -> {
            return null; // 取消
        });

        dialog.show(getSupportFragmentManager(), "custom_tip");
    }

    /**
     * 退出编辑模式
     */
    private void exitEditMode() {
        historyAdapter.setEditMode(false);
    }

    /**
     * 隐藏软键盘
     */
    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && etSearch != null && etSearch.isFocused()) {
            imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
            etSearch.clearFocus();
            Log.d(TAG, "Keyboard hidden by tapping outside");
        }
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Log.d(TAG, "onConfigurationChanged: Theme changed, refreshing adapters");

        // 记录弹框是否正在显示，并在配置变更后重新显示
        CustomTipDialog dialog = (CustomTipDialog) getSupportFragmentManager().findFragmentByTag("custom_tip");
        wasDialogShowing = (dialog != null && dialog.isAdded());
        if (wasDialogShowing) {
            dialog.dismissAllowingStateLoss();
        }

        StatusBarUtil.setColor(this, getColor(R.color.color_statue_bar));

        View root = findViewById(R.id.main);
        root.setBackgroundColor(getColor(R.color.bg_main_color));

        View bg_search_box = findViewById(R.id.bg_search_box);
        bg_search_box.setBackground(getDrawable(R.drawable.bg_white_radio8));

        ImageView iv_back=root.findViewById(R.id.iv_back);
        iv_back.setImageResource(R.drawable.ic_back);

        EditText et_search_word=root.findViewById(R.id.et_search_word);
        et_search_word.setTextColor(getColor(R.color.text_main_black));
        et_search_word.setHintTextColor(getColor(R.color.text_light_gray_color));
        et_search_word.setHint(getString(R.string.text_edit_hint));

        ImageView img_no_result=root.findViewById(R.id.img_no_result);
        img_no_result.setImageResource(R.drawable.img_no_search_result);

        ImageView iv_delete=root.findViewById(R.id.iv_delete);
        iv_delete.setImageResource(R.drawable.ic_delete);

        ImageView iv_search_icon=root.findViewById(R.id.iv_search_icon);
        iv_search_icon.setImageResource(R.drawable.btn_search_n);

        TextView tv_history=root.findViewById(R.id.tv_history);
        tv_history.setTextColor(getColor(R.color.text_search_history));
        FontUtils.applyCnFont(tv_history);
		tv_history.setText(R.string.label_search_history);


        TextView tv_empty_data=root.findViewById(R.id.tv_empty_data);
        tv_empty_data.setTextColor(getColor(R.color.text_main_black));
        // 【新增】
        if(searchResults.isEmpty()){
            tv_empty_data.setText(getString(R.string.no_search_result));
        }else if(searchHistory.isEmpty()){
            tv_empty_data.setText(getString(R.string.no_search_history));
        }

        if (ivClear != null) {
            ivClear.setImageResource(R.drawable.ic_del_txt);
        }

        if (tv_empty_data != null) {
            tv_empty_data.setTextColor(getColor(R.color.text_main_black));
        }

        // 重新设置标题容器宽度，确保在模式切换后布局正确
        setupTitleContainerWidth();

        // 更新搜索结果容器背景
        if (searchResultContainer != null) {
            searchResultContainer.setBackground(getDrawable(R.drawable.bg_white_radio8));
        }

        // 更新搜索结果容器背景
        if (searchResultContainer != null) {
            searchResultContainer.setBackground(getDrawable(R.drawable.bg_white_radio8));
        }

        String currentKeyword = etSearch.getText().toString().trim();
        resultAdapter = new SearchResultAdapter(searchResults, this::onResultClick);
        rvResults.setAdapter(resultAdapter);
        if (!currentKeyword.isEmpty()) {
            resultAdapter.updateData(searchResults, currentKeyword);
        } else {
            // 没有关键词时也刷新一次，确保主题更新
            resultAdapter.notifyDataSetChanged();
        }

        // 刷新历史记录适配器
        if (historyAdapter != null && !searchHistory.isEmpty()) {
            boolean wasInEditMode = historyAdapter.isEditMode();
            boolean wasExpanded = isHistoryExpanded; // 保存当前展开状态

            historyAdapter = new SearchHistoryAdapter(searchHistory, new SearchHistoryAdapter.OnHistoryClickListener() {
                @Override
                public void onClick(String keyword) {
                    onHistoryClick(keyword);
                }

                @Override
                public void onDeleteClick(int position) {
                    String keyword = searchHistory.get(position);
                    SearchManager.removeSearchHistoryItem(SearchActivity.this, keyword);
                    searchHistory.remove(position);
                    historyAdapter.updateData(searchHistory);
                    updateHistoryUI();
                }
            });

            // 重新设置布局管理器
            layoutManager = new MaxLineFlexboxLayoutManager(this);
            layoutManager.setFlexDirection(FlexDirection.ROW); // 水平方向
            layoutManager.setFlexWrap(FlexWrap.WRAP); // 允许换行
            layoutManager.setJustifyContent(JustifyContent.FLEX_START); // 从左侧开始排列
            layoutManager.setMaxLine(wasExpanded ? 3 : 3); // 恢复之前的最大行数设置，展开最多显示三行
            rvHistory.setLayoutManager(layoutManager);

            // 不允许滑动
            rvHistory.setNestedScrollingEnabled(false);

            // 先移除所有现有的装饰器，避免多次添加导致间距叠加
            for (int i = 0; i < rvHistory.getItemDecorationCount(); i++) {
                rvHistory.removeItemDecorationAt(i);
                // 移除一个后索引会变化，所以需要减少i
                i--;
            }
            historyAdapter.setEditMode(wasInEditMode);

            // 恢复展开状态
            isHistoryExpanded = wasExpanded;

            // 重新添加间距装饰器，间距为20px
            rvHistory.addItemDecoration(new RecyclerView.ItemDecoration() {
                @Override
                public void getItemOffsets(android.graphics.Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {
                    super.getItemOffsets(outRect, view, parent, state);
                    outRect.set(0, 0, 20, 0);
                }
            });

            rvHistory.setAdapter(historyAdapter);
            historyAdapter.updateData(searchHistory);

            // 重新检查和更新折叠图标的状态
            checkAndUpdateExpandButtonVisibility();
        }

        // 如果之前弹框正在显示，在新主题下重新显示
        if (wasDialogShowing) {
            showDialog(true);  // forceShow=true，确保重新创建
            wasDialogShowing = false;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
//        Log.d(TAG, "onResume: Managing UI state when returning to search page");
        
        // 🔥 检测语言环境是否发生变化
        String currentLanguage = getResources().getConfiguration().locale.getLanguage();
        if (lastKnownLanguage != null && !lastKnownLanguage.equals(currentLanguage)) {
            // 语言环境已改变，更新UI
            updateUIForLanguageChange();
        }
        // 更新记录的语言环境
        lastKnownLanguage = currentLanguage;
        
        searchHistory = SearchManager.getSearchHistory(this);
        if (etSearch != null && !etSearch.getText().toString().trim().isEmpty()) {
            if (ivHistoryExpand != null) {
                ivHistoryExpand.setVisibility(View.GONE);
            }
        } else if (historyAdapter != null) {
            historyAdapter.updateData(searchHistory);
            updateHistoryUI();
        }
        // 如果搜索框为空，则打开页面时弹出软键盘
        if (etSearch != null && etSearch.getText().toString().trim().isEmpty()) {
            etSearch.post(() -> {
                etSearch.setFocusable(true);
                etSearch.setFocusableInTouchMode(true);
                etSearch.requestFocus();

                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null && !hasShownKeyboard) {
                    // 强制显示软键盘
                    imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0);
                }
                hasShownKeyboard = true; // ✅ 只弹一次
            });
        }
    }
    /**
     * 调整搜索结果 RecyclerView 的高度，使得所有 item 都显示完整，
     * 超过最大高度则限制为最大高度并可滚动
     */
    private void adjustSearchResultHeight() {
        if (rvResults == null || resultAdapter == null) return;

        int itemCount = resultAdapter.getItemCount();
        if (itemCount == 0) return;

        int maxHeight = 320; // 最大高度 320dp
        int itemHeight = 90; // 每条 item 高度，按实际 item 高度调整
        int totalHeight = itemCount * itemHeight;

        int finalHeight = Math.min(totalHeight, maxHeight);

        // ✅ 注意这里用 ConstraintLayout.LayoutParams
        ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) rvResults.getLayoutParams();
        params.height = finalHeight;
        rvResults.setLayoutParams(params);
        rvResults.requestLayout();
    }
    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause Keyboard hidden by tapping outside");
        hideKeyboard();
    }

    /**
     * 🔥 离场清理（同步 N60AS 3ef3d65）：离开搜索页时无条件收起键盘。
     *
     * 背景：原实现只有 onPause 调用 hideKeyboard()，而 hideKeyboard() 带
     * etSearch.isFocused() 前置条件 —— 搜索框一旦失焦就不会隐藏键盘，
     * 于是 toggleSoftInput(SHOW_FORCED) 建立的"强制可见"状态会残留到下一个页面
     * （首页/手册页无输入框却弹键盘）。
     *
     * 这里在 onStop（真正离开页面）补一次无条件隐藏 + 清除输入焦点，只做清理，
     * 不改变弹键盘的任何逻辑。
     */
    @Override
    protected void onStop() {
        super.onStop();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            // 优先用搜索框的 windowToken；极端情况下 etSearch 尚未附着时退回 DecorView
            View tokenView = (etSearch != null) ? etSearch : getWindow().getDecorView();
            if (tokenView != null && tokenView.getWindowToken() != null) {
                imm.hideSoftInputFromWindow(tokenView.getWindowToken(), 0);
            }
        }
        if (etSearch != null) {
            etSearch.clearFocus();
        }
    }

    @Override
    public void onBackPressed() {
        Log.d(TAG, "onBackPressed Keyboard hidden by tapping outside");
        hideKeyboard();
        super.onBackPressed();
    }

    private void handleSearchDeepLink(Intent intent) {
        if (intent == null) return;
        String keyword = intent.getStringExtra("search_keyword");
        if (keyword != null && !keyword.isEmpty()) {
            Log.d(TAG, "handleSearchDeepLink: keyword=" + keyword);
            etSearch.setText(keyword);
            performSearch(keyword, true, true);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleSearchDeepLink(intent);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(languageReceiver); // 🔥 注销广播防止内存泄漏
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    // 更新UI以响应语言变化
    private void updateUIForLanguageChange() {
        // 更新搜索框提示文字
        if (etSearch != null) {
            etSearch.setHint(getString(R.string.text_edit_hint));
        }
        
        // 更新空数据提示文本
        if (tv_empty_data != null) {
            if (searchResults != null && searchResults.isEmpty()) {
                tv_empty_data.setText(getString(R.string.no_search_result));
            } else if (searchHistory != null && searchHistory.isEmpty()) {
                tv_empty_data.setText(getString(R.string.no_search_history));
            }
        }
        
        // 更新历史记录标题
        TextView tvHistory = findViewById(R.id.tv_history);
        if (tvHistory != null) {
            FontUtils.applyCnFont(tvHistory);
            tvHistory.setText(R.string.label_search_history);
        }
        
        // 通知适配器更新
        if (resultAdapter != null) {
            // 获取当前搜索词以重新应用
            String currentKeyword = etSearch != null ? etSearch.getText().toString() : "";
            resultAdapter.notifyDataSetChanged();
            if (!currentKeyword.isEmpty()) {
                resultAdapter.updateData(searchResults, currentKeyword);
            }
        }
        
        if (historyAdapter != null) {
            historyAdapter.notifyDataSetChanged();
        }
        
        // 更新其他 UI 元素
        if (ivBack != null) {
            // 更新返回按钮的文本描述（如果有的话）
        }
        
        if (ivDelete != null) {
            // 确保删除按钮图标正确
            ivDelete.setImageResource(R.drawable.ic_delete);
        }
        
        // 更新搜索图标
        ImageView ivSearchIcon = findViewById(R.id.iv_search_icon);
        if (ivSearchIcon != null) {
            ivSearchIcon.setImageResource(R.drawable.btn_search_n);
        }
        
        // 更新清空按钮
        if (ivClear != null) {
            ivClear.setImageResource(R.drawable.ic_del_txt);
        }
        
        // 更新状态栏颜色
        StatusBarUtil.setColor(this, getColor(R.color.color_statue_bar));
        
        // 更新背景色
        View root = findViewById(R.id.main);
        if (root != null) {
            root.setBackgroundColor(getColor(R.color.bg_main_color));
        }
        
        // 更新搜索框背景
        View bgSearchBox = findViewById(R.id.bg_search_box);
        if (bgSearchBox != null) {
            bgSearchBox.setBackground(getDrawable(R.drawable.bg_white_radio8));
        }
        
        // 更新文本颜色
        if (etSearch != null) {
            etSearch.setTextColor(getColor(R.color.text_main_black));
            etSearch.setHintTextColor(getColor(R.color.text_light_gray_color));
        }
        
        if (tv_empty_data != null) {
            tv_empty_data.setTextColor(getColor(R.color.text_main_black));
        }
        
        // 更新历史记录相关文本颜色
        TextView tvHistoryLabel = findViewById(R.id.tv_history);
        if (tvHistoryLabel != null) {
            tvHistoryLabel.setTextColor(getColor(R.color.text_search_history));
        }
        
        // 更新无结果页面图片
        ImageView imgNoResult = findViewById(R.id.img_no_result);
        if (imgNoResult != null) {
            imgNoResult.setImageResource(R.drawable.img_no_search_result);
        }
    }
}