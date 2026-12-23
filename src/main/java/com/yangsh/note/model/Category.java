package com.yangsh.note.model;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class Category {

    private Long id;
    private Long parentId;
    private String name;
    /** 分类名称前的圆点颜色（#RRGGBB） */
    private String color = "#6366f1";
    private Integer sortOrder;
    private String parentName;
    private LocalDateTime createdAt;

    /** 树形展示用：子分类（仅根节点列表构建时填充） */
    private List<Category> children = new ArrayList<>();

    /** 下拉框展示用：带层级缩进的名称 */
    private String displayName;

    /** 是否可删除（无笔记引用且无子分类） */
    private Boolean deletable;

    /** 直接关联的笔记数量 */
    private Long noteCount;

    /** 管理页树形列表：是否可上移 / 下移 */
    private boolean canMoveUp;
    private boolean canMoveDown;
}
