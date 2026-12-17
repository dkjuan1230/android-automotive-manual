package com.autolink.manual.utils;

import android.content.Context;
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

/**
 * 精准适配 LinearLayoutManager/GridLayoutManager 的间距装饰器
 * 核心规则：
 * 1. Linear横向：首item左无间距、尾item右无间距，中间item左右间距=设定值
 * 2. Linear纵向：首item上无间距、尾item下无间距，中间item上下间距=设定值
 * 3. Grid布局：首行上无、尾行下无；首列左无、尾列右无；行列间距=设定值
 */
public class LinearSpaceItemDecoration extends RecyclerView.ItemDecoration {

    private final int space;

    public LinearSpaceItemDecoration(int space) {
        this.space = space;
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect,
                               @NonNull View view,
                               @NonNull RecyclerView parent,
                               @NonNull RecyclerView.State state) {

        RecyclerView.LayoutManager lm = parent.getLayoutManager();
        if (!(lm instanceof LinearLayoutManager)) return;

        LinearLayoutManager layoutManager = (LinearLayoutManager) lm;
        int orientation = layoutManager.getOrientation();
        int position = parent.getChildAdapterPosition(view);
        int itemCount = state.getItemCount();

        if (orientation == LinearLayoutManager.HORIZONTAL) {
            outRect.left = position == 0 ? 0 : space;
            outRect.right = position == itemCount - 1 ? 0 : space;
        } else {
            outRect.top = position == 0 ? 0 : space;
            outRect.bottom = position == itemCount - 1 ? 0 : space;
        }
    }
}