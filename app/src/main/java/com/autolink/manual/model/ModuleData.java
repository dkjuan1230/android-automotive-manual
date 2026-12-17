package com.autolink.manual.model;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

public class ModuleData implements Parcelable {
    private String moduleTitle;
    private ModuleType moduleType;
    private List<FunctionCard> topBnner; // 亮点功能-顶部的跨屏互动，超级隐私等
    private List<FunctionCard> mustSee; // 亮点功能-车主必看
    private List<FunctionCard> functionCards; // 快速上手/亮点功能
    private List<ManualSection> manualSections; // 用户手册使用（扁平结构）
    private List<HierarchicalManualSection> hierarchicalManualSections; // 用户手册使用（层级结构）
    private List<VoiceSkillCategory> voiceSkillCategories; // 语音技巧

    public ModuleData(String moduleTitle, ModuleType moduleType) {
        this.moduleTitle = moduleTitle;
        this.moduleType = moduleType;

        // 根据模块类型初始化不同数据结构
        if (moduleType == ModuleType.USER_MANUAL) {
            this.manualSections = new ArrayList<>();
            this.hierarchicalManualSections = new ArrayList<>();
        } else {
            this.functionCards = new ArrayList<>();
            this.mustSee = new ArrayList<>();
            this.topBnner = new ArrayList<>();
        }
    }
    public List<VoiceSkillCategory> getVoiceSkillCategories() {
        return voiceSkillCategories != null ? voiceSkillCategories : new ArrayList<>();
    }

    public void setVoiceSkillCategories(List<VoiceSkillCategory> voiceSkillCategories) {
        this.voiceSkillCategories = voiceSkillCategories;
    }

    protected ModuleData(Parcel in) {
        moduleTitle = in.readString();
        moduleType = ModuleType.values()[in.readInt()];
        functionCards = in.createTypedArrayList(FunctionCard.CREATOR);
        mustSee = in.createTypedArrayList(FunctionCard.CREATOR);
        topBnner = in.createTypedArrayList(FunctionCard.CREATOR);

        // 手动处理ManualSection列表
        int manualSectionsSize = in.readInt();
        if (manualSectionsSize > 0) {
            manualSections = new ArrayList<>(manualSectionsSize);
            for (int i = 0; i < manualSectionsSize; i++) {
                manualSections.add(new ManualSection(in.readString(), in.readString()));
            }
        }
        
        // 暂时不序列化hierarchicalManualSections，因为它比较复杂
        
        voiceSkillCategories = in.createTypedArrayList(VoiceSkillCategory.CREATOR);
    }

    public static final Creator<ModuleData> CREATOR = new Creator<ModuleData>() {
        @Override
        public ModuleData createFromParcel(Parcel in) {
            return new ModuleData(in);
        }

        @Override
        public ModuleData[] newArray(int size) {
            return new ModuleData[size];
        }
    };

    // Getter/Setter方法
    public String getModuleTitle() { return moduleTitle; }
    public ModuleType getModuleType() { return moduleType; }
    public List<FunctionCard> getFunctionCards() { return functionCards; }
    public List<FunctionCard> getTopBnner() { return topBnner; }

    public List<FunctionCard> getMustSee() { return mustSee; }

    public List<ManualSection> getManualSections() { return manualSections; }
    
    public void setManualSections(List<ManualSection> manualSections) { this.manualSections = manualSections; }
    
    public List<HierarchicalManualSection> getHierarchicalManualSections() { return hierarchicalManualSections; }
    
    public void setHierarchicalManualSections(List<HierarchicalManualSection> hierarchicalManualSections) { this.hierarchicalManualSections = hierarchicalManualSections; }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeString(moduleTitle);
        dest.writeInt(moduleType.ordinal());
        dest.writeTypedList(functionCards);
        
        // 手动处理ManualSection列表
        if (manualSections != null) {
            dest.writeInt(manualSections.size());
            for (ManualSection section : manualSections) {
                dest.writeString(section.getTitle());
                dest.writeString(section.getH5Path());
            }
        } else {
            dest.writeInt(0);
        }
        
        // 暂时不序列化hierarchicalManualSections
        
        dest.writeTypedList(voiceSkillCategories);
    }
}