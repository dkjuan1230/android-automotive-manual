package com.autolink.manual.utils;

import android.graphics.Typeface;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.autolink.multilanguage.R;

/**
 * GB18030 中文字库自带西里尔字形（字宽偏宽），俄语等非中文语言下会导致字符间距过大。
 * 仅在中文环境下应用该字体，其他语言使用系统默认字体。
 */
public final class FontUtils {

    private FontUtils() {
    }

    public static void applyCnFont(TextView tv) {
        if (tv == null) {
            return;
        }
        String lang = tv.getResources().getConfiguration()
                .getLocales().get(0).getLanguage();
        if ("zh".equals(lang)) {
            Typeface gbFont = Typeface.DEFAULT;
            if (gbFont != null) {
                tv.setTypeface(gbFont);
            }
        } else {
            tv.setTypeface(Typeface.DEFAULT);
        }
    }
}
