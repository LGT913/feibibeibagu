package com.feibi.java.controller;

import com.feibi.java.common.Result;
import com.feibi.java.entity.Category;
import com.feibi.java.entity.Question;
import com.feibi.java.exception.BusinessException;
import com.feibi.java.service.CategoryService;
import com.feibi.java.service.QuestionService;
import com.feibi.java.service.WrongBookService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Set;

/**
 * 刷题控制器
 */
@Controller
@RequestMapping("/quiz")
public class QuizController {

    private final QuestionService questionService;
    private final CategoryService categoryService;
    private final WrongBookService wrongBookService;
    private final com.feibi.java.util.CookieUtil cookieUtil;

    public QuizController(QuestionService questionService,
                          CategoryService categoryService,
                          WrongBookService wrongBookService,
                          com.feibi.java.util.CookieUtil cookieUtil) {
        this.questionService = questionService;
        this.categoryService = categoryService;
        this.wrongBookService = wrongBookService;
        this.cookieUtil = cookieUtil;
    }

    /**
     * 按分类刷题页面
     */
    @GetMapping("/{categoryId}")
    public String quizPage(@PathVariable Long categoryId, Model model, HttpServletRequest request) {
        Category category = categoryService.getById(categoryId);
        if (category == null) {
            throw new BusinessException("题库不存在");
        }
        Question first = questionService.getRandomQuestion(categoryId, null, null);
        model.addAttribute("category", category);
        model.addAttribute("question", first);
        model.addAttribute("mode", "category");
        model.addAttribute("wrongCount", wrongBookService.countWrongBook(request));
        return "quiz";
    }

    /**
     * 错题集刷题页面
     */
    @GetMapping("/wrong")
    public String wrongQuizPage(Model model, HttpServletRequest request) {
        Set<Long> ids = cookieUtil.getWrongBookIds(request);
        // 管理员错题集也支持刷题
        java.util.List<com.feibi.java.dto.WrongBookItemDTO> items = wrongBookService.listWrongBook(request);
        Question first = null;
        if (!items.isEmpty()) {
            first = questionService.getById(items.get(0).getQuestionId());
        }
        model.addAttribute("category", null);
        model.addAttribute("question", first);
        model.addAttribute("mode", "wrong");
        model.addAttribute("wrongCount", items.size());
        return "quiz";
    }

    /**
     * 获取下一题（AJAX）
     * @param categoryId 分类ID（普通模式）
     * @param excludeId  排除当前题目
     * @param mode       wrong 表示错题集刷题
     */
    @GetMapping("/api/next")
    @ResponseBody
    public Result<Question> nextQuestion(@RequestParam(required = false) Long categoryId,
                                         @RequestParam(required = false) Long excludeId,
                                         @RequestParam(required = false) String mode,
                                         HttpServletRequest request) {
        Question next;
        if ("wrong".equalsIgnoreCase(mode)) {
            // 错题集模式：仅在错题中选题
            Set<Long> wrongIds;
            if (com.feibi.java.security.SecurityUtils.isAdminLoggedIn()) {
                wrongIds = new java.util.HashSet<>();
                for (com.feibi.java.dto.WrongBookItemDTO item : wrongBookService.listWrongBook(request)) {
                    wrongIds.add(item.getQuestionId());
                }
            } else {
                wrongIds = cookieUtil.getWrongBookIds(request);
            }
            if (wrongIds.isEmpty()) {
                return Result.success("错题集已清空", null);
            }
            next = questionService.getRandomQuestion(null, excludeId, wrongIds);
        } else {
            if (categoryId == null) {
                throw new BusinessException("缺少分类参数");
            }
            next = questionService.getRandomQuestion(categoryId, excludeId, null);
        }
        if (next == null) {
            return Result.success("已经是最后一题了", null);
        }
        return Result.success(next);
    }
}
