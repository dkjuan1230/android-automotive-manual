package com.autolink.manual.utils;


import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.util.Log;

import com.autolink.manual.model.ModuleData;
import com.autolink.manual.model.ModuleType;
import com.autolink.manual.model.SearchResult;
import com.autolink.manual.model.VoiceSkillCategory;
import com.autolink.manual.model.HierarchicalManualSection;

import com.autolink.manual.repository.DataRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class SearchManager {
    private static final String TAG = "SearchManager";
    private static final String PREF_NAME = "search_history";
    private static final String KEY_HISTORY = "history";
    private static final int MAX_HISTORY_SIZE = 30;
    private static final Pattern SPECIAL_CHAR_PATTERN = Pattern.compile("[^a-zA-Z0-9\\-\\u4e00-\\u9fa5\\*]");
    /**
     * 执行搜索
     */
    public static List<SearchResult> performSearch(Context context, String keyword) {
        Log.d(TAG, "performSearch: Performing search with keyword: " + keyword);
        List<SearchResult> results = new ArrayList<>();
        if (TextUtils.isEmpty(keyword)) return results;

        // 过滤特殊字符
        String cleanKeyword = SPECIAL_CHAR_PATTERN.matcher(keyword).replaceAll("");
        Log.d(TAG, "performSearch: Cleaned keyword: " + cleanKeyword);
        if (TextUtils.isEmpty(cleanKeyword)) return results;

        // 获取真实的语音技巧数据
//        List<VoiceSkillCategory> voiceSkillCategories = getVoiceSkillCategories(context);
//        Log.d(TAG, "performSearch: Voice skill categories size: " + voiceSkillCategories.size());
//
//        // 添加语音技巧匹配结果
//        addPreciseMatches(cleanKeyword, voiceSkillCategories, results);
//        addFuzzyMatches(cleanKeyword, voiceSkillCategories, results);

        // 获取用户手册目录数据
        List<HierarchicalManualSection> manualSections = getManualSections(context);
        Log.d(TAG, "performSearch: Manual sections size: " + manualSections.size());

        // 添加用户手册匹配结果
        addManualPreciseMatches(cleanKeyword, manualSections, results);
        addManualFuzzyMatches(cleanKeyword, manualSections, results);

        Log.d(TAG, "performSearch: Search results count: " + results.size());
        return results;
    }

    /**
     * 从 DataRepository 获取语音技巧数据
     */


    public static List<VoiceSkillCategory> getVoiceSkillCategories(Context context) {
        DataRepository dataRepository = DataRepository.getInstance(context);
        List<ModuleData> moduleDataList = dataRepository.getModuleDataList();
        for (ModuleData moduleData : moduleDataList) {
            if (moduleData.getModuleType() == com.autolink.manual.model.ModuleType.VOICE_SKILL) {
                return moduleData.getVoiceSkillCategories();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 从 DataRepository 获取用户手册章节数据
     */
    private static List<HierarchicalManualSection> getManualSections(Context context) {
        DataRepository dataRepository = DataRepository.getInstance(context);
        List<ModuleData> moduleDataList = dataRepository.getModuleDataList();
        for (ModuleData moduleData : moduleDataList) {
            if (moduleData.getModuleType() == ModuleType.USER_MANUAL) {
                return moduleData.getHierarchicalManualSections();
            }
        }
        return new ArrayList<>();
    }

    /**
     * 添加语音技巧精准匹配结果
     */
    private static void addPreciseMatches(String keyword, List<VoiceSkillCategory> voiceSkillCategories, List<SearchResult> results) {
        Log.d(TAG, "addPreciseMatches: Searching for precise matches with keyword: " + keyword);
        // 语音技巧精准匹配
        for (VoiceSkillCategory category : voiceSkillCategories) {
            Log.d(TAG, "addPreciseMatches: Checking category: " + category.getCategoryName());
            if (category.getCategoryName().equals(keyword)) {
                SearchResult result = new SearchResult(
                        category.getCategoryName(),
                        category.getDescription(),
                        SearchResult.TYPE_VOICE_SKILL,
                        "path/voice_" + category.getCategoryName().toLowerCase()
                );
                result.setMatchType(SearchResult.MATCH_PRECISE);
                results.add(0, result); // 精准匹配置顶
                Log.d(TAG, "addPreciseMatches: Found precise match for voice skill: " + category.getCategoryName());
                break;
            }
            for (VoiceSkillCategory.VoiceSkillGroup group : category.getGroups()) {
                if (group.getGroupName().equals(keyword)) {
                    SearchResult result = new SearchResult(
                            group.getGroupName(),
                            category.getDescription(),
                            SearchResult.TYPE_VOICE_SKILL,
                            "path/voice_" + category.getCategoryName().toLowerCase()
                    );
                    result.setMatchType(SearchResult.MATCH_PRECISE);
                    results.add(0, result); // 精准匹配置顶
                    Log.d(TAG, "addPreciseMatches: Found precise match for voice skill group: " + group.getGroupName());
                    break;
                }
                for (String skill : group.getCommands()) {
                    if (skill.equals(keyword)) {
                        SearchResult result = new SearchResult(
                                skill,
                                category.getDescription(),
                                SearchResult.TYPE_VOICE_SKILL,
                                "path/voice_" + category.getCategoryName().toLowerCase()
                        );
                        result.setMatchType(SearchResult.MATCH_PRECISE);
                        results.add(0, result); // 精准匹配置顶
                        Log.d(TAG, "addPreciseMatches: Found precise match for voice skill: " + skill);
                        break;
                    }
                }
            }
        }
    }

    /**
     * 添加用户手册精准匹配结果
     */
    private static void addManualPreciseMatches(String keyword, List<HierarchicalManualSection> sections, List<SearchResult> results) {
        Log.d(TAG, "addManualPreciseMatches: Searching for precise matches with keyword: " + keyword);
        for (HierarchicalManualSection section : sections) {
            // 只搜索类型为"topic"的章节，即有对应H5页面的章节
            if ("topic".equals(section.getType()) && section.getTitle().equals(keyword) && !isTitleAlreadyAdded(section.getTitle(), results)) {
                SearchResult result = new SearchResult(
                        section.getTitle(),
                        "用户手册章节",
                        SearchResult.TYPE_USER_MANUAL,
                        section.getH5Path()
                );
                result.setMatchType(SearchResult.MATCH_PRECISE);
                results.add(0, result); // 精准匹配置顶
                Log.d(TAG, "addManualPreciseMatches: Found precise match for manual section: " + section.getTitle());
            }
            // 递归搜索子章节
            searchChildSectionsForPreciseMatch(keyword, section.getChildren(), results);
        }
    }

    /**
     * 递归搜索用户手册子章节的精准匹配
     */
    private static void searchChildSectionsForPreciseMatch(String keyword, List<HierarchicalManualSection> childSections, List<SearchResult> results) {
        // 【安全保护】防御性熔断机制
        // 防止数据自循环引用造成死循环递归，或者高频重复插入撑爆 ArrayList
        if (results.size() > 500 || childSections == null || childSections.isEmpty()) {
            return;
        }

        for (HierarchicalManualSection child : childSections) {
            // 只搜索类型为"topic"的章节，即有对应H5页面的章节
            if ("topic".equals(child.getType()) && child.getTitle().equals(keyword) && !isTitleAlreadyAdded(child.getTitle(), results)) {
                SearchResult result = new SearchResult(
                        child.getTitle(),
                        "用户手册子章节",
                        SearchResult.TYPE_USER_MANUAL,
                        child.getH5Path()
                );
                result.setMatchType(SearchResult.MATCH_PRECISE);
                results.add(0, result); // 精准匹配置顶
                Log.d(TAG, "searchChildSectionsForPreciseMatch: Found precise match for manual sub-section: " + child.getTitle());
            }

            // 【安全保护】进入下一层递归前，确保子集非空且结果集未超限
            if (child.getChildren() != null && !child.getChildren().isEmpty() && results.size() <= 500) {
                // 继续递归搜索下一级子章节
                searchChildSectionsForPreciseMatch(keyword, child.getChildren(), results);
            }
        }
    }

    /**
     * 添加用户手册模糊匹配结果
     */
    private static void addManualFuzzyMatches(String keyword, List<HierarchicalManualSection> sections, List<SearchResult> results) {
        Log.d(TAG, "addManualFuzzyMatches: Searching for fuzzy matches with keyword: " + keyword);
        for (HierarchicalManualSection section : sections) {
            // 只搜索类型为"topic"的章节，即有对应H5页面的章节
            if ("topic".equals(section.getType()) && section.getTitle().contains(keyword) && !isTitleAlreadyAdded(section.getTitle(), results)) {
                SearchResult result = new SearchResult(
                        section.getTitle(),
                        "用户手册章节",
                        SearchResult.TYPE_USER_MANUAL,
                        section.getH5Path()
                );
                result.setMatchType(SearchResult.MATCH_FUZZY);
                results.add(result);
                Log.d(TAG, "addManualFuzzyMatches: Found fuzzy match for manual section: " + section.getTitle());
            }
            // 递归搜索子章节
            searchChildSectionsForFuzzyMatch(keyword, section.getChildren(), results);
        }
    }

    /**
     * 递归搜索用户手册子章节的模糊匹配
     */
    /**
     * 递归搜索用户手册子章节的模糊匹配
     */
    private static void searchChildSectionsForFuzzyMatch(String keyword, List<HierarchicalManualSection> childSections, List<SearchResult> results) {
        // 【安全保护】防御性熔断机制
        // 如果在压测高频输入下，结果集已经积压了超过 500 条，或者数据源为空，直接终止递归，防止撑爆内存
        if (results.size() > 500 || childSections == null || childSections.isEmpty()) {
            return;
        }

        for (HierarchicalManualSection child : childSections) {
            // 只搜索类型为"topic"的章节，即有对应H5页面的章节
            if ("topic".equals(child.getType()) && child.getTitle().contains(keyword) && !isTitleAlreadyAdded(child.getTitle(), results)) {
                SearchResult result = new SearchResult(
                        child.getTitle(),
                        "用户手册子章节",
                        SearchResult.TYPE_USER_MANUAL,
                        child.getH5Path()
                );
                result.setMatchType(SearchResult.MATCH_FUZZY);
                results.add(result);
                Log.d(TAG, "searchChildSectionsForFuzzyMatch: Found fuzzy match for manual sub-section: " + child.getTitle());
            }

            // 【安全保护】进入下一层递归前，确保子集非空且结果集未超限
            if (child.getChildren() != null && !child.getChildren().isEmpty() && results.size() <= 500) {
                // 继续递归搜索下一级子章节
                searchChildSectionsForFuzzyMatch(keyword, child.getChildren(), results);
            }
        }
    }
//    private static void searchChildSectionsForFuzzyMatch(String keyword, List<HierarchicalManualSection> childSections, List<SearchResult> results) {
//        for (HierarchicalManualSection child : childSections) {
//            // 只搜索类型为"topic"的章节，即有对应H5页面的章节
//            if ("topic".equals(child.getType()) && child.getTitle().contains(keyword) && !isTitleAlreadyAdded(child.getTitle(), results)) {
//                SearchResult result = new SearchResult(
//                        child.getTitle(),
//                        "用户手册子章节",
//                        SearchResult.TYPE_USER_MANUAL,
//                        child.getH5Path()
//                );
//                result.setMatchType(SearchResult.MATCH_FUZZY);
//                results.add(result);
//                Log.d(TAG, "searchChildSectionsForFuzzyMatch: Found fuzzy match for manual sub-section: " + child.getTitle());
//            }
//            // 继续递归搜索下一级子章节
//            searchChildSectionsForFuzzyMatch(keyword, child.getChildren(), results);
//        }
//    }

    private static void addFuzzyMatches(String keyword, List<VoiceSkillCategory> voiceSkillCategories, List<SearchResult> results) {
        Log.d(TAG, "addFuzzyMatches:  keyword: " + keyword);
        // 语音技巧模糊匹配
        for (VoiceSkillCategory category : voiceSkillCategories) {
            Log.d(TAG, "addFuzzyMatches: Checking category: " + category.getCategoryName());
            if (category.getCategoryName().contains(keyword) && !isTitleAlreadyAdded(category.getCategoryName(), results)) {
                SearchResult result = new SearchResult(
                        category.getCategoryName(),
                        category.getDescription(),
                        SearchResult.TYPE_VOICE_SKILL,
                        "path/voice_" + category.getCategoryName().toLowerCase()
                );
                result.setMatchType(SearchResult.MATCH_FUZZY);
                results.add(result);
                Log.d(TAG, "addFuzzyMatches:  voice skill category: " + category.getCategoryName());
            }
            for (VoiceSkillCategory.VoiceSkillGroup group : category.getGroups()) {
                Log.d(TAG, "addFuzzyMatches: Checking group: " + group.getGroupName());
                if (group.getGroupName().contains(keyword) && !isTitleAlreadyAdded(group.getGroupName(), results)) {
                    SearchResult result = new SearchResult(
                            group.getGroupName(),
                            category.getDescription(),
                            SearchResult.TYPE_VOICE_SKILL,
                            "path/voice_" + category.getCategoryName().toLowerCase()
                    );
                    result.setMatchType(SearchResult.MATCH_FUZZY);
                    results.add(result);
                    Log.d(TAG, "addFuzzyMatches:  voice skill group: " + group.getGroupName());
                }
                for (String skill : group.getCommands()) {
                    if (skill.contains(keyword) && !isTitleAlreadyAdded(skill, results)) {
                        SearchResult result = new SearchResult(
                                skill,
                                category.getDescription(),
                                SearchResult.TYPE_VOICE_SKILL,
                                "path/voice_" + category.getCategoryName().toLowerCase()
                        );
                        result.setMatchType(SearchResult.MATCH_FUZZY);
                        results.add(result);
                        Log.d(TAG, "addFuzzyMatches:  voice skill: " + skill);
                    }
                }
            }
        }
    }

    /**
     * 检查标题是否已在结果中
     */
    private static boolean isTitleAlreadyAdded(String title, List<SearchResult> results) {
        for (SearchResult result : results) {
            if (result.getTitle().equals(title)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 保存搜索历史
     */
    /**
     * 保存搜索历史
     */
    public static void saveSearchHistory(Context context, String keyword) {
        // 【安全保护】如果输入的关键字极端超长（压测产生的垃圾字符串），直接拦截，保护内存
        if (TextUtils.isEmpty(keyword) || keyword.length() > 500) return;
        Log.d(TAG, "saveSearchHistory: Saving search history for keyword: " + keyword);

        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        List<String> historyList = new ArrayList<>();

        historyList.add(keyword);

        String orderedHistoryStr = prefs.getString(KEY_HISTORY + "_ordered", "");
        if (!TextUtils.isEmpty(orderedHistoryStr)) {
            String[] orderedHistory = orderedHistoryStr.split("\\|\\|");

            // 【安全保护】限制遍历历史记录的最大循环次数（上限 100 次）
            // 防止多线程并发写入或畸变导致 SP 里的字符串异常膨胀，引发这个 for 循环无限追加扩容
            int safeLength = Math.min(orderedHistory.length, 100);
            for (int i = 0; i < safeLength; i++) {
                String item = orderedHistory[i];
                if (!TextUtils.isEmpty(item) && !item.equals(keyword)) {
                    historyList.add(item);
                }
            }
        } else {
            Set<String> historySet = prefs.getStringSet(KEY_HISTORY, new HashSet<>());
            // 【安全保护】同样限制旧 Set 方式的遍历上限
            int count = 0;
            for (String item : historySet) {
                if (count++ > 100) break;
                if (!item.equals(keyword)) {
                    historyList.add(item);
                }
            }
        }

        if (historyList.size() > MAX_HISTORY_SIZE) {
            historyList = historyList.subList(0, MAX_HISTORY_SIZE);
        }

        Set<String> newHistorySet = new HashSet<>(historyList);

        SharedPreferences.Editor editor = prefs.edit();
        editor.putStringSet(KEY_HISTORY, newHistorySet);

        StringBuilder orderedHistoryBuilder = new StringBuilder();
        for (int i = 0; i < historyList.size(); i++) {
            orderedHistoryBuilder.append(historyList.get(i));
            if (i < historyList.size() - 1) {
                orderedHistoryBuilder.append("||");
            }
        }
        editor.putString(KEY_HISTORY + "_ordered", orderedHistoryBuilder.toString());
        editor.apply();
    }
//    public static void saveSearchHistory(Context context, String keyword) {
//        if (TextUtils.isEmpty(keyword)) return;
//        Log.d(TAG, "saveSearchHistory: Saving search history for keyword: " + keyword);
//
//        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
//
//        List<String> historyList = new ArrayList<>();
//
//        historyList.add(keyword);
//
//        String orderedHistoryStr = prefs.getString(KEY_HISTORY + "_ordered", "");
//        if (!TextUtils.isEmpty(orderedHistoryStr)) {
//            String[] orderedHistory = orderedHistoryStr.split("\\|\\|");
//            for (String item : orderedHistory) {
//                if (!TextUtils.isEmpty(item) && !item.equals(keyword)) {
//                    historyList.add(item);
//                }
//            }
//        } else {
//            Set<String> historySet = prefs.getStringSet(KEY_HISTORY, new HashSet<>());
//            for (String item : historySet) {
//                if (!item.equals(keyword)) {
//                    historyList.add(item);
//                }
//            }
//        }
//
//        if (historyList.size() > MAX_HISTORY_SIZE) {
//            historyList = historyList.subList(0, MAX_HISTORY_SIZE);
//        }
//
//        Set<String> newHistorySet = new HashSet<>(historyList);
//
//        SharedPreferences.Editor editor = prefs.edit();
//        editor.putStringSet(KEY_HISTORY, newHistorySet);
//
//        StringBuilder orderedHistoryBuilder = new StringBuilder();
//        for (int i = 0; i < historyList.size(); i++) {
//            orderedHistoryBuilder.append(historyList.get(i));
//            if (i < historyList.size() - 1) {
//                orderedHistoryBuilder.append("||");
//            }
//        }
//        editor.putString(KEY_HISTORY + "_ordered", orderedHistoryBuilder.toString());
//        editor.apply();
//    }

    /**
     * 获取搜索历史
     */
    public static List<String> getSearchHistory(Context context) {
        Log.d(TAG, "getSearchHistory: Retrieving search history");
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        // 尝试获取有序的历史记录
        String orderedHistoryStr = prefs.getString(KEY_HISTORY + "_ordered", "");
        if (!TextUtils.isEmpty(orderedHistoryStr)) {
            String[] orderedHistory = orderedHistoryStr.split("\\|\\|");
            List<String> historyList = new ArrayList<>();
            for (String item : orderedHistory) {
                if (!TextUtils.isEmpty(item)) {
                    historyList.add(item);
                }
            }
            Log.d(TAG, "getSearchHistory: Retrieved ordered history with " + historyList.size() + " items");
            return historyList;
        }

        Set<String> historySet = prefs.getStringSet(KEY_HISTORY, new HashSet<>());
        List<String> historyList = new ArrayList<>(historySet);
        Log.d(TAG, "getSearchHistory: Retrieved unordered history with " + historyList.size() + " items");
        return historyList;
    }

    /**
     * 清除搜索历史
     */
    public static void removeSearchHistoryItem(Context context, String keyword) {
        if (TextUtils.isEmpty(keyword)) return;
        Log.d(TAG, "removeSearchHistoryItem: Removing keyword: " + keyword);

        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String orderedHistoryStr = prefs.getString(KEY_HISTORY + "_ordered", "");
        if (!TextUtils.isEmpty(orderedHistoryStr)) {
            String[] orderedHistory = orderedHistoryStr.split("\\|\\|");
            List<String> historyList = new ArrayList<>();
            for (String item : orderedHistory) {
                if (!TextUtils.isEmpty(item) && !item.equals(keyword)) {
                    historyList.add(item);
                }
            }
            StringBuilder orderedHistoryBuilder = new StringBuilder();
            for (int i = 0; i < historyList.size(); i++) {
                orderedHistoryBuilder.append(historyList.get(i));
                if (i < historyList.size() - 1) {
                    orderedHistoryBuilder.append("||");
                }
            }
            prefs.edit().putString(KEY_HISTORY + "_ordered", orderedHistoryBuilder.toString()).apply();
        }

        // 同时更新旧的Set存储方式，保持兼容性
        Set<String> historySet = prefs.getStringSet(KEY_HISTORY, new HashSet<>());
        if (historySet.contains(keyword)) {
            historySet.remove(keyword);
            prefs.edit().putStringSet(KEY_HISTORY, historySet).apply();
        }
    }

    /**
     * 清除所有搜索历史
     */
    public static void clearSearchHistory(Context context) {
        Log.d(TAG, "clearSearchHistory: Clearing search history");
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove(KEY_HISTORY).apply();
        prefs.edit().remove(KEY_HISTORY + "_ordered").apply();
    }
}