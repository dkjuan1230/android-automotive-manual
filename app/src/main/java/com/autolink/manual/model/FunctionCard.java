package com.autolink.manual.model;

import android.os.Parcel;
import android.os.Parcelable;
import android.util.Log;

public class FunctionCard implements Parcelable {
    private int imageResId;       // 卡片图片
    private String textTitle;     // 标题
    private String title;         // 文本标题
    private String description;   // 描述
    private int videoResId;       // 视频资源
    private int type;   // ⭐来源类型（highlight / search / voice）


    public FunctionCard(int imageResId, String textTitle,String title, String description,int videoResId) {
        this.imageResId = imageResId;
        this.textTitle = textTitle;
        this.title = title;
        this.description = description;
        this.videoResId = videoResId;
    }

    public FunctionCard(int imageResId,
                        String textTitle,
                        String title,
                        String description,
                        int videoResId,
                        int type) {
        this.imageResId = imageResId;
        this.textTitle = textTitle;
        this.title = title;
        this.description = description;
        this.videoResId = videoResId;
        this.type = type;
    }
    protected FunctionCard(Parcel in) {
        imageResId = in.readInt();
        textTitle = in.readString();
        title = in.readString();
        description = in.readString();
        videoResId = in.readInt();
        type = in.readInt();
        Log.d("FunctionCard", "Read from parcel: title = " + title);
    }

    public static final Creator<FunctionCard> CREATOR = new Creator<FunctionCard>() {
        @Override
        public FunctionCard createFromParcel(Parcel in) {
            return new FunctionCard(in);
        }

        @Override
        public FunctionCard[] newArray(int size) {
            return new FunctionCard[size];
        }
    };

    public FunctionCard() {

    }

    public int getImageResId() { return imageResId; }
    public String getTextTitle() { return textTitle; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public int getVideoResId() { return videoResId; }

    @Override
    public int describeContents() {
        return 0;
    }

    public int getType() {
        return type;
    }
    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(imageResId);
        dest.writeString(textTitle);
        dest.writeString(title);
        dest.writeString(description);
        dest.writeInt(videoResId);
        dest.writeInt(type);
        Log.d("FunctionCard", "Write to parcel: title = " + title);
    }
}