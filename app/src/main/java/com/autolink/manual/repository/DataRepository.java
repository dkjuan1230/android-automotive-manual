package com.autolink.manual.repository;

import android.content.Context;
import android.util.Log;

import com.autolink.multilanguage.R;
import com.autolink.manual.model.FunctionCard;
import com.autolink.manual.model.ManualSection;
import com.autolink.manual.model.ModuleData;
import com.autolink.manual.model.ModuleType;
import com.autolink.manual.model.VoiceSkillCategory;
import com.autolink.manual.model.HierarchicalManualSection;
import com.autolink.manual.utils.CarSystemUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DataRepository {
    private static DataRepository instance;
    private List<ModuleData> moduleDataList;
    private Context context;
    private boolean isExtendedRangeVehicle;
    private String jsonContent;
    private String currentLanguage; // 新增：记录当前加载的是哪种语言


    private DataRepository(Context context) {
        this.context = context.getApplicationContext(); // 防止内存泄漏
        this.isExtendedRangeVehicle = CarSystemUtils.isExtendedRangeVehicle();
        refreshData(this.context); // 初始加载数据
    }

    public static DataRepository getInstance(Context context) {
        if (instance == null) {
            instance = new DataRepository(context);
        } else {
            // 切后台回来后，检查当前系统语言是否与记录的一致
            // 🔥 统一用 getSystemLanguage()（application context）作为唯一语言来源，
            // 与 refreshData 记录 currentLanguage 的来源保持同源，
            // 避免出现"判定到语言变了，但重载 JSON 时又取回旧语言"的不一致
            if (!instance.getSystemLanguage().equals(instance.currentLanguage)) {
                instance.refreshData(instance.context); // 语言变了，执行刷新
            }
        }
        return instance;
    }

    public void refreshData(Context context) {
        this.currentLanguage = getSystemLanguage();
        // 必须先重新初始化列表，否则数据会重复
        moduleDataList = new ArrayList<>();
        initModuleData();
    }

    public List<ModuleData> getModuleDataList() {
        String sysLang = getSystemLanguage();
        if (!sysLang.equals(currentLanguage)) {
            Log.d("DataRepository", "Language changed -> reload json");
            refreshData(context);
        }
        return moduleDataList != null ? moduleDataList : new ArrayList<>();
    }

    private void initModuleData() {
        moduleDataList = Arrays.asList(
                createHighlightModule(),
                createVoiceSkillModule(),
//                createQuickStartModule(),
                createUserManualModule() // 用户手册放在首位
        );
    }

    private ModuleData createQuickStartModule() {
        ModuleData module = new ModuleData(context.getString(R.string.quick_start_title), ModuleType.QUICK_START);
        module.getFunctionCards().addAll(Arrays.asList(
                new FunctionCard(R.drawable.start_car_guide_one,
                        context.getString(R.string.quick_start_first_title),
                        context.getString(R.string.quick_start_first_subtitle),
                        context.getString(R.string.quick_start_first_description),
                        R.raw.h01),
                new FunctionCard(R.drawable.start_car_guide_two,
                        context.getString(R.string.quick_start_second_title),
                        context.getString(R.string.quick_start_second_subtitle),
                        context.getString(R.string.quick_start_second_description),
                        R.raw.h02),
                new FunctionCard(R.drawable.start_car_guide_three,
                        context.getString(R.string.quick_start_third_title),
                        context.getString(R.string.quick_start_third_subtitle),
                        context.getString(R.string.quick_start_third_description),
                        R.raw.h03)
        ));
        return module;
    }
    private ModuleData createHighlightModule() {
        ModuleData module = new ModuleData(context.getString(R.string.highlight_title), ModuleType.HIGHLIGHT);
        module.getTopBnner().addAll(Arrays.asList(
                new FunctionCard(R.drawable.ic_highlight_appearance, // 图片  数据临时编的
                        "跨屏互联", // title 对应 textTitle
                        "userguide/content", //folderName 对应 title
                        "n50ai_om_103801.html", //fileName 对应 description
                        R.raw.h02), // 视频
                new FunctionCard(R.drawable.ic_highlight_interior,
                        "超级芯片",
                        "userguide/content", //folderName
                        "n50ai_om_103802.html", //fileName
                        R.raw.h02),
                new FunctionCard(R.drawable.ic_highlight_interaction,
                        "吸顶屏",
                        "userguide/content", //folderName
                        "n50ai_om_103801.html", //fileName
                        R.raw.h02),
                new FunctionCard(R.drawable.ic_highlight_interaction,
                        "智能助手",
                        "userguide/content", //folderName
                        "n50ai_om_103802.html", //fileName
                        R.raw.h02)
        ));
        module.getMustSee().addAll(Arrays.asList(
                new FunctionCard(R.drawable.ic_highlight_intelligent_driving, // 图片
                        "欢迎使用",
                        context.getString(R.string.highlight_appearance_subtitle), //文本标题
                        context.getString(R.string.highlight_appearance_description), //描述
                        R.raw.h02,
                        1), // 视频
                new FunctionCard(R.drawable.ic_highlight_intelligent_driving,
                        "车辆外部",
                        context.getString(R.string.highlight_interior_subtitle),
                        context.getString(R.string.highlight_interior_description),
                        R.raw.h02,
                        2),
                new FunctionCard(R.drawable.ic_highlight_intelligent_driving,
                        "用户须知",
                        context.getString(R.string.highlight_health_subtitle),
                        context.getString(R.string.highlight_health_description),
                        R.raw.h02,
                        2),
                new FunctionCard(R.drawable.ic_highlight_intelligent_driving,
                        "提示信息",
                        context.getString(R.string.highlight_space_subtitle),
                        context.getString(R.string.highlight_space_description),
                        R.raw.h02,
                        2),
                new FunctionCard(R.drawable.ic_highlight_intelligent_driving,
                        "图示信息",
                        context.getString(R.string.highlight_safety_subtitle),
                        context.getString(R.string.highlight_safety_description),
                        R.raw.h02,
                        2),
                new FunctionCard(R.drawable.ic_highlight_intelligent_driving,
                        "回收与环保",
                        context.getString(R.string.highlight_interaction_subtitle),
                        context.getString(R.string.highlight_interaction_description),
                        R.raw.h02,
                        2)
        ));
        module.getFunctionCards().addAll(Arrays.asList(
                new FunctionCard(R.drawable.ic_highlight_appearance, // 图片
                        context.getString(R.string.highlight_appearance_title), // 标题
                        context.getString(R.string.highlight_appearance_subtitle), //文本标题
                        context.getString(R.string.highlight_appearance_description), //描述
                        R.raw.h01), // 视频
                new FunctionCard(R.drawable.ic_highlight_interior,
                        context.getString(R.string.highlight_interior_title),
                        context.getString(R.string.highlight_interior_subtitle),
                        context.getString(R.string.highlight_interior_description),
                        R.raw.h02),
                new FunctionCard(R.drawable.ic_highlight_interaction,
                        context.getString(R.string.highlight_health_title),
                        context.getString(R.string.highlight_health_subtitle),
                        context.getString(R.string.highlight_health_description),
                        R.raw.h03),
                new FunctionCard(R.drawable.ic_highlight_space,
                        context.getString(R.string.highlight_space_title),
                        context.getString(R.string.highlight_space_subtitle),
                        context.getString(R.string.highlight_space_description),
                        R.raw.h01),
                new FunctionCard(R.drawable.ic_highlight_safety,
                        context.getString(R.string.highlight_safety_title),
                        context.getString(R.string.highlight_safety_subtitle),
                        context.getString(R.string.highlight_safety_description),
                        R.raw.h02),
                new FunctionCard(R.drawable.ic_highlight_endurance,
                        context.getString(R.string.highlight_endurance_title),
                        context.getString(R.string.highlight_endurance_subtitle),
                        context.getString(R.string.highlight_endurance_description),
                        R.raw.h03),
                new FunctionCard(R.drawable.ic_highlight_guarantee,
                        context.getString(R.string.highlight_guarantee_title),
                        context.getString(R.string.highlight_guarantee_subtitle),
                        context.getString(R.string.highlight_guarantee_description),
                        R.raw.h01),
                new FunctionCard(R.drawable.ic_highlight_intelligent_driving,
                        context.getString(R.string.highlight_intelligent_driving_title),
                        context.getString(R.string.highlight_intelligent_driving_subtitle),
                        context.getString(R.string.highlight_intelligent_driving_description),
                        R.raw.h02),
                new FunctionCard(R.drawable.ic_highlight_interaction,
                        context.getString(R.string.highlight_interaction_title),
                        context.getString(R.string.highlight_interaction_subtitle),
                        context.getString(R.string.highlight_interaction_description),
                        R.raw.h03)
        ));
        return module;
    }

    private ModuleData createVoiceSkillModule() {
        // 原有的语音技巧模块代码保持不变
        ModuleData module = new ModuleData(context.getString(R.string.voice_skill_title), ModuleType.VOICE_SKILL);

        // 构造语音技巧分类数据（整合所有文案）
        List<VoiceSkillCategory> categories = new ArrayList<>();

        // 0. 免唤醒
        categories.add(new VoiceSkillCategory(
                R.drawable.common_allapp_card_112, // 卡片图片
                R.drawable.common_allapp_card_112, //详情页图片
                context.getString(R.string.voice_skill_car_title),
                context.getString(R.string.voice_skill_car_hint),
                Arrays.asList(
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_car_destination),
                                Arrays.asList(
//                                        context.getString(R.string.voice_skill_car_destination_tip1),
                                        context.getString(R.string.voice_skill_car_destination_tip2),
                                        context.getString(R.string.voice_skill_car_destination_tip6),
                                        context.getString(R.string.voice_skill_car_destination_tip3),
                                        context.getString(R.string.voice_skill_car_destination_tip4),
                                        context.getString(R.string.voice_skill_car_destination_tip5),
                                        context.getString(R.string.voice_skill_car_destination_tip7),
                                        context.getString(R.string.voice_skill_car_destination_tip8)
                                )
                        )
                )
        ));

        // 1. 导航分类
        categories.add(new VoiceSkillCategory(
                R.drawable.common_allapp_navigation_112, // 卡片图片
                R.drawable.common_allapp_navigation_112, //详情页图片
                context.getString(R.string.voice_skill_navigation_title),
                "",
                Arrays.asList(
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_navigation_destination),
                                Arrays.asList(
//                                        context.getString(R.string.voice_skill_navigation_destination_home),
//                                        context.getString(R.string.voice_skill_navigation_destination_company),
                                        context.getString(R.string.voice_skill_navigation_destination_tiananmen),
                                        context.getString(R.string.voice_skill_navigation_destination_tiananmen1)
//                                        context.getString(R.string.voice_skill_navigation_destination_tiananmen2)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_navigation_surrounding_search),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_navigation_surrounding_charging_station),
                                        context.getString(R.string.voice_skill_navigation_surrounding_parking_lot),
                                        context.getString(R.string.voice_skill_navigation_surrounding_supermarket),
                                        context.getString(R.string.voice_skill_navigation_surrounding_car_wash),
                                        context.getString(R.string.voice_skill_navigation_surrounding_charging)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_navigation_map_operation),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_navigation_map_open_traffic),
                                        context.getString(R.string.voice_skill_navigation_map_close_traffic),
                                        context.getString(R.string.voice_skill_navigation_map_switch_2d),
                                        context.getString(R.string.voice_skill_navigation_map_switch_3d),
                                        context.getString(R.string.voice_skill_navigation_map_switch_howlong)
                                )
                        )
                )
        ));

        // 2. 多媒体分类
        categories.add(new VoiceSkillCategory(
                R.drawable.common_allapp_music_112,
                R.drawable.common_allapp_music_112, //详情页图片
                context.getString(R.string.voice_skill_multimedia_title),
                context.getString(R.string.voice_skill_multimedia_hint),
                Arrays.asList(
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_multimedia_play_music),
                                Arrays.asList(
//                                        context.getString(R.string.voice_skill_multimedia_play_music_general),
                                        context.getString(R.string.voice_skill_multimedia_play_music_desire),
                                        context.getString(R.string.voice_skill_multimedia_play_music_specific),
                                        context.getString(R.string.voice_skill_multimedia_play_music_artist)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_multimedia_play_video),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_multimedia_play_video_general),
                                        context.getString(R.string.voice_skill_multimedia_play_video_specific),
                                        context.getString(R.string.voice_skill_multimedia_play_video_specific1)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_multimedia_listen_radio),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_multimedia_listen_radio_general),
                                        context.getString(R.string.voice_skill_multimedia_listen_radio_specific),
                                        context.getString(R.string.voice_skill_multimedia_listen_radio_specific1)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_multimedia_listen_audio),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_multimedia_listen_audio_cross_talk),
                                        context.getString(R.string.voice_skill_multimedia_listen_audio_news),
                                        context.getString(R.string.voice_skill_multimedia_listen_audio_news1)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_multimedia_control_play),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_multimedia_control_play_previous),
                                        context.getString(R.string.voice_skill_multimedia_control_play_next),
                                        context.getString(R.string.voice_skill_multimedia_control_play_pause)
                                )
                        )
                )
        ));

        // 4. 空调分类
        categories.add(new VoiceSkillCategory(
                R.drawable.common_allapp_ota_112,
                R.drawable.common_allapp_ota_112, //详情页图片
                context.getString(R.string.voice_skill_air_conditioner_title),
                "",
                Arrays.asList(
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_air_conditioner_temperature),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_air_conditioner_temperature_set),
                                        context.getString(R.string.voice_skill_air_conditioner_temperature_decrease),
                                        context.getString(R.string.voice_skill_air_conditioner_temperature_passenger_max)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_air_conditioner_fan_speed),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_air_conditioner_fan_speed_set),
                                        context.getString(R.string.voice_skill_air_conditioner_fan_speed_decrease),
                                        context.getString(R.string.voice_skill_air_conditioner_fan_speed_decrease1)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_air_conditioner_direction),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_air_conditioner_direction_face),
                                        context.getString(R.string.voice_skill_air_conditioner_direction_window),
                                        context.getString(R.string.voice_skill_air_conditioner_direction_feet)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_air_conditioner_cycle_defrost),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_air_conditioner_cycle_external),
                                        context.getString(R.string.voice_skill_air_conditioner_cycle_internal_off),
                                        context.getString(R.string.voice_skill_air_conditioner_defrost_front)
                                )
                        )
                )
        ));

        // 5. 车辆设置
        categories.add(new VoiceSkillCategory(
                R.drawable.common_allapp_card_112,
                R.drawable.common_allapp_card_112, //详情页图片
                context.getString(R.string.voice_skill_vehicle_settings_title),
                "",
                Arrays.asList(
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_vehicle_settings_window),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_vehicle_settings_window_front_open),
                                        context.getString(R.string.voice_skill_vehicle_settings_window_driver_half)
//                                        context.getString(R.string.voice_skill_vehicle_settings_mirror_open)
                                )
                        ),
//                        new VoiceSkillCategory.VoiceSkillGroup(
//                                context.getString(R.string.voice_skill_vehicle_settings_mirror),
//                                Arrays.asList(
//                                        context.getString(R.string.voice_skill_vehicle_settings_mirror_close),
//                                        context.getString(R.string.voice_skill_vehicle_settings_mirror_open)
//                                )
//                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_vehicle_settings_volume),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_vehicle_settings_volume_increase),
                                        context.getString(R.string.voice_skill_vehicle_settings_volume_navigation_decrease)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_vehicle_settings_brightness),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_vehicle_settings_brightness_too_bright),
                                        context.getString(R.string.voice_skill_vehicle_settings_brightness_too_dark)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_vehicle_settings_mode_switch),
                                Arrays.asList(context.getString(R.string.voice_skill_vehicle_settings_mode_switch_example),
                                        context.getString(R.string.voice_skill_vehicle_settings_mode_switch_example1))
                        )
                )
        ));


        // 3. 电话分类
        categories.add(new VoiceSkillCategory(
                R.drawable.common_allapp_phone_112,
                R.drawable.common_allapp_phone_112, //详情页图片
                context.getString(R.string.voice_skill_phone_title),
                context.getString(R.string.voice_skill_phone_hint),
                Arrays.asList(
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_phone_call),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_phone_call_general),
                                        context.getString(R.string.voice_skill_phone_call_specific),
                                        context.getString(R.string.voice_skill_phone_call_history),
                                        context.getString(R.string.voice_skill_phone_call_answer),
                                        context.getString(R.string.voice_skill_phone_call_callback),
                                        context.getString(R.string.voice_skill_phone_redial_callback)
                                )
                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_phone_customer_service),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_phone_customer_service_call),
                                        context.getString(R.string.voice_skill_phone_customer_service_desire)
                                )
                        )
                )
        ));
        // 6. 信息查询
        categories.add(new VoiceSkillCategory(
                R.drawable.common_allapp_function_112,
                R.drawable.common_allapp_function_112, //详情页图片
                context.getString(R.string.voice_skill_info_range_title),
                context.getString(R.string.voice_skill_vehicle_settings_hint),
                Arrays.asList(
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_info_query),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_info_query1),
                                        context.getString(R.string.voice_skill_info_query2)
                                )
                        ),
//                        new VoiceSkillCategory.VoiceSkillGroup(
//                                context.getString(R.string.voice_skill_info_query_range),
//                                Arrays.asList(
//                                        context.getString(R.string.voice_skill_info_query_range1),
//                                        context.getString(R.string.voice_skill_info_query_range2)
//                                )
//                        ),
                        new VoiceSkillCategory.VoiceSkillGroup(
                                context.getString(R.string.voice_skill_info_query_battery),
                                Arrays.asList(
                                        context.getString(R.string.voice_skill_info_query_battery1),
                                        context.getString(R.string.voice_skill_info_query_battery2)
                                )
                        )
                )
        ));
        // 设置语音技巧分类数据到 ModuleData
        module.setVoiceSkillCategories(categories);
        Log.d("DataRepository", "Voice skill module created with " + categories.size() + " categories");
        return module;
    }

    private ModuleData createUserManualModule() {
        // 创建用户手册模块
        ModuleData module = new ModuleData(context.getString(R.string.user_manual_title), ModuleType.USER_MANUAL);

        List<ManualSection> sections = new ArrayList<>();
        List<HierarchicalManualSection> hierarchicalSections = new ArrayList<>();

        try {
            // === 修改 === 系统语言 本地语言
            String language = getSystemLanguage(); // 获取当前系统语言 (如 zh, en, ar, ru, es) 阿拉伯 俄语 西班牙

            // 甲方新逻辑：统一在 userguide 文件夹下
            String basePath = "userguide/";

            // 根据语言动态拼接文件名，例如 userguide_en.json
            String jsonFilePath = basePath + "userguide_" + language + ".json";
//            String jsonFilePath = basePath + "userguide" + ".json";

            Log.d("DataRepository", "甲方新资源加载路径: " + jsonFilePath);
            jsonContent = readJsonFromAssets(jsonFilePath);

            Log.d("DataRepository", "Loading JSON from: " + jsonFilePath); // === 修改 ===
            jsonContent = readJsonFromAssets(jsonFilePath); // === 修改 ===

            // 解析JSON数组
            JSONArray jsonArray = new JSONArray(jsonContent);

            // 遍历JSON数组，创建ManualSection对象和HierarchicalManualSection对象
            List<HierarchicalManualSection> allSections = new ArrayList<>();

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject jsonObject = jsonArray.getJSONObject(i);

                String title = jsonObject.optString("title");
                if (title != null && title.contains("*")) {
                    // 如果 * 号前面有空格，将普通空格替换为“不换行空格” (\u00A0)
                    if (title.contains(" *")) {
                        title = title.replace(" *", "\u00A0*");
                    }
                    // 如果没有空格，手动将最后一个字和 * 号之间插入“不换行空格”
                    else {
                        int len = title.length();
                        if (len >= 2) {
                            // 取出 * 号前的一个字 + * 号，中间插入 \u00A0
                            title = title.substring(0, len - 2) + title.charAt(len - 2) + "\u00A0*";
                        }
                    }
                }

                String fileName = jsonObject.optString("fileName");
                String folderName = jsonObject.optString("folderName");
                int level = jsonObject.optInt("level");
                String parentName = jsonObject.optString("parentName");
                String type = jsonObject.optString("type");
                int weight = jsonObject.optInt("weight", 0); // 默认值为0
                // 使用fileName作为id，因为JSON数据中没有id字段，且parentName引用的是父节点的fileName
                String id = fileName;

                // 构建完整的H5路径
                String folder = folderName.endsWith("/") ? folderName.substring(0, folderName.length() - 1) : folderName;
                String h5Path = folder + "/" + fileName;

                // 对于类型为"topic"的章节，添加到扁平列表
                if ("topic".equals(type)) {
                    sections.add(new ManualSection(title, h5Path));
                }

                // 创建层级结构章节
                HierarchicalManualSection hierarchicalSection = new HierarchicalManualSection(title, h5Path, level, parentName, type);
                hierarchicalSection.setId(id);
                hierarchicalSection.setWeight(weight); // 设置权重值
                allSections.add(hierarchicalSection);
            }

            // 构建层级关系
            buildHierarchicalStructure(allSections, hierarchicalSections);

        } catch (Exception e) {
            e.printStackTrace();
            // 如果读取失败，添加默认章节
            sections.add(new ManualSection("欢迎使用", "N50AS/content/n50ai_om_00.html"));
            sections.add(new ManualSection("车辆基本操作", "N50AS/content/n50ai_om_0201.html"));
            sections.add(new ManualSection("智能驾驶功能", "N50AS/content/n50ai_om_040201.html"));

            // 添加默认层级结构
            HierarchicalManualSection section1 = new HierarchicalManualSection("欢迎使用", "N50AS/content/n50ai_om_00.html", 1, "root", "topic");
            section1.setId("default1");

            HierarchicalManualSection section2 = new HierarchicalManualSection("车辆基本操作", "N50AS/content/n50ai_om_0201.html", 1, "root", "container");
            section2.setId("default2");
            section2.setExpanded(false);

            HierarchicalManualSection subSection2 = new HierarchicalManualSection("启动和停止", "N50AS/content/n50ai_om_0201.html", 2, "default2", "topic");
            subSection2.setId("default2_1");
            section2.addChild(subSection2);

            hierarchicalSections.add(section1);
            hierarchicalSections.add(section2);
        }

        // 设置章节列表
        module.setManualSections(sections);
        module.setHierarchicalManualSections(hierarchicalSections);
        return module;
    }

    // 构建层级结构的辅助方法
    private void buildHierarchicalStructure(
            List<HierarchicalManualSection> allSections,
            List<HierarchicalManualSection> rootSections) {

        // 1️⃣ 建立 id -> section 索引
        Map<String, HierarchicalManualSection> sectionMap = new HashMap<>();
        for (HierarchicalManualSection s : allSections) {
            sectionMap.put(s.getId(), s);
            s.setExpanded(false);
            s.getChildren().clear(); // 防止重复
            s.setParent(null);
        }

        // 2️⃣ 建立父子关系（唯一一次）
        for (HierarchicalManualSection section : allSections) {
            String parentId = section.getParentName();

            if (parentId == null || parentId.isEmpty() || "root".equals(parentId)) {
                rootSections.add(section);
            } else {
                HierarchicalManualSection parent = sectionMap.get(parentId);
                if (parent != null) {
                    parent.addChild(section);
                    section.setParent(parent); // ⭐关键
                } else {
                    // 找不到父节点，兜底当根
                    rootSections.add(section);
                }
            }
        }

        // 3️⃣ 排序（根 + 子）
        Comparator<HierarchicalManualSection> comparator =
                (a, b) -> {
                    int w = Integer.compare(a.getWeight(), b.getWeight());
                    return w != 0 ? w : a.getTitle().compareTo(b.getTitle());
                };

        rootSections.sort(comparator);
        for (HierarchicalManualSection root : rootSections) {
            sortChildrenRecursively(root, comparator);
        }
    }

    private void sortChildrenRecursively(
            HierarchicalManualSection parent,
            Comparator<HierarchicalManualSection> comparator) {

        if (parent.getChildren() == null) return;

        parent.getChildren().sort(comparator);
        for (HierarchicalManualSection child : parent.getChildren()) {
            sortChildrenRecursively(child, comparator);
        }
    }

    // 从assets目录读取JSON文件的辅助方法
    private String readJsonFromAssets(String filePath) {
        StringBuilder stringBuilder = new StringBuilder();
        try {
            InputStream inputStream = context.getAssets().open(filePath);
            BufferedReader bufferedReader = new BufferedReader(
                    new InputStreamReader(inputStream, "UTF-8"));
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                stringBuilder.append(line);
            }
            bufferedReader.close();
            inputStream.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return stringBuilder.toString();
    }

    public HierarchicalManualSection findManualSectionByTitle(String title) {
        for (ModuleData module : moduleDataList) {
            if (module.getModuleType() == ModuleType.USER_MANUAL) {
                for (HierarchicalManualSection root :
                        module.getHierarchicalManualSections()) {
                    HierarchicalManualSection hit = findRecursively(root, title);
                    if (hit != null) return hit;
                }
            }
        }
        return null;
    }

    private HierarchicalManualSection findRecursively(
            HierarchicalManualSection node, String title) {

        if (title.equals(node.getTitle())) {
            return node;
        }

        if (node.getChildren() != null) {
            for (HierarchicalManualSection child : node.getChildren()) {
                HierarchicalManualSection hit = findRecursively(child, title);
                if (hit != null) return hit;
            }
        }
        return null;
    }
    private String getSystemLanguage() {
        // 返回系统语言，比如 "en" 或 "zh"
        // 🔥 修复：使用真实系统语言，支持多语言搜索匹配
//        return "zh";
        return context.getResources().getConfiguration().locale.getLanguage();
    }

}