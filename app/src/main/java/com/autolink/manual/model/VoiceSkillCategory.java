package com.autolink.manual.model;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.List;

// 语音技巧分类（新增）
public class VoiceSkillCategory implements Parcelable {
    private int iconResId;          // 分类图标
    private int detailIconResId;    // 详情页分类图标
    private String categoryName;    // 分类名称（如“导航”）
    private String description;     // 说明文字
    private List<VoiceSkillGroup> groups; // 指令分组
    // 指令分组
    public static class VoiceSkillGroup implements Parcelable {
        private String groupName;   // 分组名称（如“目的地”）
        private List<String> commands; // 指令列表

        public VoiceSkillGroup(String groupName, List<String> commands) {
            this.groupName = groupName;
            this.commands = commands;
        }

        // Parcelable 实现
        protected VoiceSkillGroup(Parcel in) {
            groupName = in.readString();
            commands = in.createStringArrayList();
        }

        public static final Creator<VoiceSkillGroup> CREATOR = new Creator<VoiceSkillGroup>() {
            @Override public VoiceSkillGroup createFromParcel(Parcel in) { return new VoiceSkillGroup(in); }
            @Override public VoiceSkillGroup[] newArray(int size) { return new VoiceSkillGroup[size]; }
        };

        @Override public int describeContents() { return 0; }
        @Override public void writeToParcel(Parcel dest, int flags) {
            dest.writeString(groupName);
            dest.writeStringList(commands);
        }

        // Getter
        public String getGroupName() { return groupName; }
        public List<String> getCommands() { return commands; }
    }

    // 构造方法
    public VoiceSkillCategory(int iconResId, int detailIconResId, String categoryName, String description, List<VoiceSkillGroup> groups) {
        this.iconResId = iconResId;
        this.detailIconResId = detailIconResId;
        this.categoryName = categoryName;
        this.description = description;
        this.groups = groups;
    }

    // Parcelable 实现
    protected VoiceSkillCategory(Parcel in) {
        iconResId = in.readInt();
        detailIconResId = in.readInt();
        categoryName = in.readString();
        description = in.readString();
        groups = in.createTypedArrayList(VoiceSkillGroup.CREATOR);
    }

    public static final Creator<VoiceSkillCategory> CREATOR = new Creator<VoiceSkillCategory>() {
        @Override public VoiceSkillCategory createFromParcel(Parcel in) { return new VoiceSkillCategory(in); }
        @Override public VoiceSkillCategory[] newArray(int size) { return new VoiceSkillCategory[size]; }
    };

    @Override public int describeContents() { return 0; }
    @Override public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(iconResId);
        dest.writeInt(detailIconResId);
        dest.writeString(categoryName);
        dest.writeString(description);
        dest.writeTypedList(groups);
    }

    // Getter
    public int getIconResId() { return iconResId; }
    public int getDetailIconResId() { return detailIconResId; }
    public String getCategoryName() { return categoryName; }
    public String getDescription() { return description; }
    public List<VoiceSkillGroup> getGroups() { return groups; }
}