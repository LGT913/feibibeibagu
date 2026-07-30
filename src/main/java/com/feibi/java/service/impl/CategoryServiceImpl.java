package com.feibi.java.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.feibi.java.dto.CategoryFormDTO;
import com.feibi.java.dto.CategoryTreeNode;
import com.feibi.java.entity.Category;
import com.feibi.java.entity.Question;
import com.feibi.java.exception.BusinessException;
import com.feibi.java.mapper.CategoryMapper;
import com.feibi.java.mapper.QuestionMapper;
import com.feibi.java.service.CategoryService;
import com.feibi.java.util.XssCleanUtil;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final QuestionMapper questionMapper;

    public CategoryServiceImpl(CategoryMapper categoryMapper, QuestionMapper questionMapper) {
        this.categoryMapper = categoryMapper;
        this.questionMapper = questionMapper;
    }

    @Override
    public List<CategoryTreeNode> listCategoryTree() {
        List<Category> all = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSort));
        // 统计每个分类的题目数
        Map<Long, Long> countMap = countQuestionsByCategory();
        List<CategoryTreeNode> tree = buildTree(all, 0L, countMap);
        return tree;
    }

    @Override
    public List<Category> listAll() {
        return categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSort));
    }

    @Override
    public List<Category> listByParentId(Long parentId) {
        return categoryMapper.selectList(
                new LambdaQueryWrapper<Category>()
                        .eq(Category::getParentId, parentId)
                        .orderByAsc(Category::getSort));
    }

    @Override
    public Category getById(Long id) {
        if (id == null) {
            return null;
        }
        return categoryMapper.selectById(id);
    }

    @Override
    public void addCategory(CategoryFormDTO dto) {
        Category category = new Category();
        category.setName(XssCleanUtil.clean(dto.getName()));
        category.setParentId(dto.getParentId() == null ? 0L : dto.getParentId());
        category.setSort(dto.getSort() == null ? 0 : dto.getSort());
        // 校验父分类存在（顶级除外）
        if (category.getParentId() != 0L && categoryMapper.selectById(category.getParentId()) == null) {
            throw new BusinessException("父分类不存在");
        }
        // 名称唯一性校验
        Long exists = categoryMapper.selectCount(
                new LambdaQueryWrapper<Category>().eq(Category::getName, category.getName()));
        if (exists != null && exists > 0) {
            throw new BusinessException("分类名称已存在");
        }
        categoryMapper.insert(category);
    }

    @Override
    public void updateCategory(CategoryFormDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("分类ID不能为空");
        }
        Category category = categoryMapper.selectById(dto.getId());
        if (category == null) {
            throw new BusinessException("分类不存在");
        }
        category.setName(XssCleanUtil.clean(dto.getName()));
        if (dto.getParentId() != null) {
            if (dto.getParentId().equals(dto.getId())) {
                throw new BusinessException("不能将自身设为父分类");
            }
            if (dto.getParentId() != 0L && categoryMapper.selectById(dto.getParentId()) == null) {
                throw new BusinessException("父分类不存在");
            }
            category.setParentId(dto.getParentId());
        }
        if (dto.getSort() != null) {
            category.setSort(dto.getSort());
        }
        categoryMapper.updateById(category);
    }

    @Override
    public void deleteCategory(Long id) {
        if (id == null) {
            throw new BusinessException("分类ID不能为空");
        }
        // 检查子分类
        Long childCount = categoryMapper.selectCount(
                new LambdaQueryWrapper<Category>().eq(Category::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw new BusinessException("该分类下存在子分类，请先删除子分类");
        }
        // 检查题目
        Long qCount = questionMapper.selectCount(
                new LambdaQueryWrapper<Question>().eq(Question::getCategoryId, id));
        if (qCount != null && qCount > 0) {
            throw new BusinessException("该分类下存在题目，请先移动或删除题目");
        }
        categoryMapper.deleteById(id);
    }

    /**
     * 统计每个分类下的题目数
     */
    private Map<Long, Long> countQuestionsByCategory() {
        List<Question> questions = questionMapper.selectList(null);
        return questions.stream()
                .collect(Collectors.groupingBy(Question::getCategoryId, Collectors.counting()));
    }

    /**
     * 递归构建分类树
     */
    private List<CategoryTreeNode> buildTree(List<Category> all, Long parentId, Map<Long, Long> countMap) {
        List<CategoryTreeNode> nodes = new ArrayList<>();
        for (Category category : all) {
            if (parentId.equals(category.getParentId())) {
                CategoryTreeNode node = new CategoryTreeNode();
                node.setId(category.getId());
                node.setName(category.getName());
                node.setParentId(category.getParentId());
                node.setSort(category.getSort());
                List<CategoryTreeNode> children = buildTree(all, category.getId(), countMap);
                node.setChildren(children);
                // 题目数：自身 + 子分类汇总
                long selfCount = countMap.getOrDefault(category.getId(), 0L);
                long childSum = children.stream()
                        .mapToLong(c -> c.getQuestionCount() == null ? 0L : c.getQuestionCount())
                        .sum();
                node.setQuestionCount(selfCount + childSum);
                nodes.add(node);
            }
        }
        nodes.sort(Comparator.comparingInt(n -> n.getSort() == null ? 0 : n.getSort()));
        return nodes;
    }
}
