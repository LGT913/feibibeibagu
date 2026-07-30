package com.feibi.java.dto;

import lombok.Data;

import java.util.List;

/**
 * 分类树节点（用于首页与后台展示层级）
 */
@Data
public class CategoryTreeNode {

    private Long id;

    private String name;

    private Long parentId;

    private Integer sort;

    /** 题目数量（顶级分类汇总子分类） */
    private Long questionCount;

    /** 子分类列表 */
    private List<CategoryTreeNode> children;
}
