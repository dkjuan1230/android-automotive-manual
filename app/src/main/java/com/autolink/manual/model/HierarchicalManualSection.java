package com.autolink.manual.model;

import java.util.ArrayList;
import java.util.List;

public class HierarchicalManualSection {
    private String id;
    private String title;
    private String h5Path;
    private int level; // 从JSON解析的原始级别
    private int displayLevel; // 用于显示时的缩进深度
    private String parentId;
    private String parentName;
    private String type;
    private List<HierarchicalManualSection> children;
    private boolean isExpanded;
    private boolean isContainer;
    private int weight; // 用于排序的权重值

    public HierarchicalManualSection(String title, String h5Path, int level, String parentName, String type) {
        this.title = title;
        this.h5Path = h5Path;
        this.level = level;
        this.displayLevel = level - 1; // 默认显示缩进深度为level-1
        this.parentName = parentName;
        this.type = type;
        this.isContainer = "container".equals(type);
        this.children = new ArrayList<>();
        this.isExpanded = false;
    }

    // ✅ 新增：父节点对象（运行期）
    private HierarchicalManualSection parent;

    // ===== 新增 getter / setter =====
    public HierarchicalManualSection getParent() {
        return parent;
    }

    public void setParent(HierarchicalManualSection parent) {
        this.parent = parent;
    }

    // 是否叶子节点（topic）
    public boolean isLeaf() {
        return "topic".equals(type);
    }

    // Getter和Setter方法
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getH5Path() { return h5Path; }
    public void setH5Path(String h5Path) { this.h5Path = h5Path; }
    
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    
    public int getDisplayLevel() { return displayLevel; }
    public void setDisplayLevel(int displayLevel) { this.displayLevel = displayLevel; }
    
    public String getParentId() { return parentId; }
    public void setParentId(String parentId) { this.parentId = parentId; }
    
    public String getParentName() { return parentName; }
    public void setParentName(String parentName) { this.parentName = parentName; }
    
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    
    public List<HierarchicalManualSection> getChildren() { return children; }
    public void addChild(HierarchicalManualSection child) { children.add(child); }
    public void setChildren(List<HierarchicalManualSection> children) { this.children = children; }
    
    public boolean isExpanded() { return isExpanded; }
    public void setExpanded(boolean expanded) { isExpanded = expanded; }
    
    public boolean isContainer() { return isContainer; }
    public void setContainer(boolean container) { isContainer = container; }

    // weight的Getter和Setter方法
    public int getWeight() { return weight; }
    public void setWeight(int weight) { this.weight = weight; }

    // 检查是否有子章节
    public boolean hasChildren() {
        return children != null && !children.isEmpty();
    }
}