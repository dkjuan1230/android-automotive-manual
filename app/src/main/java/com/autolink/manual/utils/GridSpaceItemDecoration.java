package com.autolink.manual.utils;

import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/**
 * 通用 RecyclerView 间距装饰器
 * 适配 LinearLayoutManager（横向/纵向）、GridLayoutManager
 * 边缘 item 无间距，中间 item 均匀分配间距
 */

/**
 * 精准适配 LinearLayoutManager/GridLayoutManager 的间距装饰器
 * 核心规则：
 * 1. Linear横向：首item左无间距、尾item右无间距，中间item左右间距=设定值
 * 2. Linear纵向：首item上无间距、尾item下无间距，中间item上下间距=设定值
 * 3. Grid布局：首行上无、尾行下无；首列左无、尾列右无；行列间距=设定值
 */
public class GridSpaceItemDecoration extends RecyclerView.ItemDecoration {

    private final int spanCount;
    private final int hSpace;
    private final int vSpace;

    public GridSpaceItemDecoration(int spanCount, int hSpace, int vSpace) {
        this.spanCount = spanCount;
        this.hSpace = hSpace;
        this.vSpace = vSpace;
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect,
                               @NonNull View view,
                               @NonNull RecyclerView parent,
                               @NonNull RecyclerView.State state) {

        int position = parent.getChildAdapterPosition(view);
        int itemCount = state.getItemCount();

        int column = position % spanCount;
        int row = position / spanCount;
        int lastRow = (itemCount - 1) / spanCount;

        // 左右
        outRect.left = column == 0 ? 0 : hSpace;
        outRect.right = column == spanCount - 1 ? 0 : hSpace;

        // 上下
        outRect.top = row == 0 ? 0 : vSpace;
        outRect.bottom = row == lastRow ? 0 : vSpace;
    }
}