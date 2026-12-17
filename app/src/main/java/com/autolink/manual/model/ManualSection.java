package com.autolink.manual.model;

public class ManualSection {
    private String title;
    private String h5Path;  // 对应H5文件路径

    public ManualSection(String title, String h5Path) {
        this.title = title;
        this.h5Path = h5Path;
    }

    // Getter方法
    public String getTitle() { return title; }
    public String getH5Path() { return h5Path; }
}