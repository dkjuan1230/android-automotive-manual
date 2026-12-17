package com.autolink.manual.model;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.List;

public class SearchResult implements Parcelable {
    public static final int TYPE_VOICE_SKILL = 1;
    public static final int TYPE_USER_MANUAL = 2;
    public static final int MATCH_PRECISE = 1;
    public static final int MATCH_FUZZY = 2;

    private String title;
    private String content;
    private int type;
    private String targetPath;
    private int matchType;
    private List<VoiceSkillCategory.VoiceSkillGroup> commandGroups;

    public SearchResult(String title, String content, int type, String targetPath) {
        this.title = title;
        this.content = content;
        this.type = type;
        this.targetPath = targetPath;
    }

    protected SearchResult(Parcel in) {
        title = in.readString();
        content = in.readString();
        type = in.readInt();
        targetPath = in.readString();
        matchType = in.readInt();
        commandGroups = in.createTypedArrayList(VoiceSkillCategory.VoiceSkillGroup.CREATOR);
    }

    public static final Creator<SearchResult> CREATOR = new Creator<SearchResult>() {
        @Override
        public SearchResult createFromParcel(Parcel in) {
            return new SearchResult(in);
        }

        @Override
        public SearchResult[] newArray(int size) {
            return new SearchResult[size];
        }
    };

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public int getType() {
        return type;
    }

    public String getTargetPath() {
        return targetPath;
    }

    public int getMatchType() {
        return matchType;
    }

    public void setMatchType(int matchType) {
        this.matchType = matchType;
    }

    public List<VoiceSkillCategory.VoiceSkillGroup> getCommandGroups() {
        return commandGroups;
    }

    public void setCommandGroups(List<VoiceSkillCategory.VoiceSkillGroup> commandGroups) {
        this.commandGroups = commandGroups;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(title);
        dest.writeString(content);
        dest.writeInt(type);
        dest.writeString(targetPath);
        dest.writeInt(matchType);
        dest.writeTypedList(commandGroups);
    }
}