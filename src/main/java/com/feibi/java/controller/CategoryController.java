package com.feibi.java.controller;

import com.feibi.java.common.Result;
import com.feibi.java.dto.CategoryFormDTO;
import com.feibi.java.dto.CategoryTreeNode;
import com.feibi.java.entity.Category;
import com.feibi.java.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 分类管理接口（管理员）
 */
@RestController
@RequestMapping("/api/admin/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * 分类树
     */
    @GetMapping
    public Result<List<CategoryTreeNode>> tree() {
        return Result.success(categoryService.listCategoryTree());
    }

    /**
     * 全部分类（扁平）
     */
    @GetMapping("/all")
    public Result<List<Category>> all() {
        return Result.success(categoryService.listAll());
    }

    /**
     * 新增分类
     */
    @PostMapping
    public Result<Void> add(@Valid CategoryFormDTO dto) {
        categoryService.addCategory(dto);
        return Result.success("新增成功", null);
    }

    /**
     * 编辑分类
     */
    @PutMapping
    public Result<Void> update(@Valid CategoryFormDTO dto) {
        categoryService.updateCategory(dto);
        return Result.success("更新成功", null);
    }

    /**
     * 删除分类
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return Result.success("删除成功", null);
    }
}
