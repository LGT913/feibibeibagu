package com.feibi.java.service;

import com.feibi.java.dto.CategoryFormDTO;
import com.feibi.java.dto.CategoryTreeNode;
import com.feibi.java.entity.Category;

import java.util.List;

public interface CategoryService {

    /** 获取全部分类树（含题目数量） */
    List<CategoryTreeNode> listCategoryTree();

    /** 获取全部分类（扁平列表） */
    List<Category> listAll();

    /** 获取子分类列表 */
    List<Category> listByParentId(Long parentId);

    Category getById(Long id);

    /** 新增分类 */
    void addCategory(CategoryFormDTO dto);

    /** 编辑分类 */
    void updateCategory(CategoryFormDTO dto);

    /** 删除分类（有子分类或题目时禁止） */
    void deleteCategory(Long id);
}
