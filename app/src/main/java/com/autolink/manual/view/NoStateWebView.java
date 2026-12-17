package com.autolink.manual.view;

import android.content.Context;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.webkit.WebView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * 永不参与 View 状态保存的 WebView。
 *
 * <p>背景：本项目多次因 saved state 体积过大（34MB / 58MB）触发
 * {@code android.os.TransactionTooLargeException}（Activity 停止时随 activityStopped 的
 * Binder 事务发送，上限约 1MB）。
 *
 * <p>只调用 {@code setSaveEnabled(false)} 并不可靠：
 * <ul>
 *   <li>{@code View.dispatchSaveInstanceState()} 只负责"自己"是否保存，
 *       而 {@code ViewGroup.dispatchSaveInstanceState()} 在遍历子 View 时判断的是
 *       {@code PARENT_SAVE_DISABLED}，与 saveEnabled 不是同一个标志位；</li>
 *   <li>WebView 内部还挂着 Chromium 自己的子 View 容器，存哪一层、存多少完全由实现决定。</li>
 * </ul>
 *
 * <p>这里直接覆写 {@code dispatchSaveInstanceState / dispatchRestoreInstanceState} 且不调用 super，
 * 既不会保存 WebView 自身的状态，也不会再向下遍历它的子 View，从根上切断这条路径。
 *
 * <p>副作用：WebView 本来也无法恢复页面位置（见 N60AS commit 022c70f），因此不恢复状态没有功能损失。
 */
public class NoStateWebView extends WebView {

    public NoStateWebView(@NonNull Context context) {
        super(context);
    }

    public NoStateWebView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public NoStateWebView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void dispatchSaveInstanceState(@NonNull SparseArray<Parcelable> container) {
        // 故意不调用 super：既不保存自身状态，也不遍历子 View（WebView 内部还有 Chromium 的子 View 容器）
    }

    @Override
    protected void dispatchRestoreInstanceState(@NonNull SparseArray<Parcelable> container) {
        // 故意不调用 super：不做任何状态恢复
    }
}
