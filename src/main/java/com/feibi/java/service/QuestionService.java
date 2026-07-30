package com.feibi.java.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.feibi.java.dto.QuestionFormDTO;
import com.feibi.java.entity.Question;

import java.util.Collection;
import java.util.List;

public interface QuestionService {

    Question getById(Long id);

    /**
     * 随机获取一道题目用于刷题
     * @param categoryId 分类ID（若为顶级分类，包含其所有子分类的题目）
     * @param excludeId  排除的题目ID（当前题目），可为空
     * @param includeIds 仅在这些题目ID中选取（错题集刷题用），为空则不限制
     */
    Question getRandomQuestion(Long categoryId, Long excludeId, Collection<Long> includeIds);

    /** 分页查询题目（后台管理） */
    IPage<Question> pageQuestions(int page, int size, Long categoryId, String keyword);

    /** 批量查询题目详情 */
    List<Question> listByIds(Collection<Long> ids);

    /** 新增题目 */
    void addQuestion(QuestionFormDTO dto);

    /** 编辑题目 */
    void updateQuestion(QuestionFormDTO dto);

    /** 删除题目 */
    void deleteQuestion(Long id);

    /** 统计分类下题目数（含子分类） */
    long countByCategory(Long categoryId);
}
