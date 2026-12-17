package com.autolink.manual.util;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.autolink.multilanguage.MainActivity;
import com.autolink.manual.fragment.UserManualFragment;
import com.autolink.manual.model.HierarchicalManualSection;

import java.util.List;

/**
 * 语音搜索助手类
 * 用于处理语音搜索用户手册特定页面的功能
 */
public class VoiceSearchHelper {
    private static final String TAG = "VoiceSearchHelper";
    
    // 语音搜索相关常量
    public static final String ACTION_VOICE_SEARCH = "com.autolink.manual.ACTION_VOICE_SEARCH";
    public static final String EXTRA_SEARCH_KEYWORD = "search_keyword";
    public static final String EXTRA_SEARCH_HTML_PATH = "search_html_path";
    
    /**
     * 创建用于语音搜索用户手册特定页面的Intent
     * 语音助手可以调用此方法，传入搜索关键词，跳转到对应的用户手册页面
     * 
     * @param context 上下文对象
     * @param keyword 搜索关键词，例如"氛围灯"
     * @return 配置好的Intent对象
     */
    public static Intent createVoiceSearchIntent(Context context, String keyword) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setAction(ACTION_VOICE_SEARCH);
        intent.putExtra(EXTRA_SEARCH_KEYWORD, keyword);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }
    
    /**
     * 搜索并导航到相关章节
     * 
     * @param context 上下文对象
     * @param fragment 用户手册Fragment
     * @param keyword 搜索关键词
     */
    public static void searchAndNavigateToSection(Context context, UserManualFragment fragment, String keyword) {
        if (context == null || fragment == null || keyword == null || keyword.isEmpty()) {
            Log.d(TAG, "Invalid parameters for search");
            return;
        }
        
        Log.d(TAG, "Searching for keyword: " + keyword);
        
        // 检测关键词是否为HTML路径格式
        if (isHtmlPath(keyword)) {
            Log.d(TAG, "Detected HTML path format in keyword, using HTML path navigation instead");
            // 如果关键词看起来像HTML路径，使用HTML路径导航逻辑
            navigateByHtmlPath(context, fragment, keyword);
        }
    }
    
    /**
     * 通过HTML路径直接导航到相关章节
     * 
     * @param context 上下文对象
     * @param fragment 用户手册Fragment
     * @param htmlPath HTML文件路径
     */
    public static void navigateByHtmlPath(Context context, UserManualFragment fragment, String htmlPath) {
        if (context == null || fragment == null || htmlPath == null || htmlPath.isEmpty()) {
            Log.d(TAG, "Invalid parameters for HTML path navigation");
            return;
        }
        
        Log.d(TAG, "Navigating by HTML path: " + htmlPath);
        
        // 直接加载指定的HTML路径页面，并选中对应的导航项
        fragment.loadAndSelectByHtmlPath(htmlPath);
    }
    
    /**
     * 根据HTML路径查找对应的章节
     * 
     * @param sections 章节列表
     * @param htmlPath 要查找的HTML路径
     * @return 找到的章节，如果未找到则返回null
     */
    public static HierarchicalManualSection findSectionByHtmlPath(List<HierarchicalManualSection> sections, String htmlPath) {
        if (sections == null || htmlPath == null || htmlPath.isEmpty()) {
            return null;
        }
        
        String fileName = htmlPath.substring(htmlPath.lastIndexOf('/') + 1);
        Log.d(TAG, "Searching for file name: " + fileName);
        
        for (HierarchicalManualSection section : sections) {
            HierarchicalManualSection result = findSectionByHtmlPathRecursively(section, fileName);
            if (result != null) {
                return result;
            }
        }
        
        return null;
    }
    
    /**
     * 判断字符串是否为HTML路径格式
     * 
     * @param text 要检查的文本
     * @return 如果是HTML路径格式返回true，否则返回false
     */
    private static boolean isHtmlPath(String text) {
        if (text.endsWith(".html") || text.endsWith(".htm")) {
            return true;
        }
        
        // 检查是否包含典型的HTML路径模式
        if (text.contains("content/") || text.contains("userguide/") || text.contains("n50ai_om_")) {
            return true;
        }
        
        return false;
    }
    
    /**
     * 递归查找章节及其子章节
     * 
     * @param section 当前章节
     * @param fileName 文件名
     * @return 找到的章节，如果未找到则返回null
     */
    private static HierarchicalManualSection findSectionByHtmlPathRecursively(HierarchicalManualSection section, String fileName) {
        if (section != null && section.getH5Path() != null && section.getH5Path().contains(fileName)) {
            return section;
        }
        
        if (section != null && section.hasChildren()) {
            for (HierarchicalManualSection child : section.getChildren()) {
                HierarchicalManualSection result = findSectionByHtmlPathRecursively(child, fileName);
                if (result != null) {
                    return result;
                }
            }
        }
        
        return null;
    }
}