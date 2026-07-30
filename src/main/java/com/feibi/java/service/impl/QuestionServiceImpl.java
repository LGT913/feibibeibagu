package com.feibi.java.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.feibi.java.dto.QuestionFormDTO;
import com.feibi.java.entity.Category;
import com.feibi.java.entity.Question;
import com.feibi.java.exception.BusinessException;
import com.feibi.java.mapper.CategoryMapper;
import com.feibi.java.mapper.QuestionMapper;
import com.feibi.java.service.QuestionService;
import com.feibi.java.util.XssCleanUtil;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Service
public class QuestionServiceImpl implements QuestionService {

    private final QuestionMapper questionMapper;
    private final CategoryMapper categoryMapper;

    public QuestionServiceImpl(QuestionMapper questionMapper, CategoryMapper categoryMapper) {
        this.questionMapper = questionMapper;
        this.categoryMapper = categoryMapper;
    }

    @Override
    public Question getById(Long id) {
        if (id == null) {
            return null;
        }
        return questionMapper.selectById(id);
    }

    @Override
    public Question getRandomQuestion(Long categoryId, Long excludeId, Collection<Long> includeIds) {
        if (categoryId == null && (includeIds == null || includeIds.isEmpty())) {
            return null;
        }
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        // 错题集刷题模式：仅在指定题目中选
        if (includeIds != null && !includeIds.isEmpty()) {
            wrapper.in(Question::getId, includeIds);
        } else if (categoryId != null) {
            // 收集该分类及其所有子分类ID
            List<Long> categoryIds = collectCategoryIds(categoryId);
            if (categoryIds.isEmpty()) {
                return null;
            }
            wrapper.in(Question::getCategoryId, categoryIds);
        }
        if (excludeId != null) {
            wrapper.ne(Question::getId, excludeId);
        }
        wrapper.last("ORDER BY RAND() LIMIT 1");
        return questionMapper.selectOne(wrapper);
    }

    @Override
    public IPage<Question> pageQuestions(int page, int size, Long categoryId, String keyword) {
        // 分页参数边界保护
        if (page < 1) page = 1;
        if (size < 1 || size > 100) size = 10;
        Page<Question> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        if (categoryId != null) {
            // 支持按顶级分类筛选（包含子分类）
            List<Long> categoryIds = collectCategoryIds(categoryId);
            if (!categoryIds.isEmpty()) {
                wrapper.in(Question::getCategoryId, categoryIds);
            }
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            // 关键词模糊查询，防止注入：MyBatis-Plus 参数化处理
            wrapper.like(Question::getTitle, keyword.trim());
        }
        wrapper.orderByDesc(Question::getId);
        return questionMapper.selectPage(pageObj, wrapper);
    }

    @Override
    public List<Question> listByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return questionMapper.selectBatchIds(ids);
    }

    @Override
    public void addQuestion(QuestionFormDTO dto) {
        validateCategoryExist(dto.getCategoryId());
        Question question = new Question();
        question.setCategoryId(dto.getCategoryId());
        question.setTitle(XssCleanUtil.clean(dto.getTitle()));
        question.setAnswer(XssCleanUtil.cleanText(dto.getAnswer()));
        if (dto.getImageUrl() != null) {
            question.setImageUrl(XssCleanUtil.clean(dto.getImageUrl()));
        }
        questionMapper.insert(question);
    }

    @Override
    public void updateQuestion(QuestionFormDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("题目ID不能为空");
        }
        Question exists = questionMapper.selectById(dto.getId());
        if (exists == null) {
            throw new BusinessException("题目不存在");
        }
        validateCategoryExist(dto.getCategoryId());
        exists.setCategoryId(dto.getCategoryId());
        exists.setTitle(XssCleanUtil.clean(dto.getTitle()));
        exists.setAnswer(XssCleanUtil.cleanText(dto.getAnswer()));
        if (dto.getImageUrl() != null) {
            exists.setImageUrl(XssCleanUtil.clean(dto.getImageUrl()));
        }
        questionMapper.updateById(exists);
    }

    @Override
    public void deleteQuestion(Long id) {
        if (id == null) {
            throw new BusinessException("题目ID不能为空");
        }
        questionMapper.deleteById(id);
    }

    @Override
    public long countByCategory(Long categoryId) {
        if (categoryId == null) {
            return 0;
        }
        List<Long> categoryIds = collectCategoryIds(categoryId);
        if (categoryIds.isEmpty()) {
            return 0;
        }
        Long count = questionMapper.selectCount(
                new LambdaQueryWrapper<Question>().in(Question::getCategoryId, categoryIds));
        return count == null ? 0 : count;
    }

    /**
     * 收集指定分类及其所有子分类ID（递归）
     */
    private List<Long> collectCategoryIds(Long categoryId) {
        List<Long> result = new ArrayList<>();
        if (categoryId == null) {
            return result;
        }
        result.add(categoryId);
        // 查找子分类
        List<Category> children = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().eq(Category::getParentId, categoryId));
        for (Category child : children) {
            result.addAll(collectCategoryIds(child.getId()));
        }
        return result;
    }

    private void validateCategoryExist(Long categoryId) {
        if (categoryId == null || categoryMapper.selectById(categoryId) == null) {
            throw new BusinessException("分类不存在");
        }
    }
}
