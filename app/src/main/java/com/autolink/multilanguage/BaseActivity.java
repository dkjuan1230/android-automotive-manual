package com.autolink.multilanguage;

import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.Log;
import android.util.SparseArray;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class BaseActivity extends FragmentActivity {

    private static final String TAG = "SavedStateSize";

    // 🔥 androidx SavedStateRegistry 在 onSaveInstanceState 里使用的 key
    private static final String SAVED_STATE_REGISTRY_KEY = "androidx.lifecycle.BundlableSavedStateRegistry.key";
    // 🔥 FragmentManager（含 Fragment/WebView 状态）保存时使用的 key
    private static final String FRAGMENTS_STATE_KEY = "android:support:fragments";

    /**
     * 交给系统之前允许的最大状态体积。
     *
     * <p>Activity 停止时，框架会在 {@code PendingTransactionActions$StopInfo.run()} 里把这个 Bundle
     * 通过 {@code ActivityClient.activityStopped()} 发给 system_server；Binder 事务上限约 1MB
     * （且该缓冲区是整个进程共享的），超限即抛 TransactionTooLargeException。
     * 这里取 256KB，留出 4 倍安全余量。
     */
    private static final int MAX_SAVED_STATE_BYTES = 256 * 1024;
    // 单个条目超过该体积就单独打日志（诊断用）
    private static final int WARN_ENTRY_BYTES = 64 * 1024;

    private WindowInsetsControllerCompat insetsController;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // ❗这里不要 apply
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        // ⭐关键：保证 View 已经存在
        applyUiMode(getResources().getConfiguration());
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        int night = newConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        Log.e("UI_MODE", "night = " + night);
        applyUiMode(newConfig);
    }

    private void applyUiMode(Configuration config) {
        int nightMode = config.uiMode & Configuration.UI_MODE_NIGHT_MASK;

        applySystemBars(nightMode);
        applyWindowBackground();

        // ⭐交给子类
        onNightModeChanged(nightMode);
    }

    protected void onNightModeChanged(int nightMode) {
        // 子类 override
    }

    /* ========== system bar ========== */

    protected void applySystemBars(int nightMode) {
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        WindowInsetsControllerCompat controller = getInsetsController();
        boolean light = nightMode != Configuration.UI_MODE_NIGHT_YES;

        controller.setAppearanceLightStatusBars(light);
        controller.setAppearanceLightNavigationBars(light);
    }

    protected void applyWindowBackground() {
        // ⭐让资源系统处理 night / day
        getWindow().setBackgroundDrawableResource(
                R.color.window_background_color
        );
    }

    private WindowInsetsControllerCompat getInsetsController() {
        if (insetsController == null) {
            insetsController =
                    new WindowInsetsControllerCompat(
                            getWindow(), getWindow().getDecorView()
                    );
        }
        return insetsController;
    }

    /**
     * 🔥 修复 system_app_crash：TransactionTooLargeException（data parcel size ≈34MB，来源 android:support:fragments）。
     *
     * <p>历史现场（N60AS：4 次 monkey 崩溃）：
     * <pre>
     * v58 09-03  parcel 34,107,236B  android:support:fragments 34,103,040B
     * v64 09-12  parcel 34,106,908B  android:support:fragments 34,103,012B  (×2)
     * v64 09-13  parcel 34,107,020B  android:support:fragments 34,103,012B
     * </pre>
     * 体积几乎全在 FragmentManager 状态里（内含 WebView 页面状态），Activity 自身 view 状态只有 ~1.5KB。
     *
     * <p>处理策略（先量体积，再决定是否裁剪）：
     * <ol>
     *   <li>体积正常（≤256KB）→ 原样保留，进程被杀后还能恢复界面；</li>
     *   <li>体积超限 → 打一条按 key / 按 Fragment 拆分的诊断日志，
     *       然后丢弃 Fragment 状态，只保留 Activity 自身状态，确保 activityStopped 的 Binder 事务不超限。</li>
     * </ol>
     *
     * <p>代价：超限时 Fragment 不参与恢复（WebView 本来也无法恢复页面位置）。
     * 本工程所有 Activity 都声明了 configChanges（uiMode/orientation/screenSize/locale/density…），
     * 配置变化不会重建 Activity，因此不依赖系统状态来恢复界面。
     */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        int total = parcelSize(outState);
        if (total <= MAX_SAVED_STATE_BYTES) {
            return; // 体积健康，保持默认行为（可恢复）
        }

        Log.w(TAG, "saved state too large: " + total + " bytes (> " + MAX_SAVED_STATE_BYTES
                + "), activity=" + getClass().getSimpleName()
                + ", dropping fragment state to avoid TransactionTooLargeException");

        // 1) 诊断：先把"谁把状态撑大了"打出来
        logBundleBreakdown("outState", outState, 1);
        logFragmentBreakdown();

        // 2) 兜底：丢弃 Fragment 状态（其中包含 Fragment/View/WebView 的 saved state）
        Bundle registry = outState.getBundle(SAVED_STATE_REGISTRY_KEY);
        if (registry != null) {
            registry.remove(FRAGMENTS_STATE_KEY);
        } else {
            // 结构不符合预期时整体移除状态注册表
            outState.remove(SAVED_STATE_REGISTRY_KEY);
        }

        // 3) 极端兜底：裁剪后仍然超限（例如 Activity 自身状态异常巨大）则整体清空，宁可丢状态也不崩
        int afterDrop = parcelSize(outState);
        if (afterDrop > MAX_SAVED_STATE_BYTES) {
            Log.w(TAG, "still too large after dropping fragments: " + afterDrop + " bytes, clearing all state");
            outState.clear();
        } else {
            Log.w(TAG, "fragment state dropped, saved state is now " + afterDrop + " bytes");
        }
    }

    /**
     * 把 Bundle 按 key 的体积打印出来（只递归 Bundle，深度 2 层），用于定位超大状态来源。
     * 只在体积已经超限时调用，属于"已经出问题"的诊断路径。
     */
    private void logBundleBreakdown(@NonNull String label, @NonNull Bundle bundle, int depth) {
        List<Object[]> entries = new ArrayList<>();
        for (String key : new ArrayList<>(bundle.keySet())) {
            Object value;
            try {
                value = bundle.get(key);
            } catch (Throwable t) {
                continue;
            }
            entries.add(new Object[]{key, value, parcelSizeOfValue(value)});
        }
        Collections.sort(entries, (a, b) -> Integer.compare((Integer) b[2], (Integer) a[2]));

        for (Object[] e : entries) {
            String key = (String) e[0];
            Object value = e[1];
            int size = (Integer) e[2];
            Log.w(TAG, label + " [" + size + "B] " + key);
            if (depth > 1 && value instanceof Bundle && size > WARN_ENTRY_BYTES) {
                logBundleBreakdown(label + " > " + key, (Bundle) value, depth - 1);
            }
        }
    }

    /**
     * 🔥 关键诊断：逐个 Fragment 测量它自己的 saved state 体积。
     *
     * <p>{@link androidx.fragment.app.FragmentManager#saveFragmentInstanceState(Fragment)} 走的是和
     * FragmentManager 保存状态完全相同的逻辑，因此这里量出来的就是该 Fragment 贡献给 34MB 的那一份。
     */
    private void logFragmentBreakdown() {
        try {
            List<Fragment> fragments = getSupportFragmentManager().getFragments();
            Log.w(TAG, "fragment count = " + fragments.size());
            for (Fragment f : fragments) {
                try {
                    Fragment.SavedState saved = getSupportFragmentManager().saveFragmentInstanceState(f);
                    int stateSize = saved == null ? 0 : parcelSizeOfValue(saved);
                    int argsSize = f.getArguments() == null ? 0 : parcelSize(f.getArguments());
                    Log.w(TAG, "fragment " + f + " added=" + f.isAdded()
                            + " state=" + stateSize + "B"
                            + " args=" + argsSize + "B");
                    if (stateSize > WARN_ENTRY_BYTES) {
                        Bundle inner = unwrapSavedState(saved);
                        if (inner != null) {
                            logBundleBreakdown("fragment " + f.getClass().getSimpleName(), inner, 2);
                        }
                        View view = f.getView();
                        if (view != null) {
                            SparseArray<Parcelable> container = new SparseArray<>();
                            view.saveHierarchyState(container);
                            Log.w(TAG, "  view hierarchy state = " + parcelSizeOfValue(container) + "B");
                        }
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "measure fragment failed: " + f.getClass().getName(), t);
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "logFragmentBreakdown failed", t);
        }
    }

    /**
     * 诊断用：取出 {@link Fragment.SavedState} 内部的 Bundle。
     */
    @Nullable
    private static Bundle unwrapSavedState(@Nullable Fragment.SavedState savedState) {
        if (savedState == null) return null;
        Parcel parcel = Parcel.obtain();
        try {
            parcel.writeValue(savedState);
            int total = parcel.dataSize();
            parcel.setDataPosition(0);
            int tag = parcel.readInt();
            String className = parcel.readString();
            Bundle state = parcel.readBundle(BaseActivity.class.getClassLoader());
            Log.w(TAG, "  saved-state: tag=" + tag + ", class=" + className + ", parcel=" + total + "B");
            return state;
        } catch (Throwable t) {
            Log.w(TAG, "unwrapSavedState failed", t);
            return null;
        } finally {
            parcel.recycle();
        }
    }

    /** 用真实 Parcel 序列化测量 Bundle 体积（与 Binder 事务里的大小口径一致）。 */
    private static int parcelSize(@NonNull Bundle bundle) {
        Parcel parcel = Parcel.obtain();
        try {
            parcel.writeBundle(bundle);
            return parcel.dataSize();
        } catch (Throwable t) {
            Log.w(TAG, "parcelSize(bundle) failed", t);
            return 0;
        } finally {
            parcel.recycle();
        }
    }

    /** 用真实 Parcel 序列化测量单个值（Bundle 中一个 key 的体积）。 */
    private static int parcelSizeOfValue(@Nullable Object value) {
        Parcel parcel = Parcel.obtain();
        try {
            parcel.writeValue(value);
            return parcel.dataSize();
        } catch (Throwable t) {
            return 0;
        } finally {
            parcel.recycle();
        }
    }
}
