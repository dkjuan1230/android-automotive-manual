package com.autolink.manual.view;

import android.content.Context;

import androidx.recyclerview.widget.RecyclerView;
import com.google.android.flexbox.FlexboxLayoutManager;
import com.google.android.flexbox.FlexLine;
import java.util.List;

public class MaxLineFlexboxLayoutManager extends FlexboxLayoutManager {

    private int maxLine = -1; // 默认不限制行数

    public MaxLineFlexboxLayoutManager(Context context) {
        super(context);
    }

    public MaxLineFlexboxLayoutManager(Context context, int flexDirection) {
        super(context, flexDirection);
    }

    public MaxLineFlexboxLayoutManager(Context context, int flexDirection, int flexWrap) {
        super(context, flexDirection, flexWrap);
    }

    /**
     * 设置最大显示行数
     * @param maxLine 最大行数。小于等于0表示不限制。
     */
    public void setMaxLine(int maxLine) {
        if (this.maxLine != maxLine) {
            this.maxLine = maxLine;
            // 触发重新布局
            requestLayout();
        }
    }

    /**
     * 核心方法：在布局过程中，清除超出最大行数限制的行。
     */
    @Override
    public List<FlexLine> getFlexLinesInternal() {
        List<FlexLine> flexLines = super.getFlexLinesInternal();
        if (maxLine > 0 && flexLines.size() > maxLine) {
            // 清除从最大行数开始到列表末尾的所有行:cite[1]:cite[2]
            flexLines.subList(maxLine, flexLines.size()).clear();
        }
        return flexLines;
    }
}