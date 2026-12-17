package com.autolink.manual.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/**
 * 语音搜索助手类
 * 用于处理语音搜索用户手册特定页面的功能
 */
import android.graphics.Rect;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/**
 * 通用 RecyclerView 间距装饰器
 * 适配 LinearLayoutManager（横向/纵向）、GridLayoutManager
 * 边缘 item 无间距，中间 item 均匀分配间距
 */
import android.graphics.Rect;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/**
 * 精准适配 LinearLayoutManager/GridLayoutManager 的间距装饰器
 * 核心规则：
 * 1. Linear横向：首item左无间距、尾item右无间距，中间item左右间距=设定值
 * 2. Linear纵向：首item上无间距、尾item下无间距，中间item上下间距=设定值
 * 3. Grid布局：首行上无、尾行下无；首列左无、尾列右无；行列间距=设定值
 */
public class ItemDecoration extends RecyclerView.ItemDecoration {
    private final int horizontalSpacing; // 左右间距（px）
    private final int verticalSpacing;   // 上下间距（px）

    public ItemDecoration(int horizontalSpacing, int verticalSpacing) {
        this.horizontalSpacing = horizontalSpacing;
        this.verticalSpacing = verticalSpacing;
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                               @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        RecyclerView.LayoutManager layoutManager = parent.getLayoutManager();
        int itemCount = state.getItemCount();
        int position = parent.getChildAdapterPosition(view);

        if (position == RecyclerView.NO_POSITION || itemCount == 0) {
            outRect.set(0, 0, 0, 0);
            return;
        }

        if (layoutManager instanceof LinearLayoutManager) {
            handleLinearLayout(outRect, (LinearLayoutManager) layoutManager, position, itemCount);
        } else if (layoutManager instanceof GridLayoutManager) {
            handleGridLayout(outRect, (GridLayoutManager) layoutManager, position, itemCount);
        }
    }

    // 处理线性布局
    private void handleLinearLayout(Rect outRect, LinearLayoutManager layoutManager,
                                    int position, int itemCount) {
        int orientation = layoutManager.getOrientation();
        if (orientation == LinearLayoutManager.VERTICAL) {
            // 纵向：首item顶距0，其他item顶距=纵向间距；底距始终0（尾item无额外底距）
            outRect.top = position == 0 ? 0 : verticalSpacing;
            outRect.bottom = 0;
            outRect.left = 0;
            outRect.right = 0;
        } else {
            // 横向：首item左距0，其他item左距=横向间距；右距始终0（尾item无额外右距）
            outRect.left = position == 0 ? 0 : horizontalSpacing;
            outRect.right = 0;
            outRect.top = 0;
            outRect.bottom = 0;
        }
    }

    // 处理网格布局（核心修复：首行top=0，其他行top=纵向间距）
    private void handleGridLayout(Rect outRect,
                                  GridLayoutManager layoutManager,
                                  int position,
                                  int itemCount) {

        int spanCount = layoutManager.getSpanCount();
        int column = position % spanCount; // 第几列（0开始）
        int row = position / spanCount;    // 第几行（0开始）

        // 水平方向：左右平分间距
        outRect.left = horizontalSpacing * column / spanCount;
        outRect.right = horizontalSpacing * (spanCount - column - 1) / spanCount;

        // 垂直方向
        if (row == 0) {
            outRect.top = 0; // 首行不顶
        } else {
            outRect.top = verticalSpacing;
        }

        outRect.bottom = 0;
    }

    // dp转px工具
    public static int dp2px(android.content.Context context, float dp) {
        final float scale = context.getResources().getDisplayMetrics().density;
        return (int) (dp * scale + 0.5f);
    }
}