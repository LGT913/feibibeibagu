package com.feibi.java.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.feibi.java.common.Result;
import com.feibi.java.dto.QuestionFormDTO;
import com.feibi.java.entity.Question;
import com.feibi.java.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

/**
 * 题目管理接口（管理员）
 */
@RestController
@RequestMapping("/api/admin/questions")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    /**
     * 分页查询题目列表
     */
    @GetMapping
    public Result<IPage<Question>> list(@RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "10") int size,
                                        @RequestParam(required = false) Long categoryId,
                                        @RequestParam(required = false) String keyword) {
        IPage<Question> result = questionService.pageQuestions(page, size, categoryId, keyword);
        return Result.success(result);
    }

    /**
     * 获取题目详情
     */
    @GetMapping("/{id}")
    public Result<Question> detail(@PathVariable Long id) {
        Question question = questionService.getById(id);
        if (question == null) {
            return Result.error(404, "题目不存在");
        }
        return Result.success(question);
    }

    /**
     * 新增题目
     */
    @PostMapping
    public Result<Void> add(@Valid QuestionFormDTO dto) {
        questionService.addQuestion(dto);
        return Result.success("新增成功", null);
    }

    /**
     * 编辑题目
     */
    @PutMapping
    public Result<Void> update(@Valid QuestionFormDTO dto) {
        questionService.updateQuestion(dto);
        return Result.success("更新成功", null);
    }

    /**
     * 删除题目
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        questionService.deleteQuestion(id);
        return Result.success("删除成功", null);
    }
}
