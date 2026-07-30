package com.feibi.java.controller;

import com.feibi.java.common.Result;
import com.feibi.java.dto.WrongBookItemDTO;
import com.feibi.java.service.WrongBookService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 错题集控制器
 * 游客错题集存 Cookie，管理员错题集存数据库，自动区分
 */
@Controller
@RequestMapping("/wrong-book")
public class WrongBookController {

    private final WrongBookService wrongBookService;

    public WrongBookController(WrongBookService wrongBookService) {
        this.wrongBookService = wrongBookService;
    }

    /**
     * 错题集页面
     */
    @GetMapping
    public String wrongBookPage(Model model, HttpServletRequest request) {
        List<WrongBookItemDTO> items = wrongBookService.listWrongBook(request);
        model.addAttribute("items", items);
        model.addAttribute("wrongCount", items.size());
        return "wrong-book";
    }

    /**
     * 加入错题集（AJAX）
     */
    @PostMapping("/add")
    @ResponseBody
    public Result<Void> add(@RequestParam Long questionId,
                            HttpServletRequest request,
                            HttpServletResponse response) {
        wrongBookService.addWrongQuestion(request, response, questionId);
        return Result.success();
    }

    /**
     * 移出错题集（AJAX）
     */
    @PostMapping("/remove")
    @ResponseBody
    public Result<Void> remove(@RequestParam Long questionId,
                               HttpServletRequest request,
                               HttpServletResponse response) {
        wrongBookService.removeWrongQuestion(request, response, questionId);
        return Result.success();
    }

    /**
     * 清空错题集（AJAX）
     */
    @PostMapping("/clear")
    @ResponseBody
    public Result<Void> clear(HttpServletRequest request, HttpServletResponse response) {
        wrongBookService.clearWrongBook(request, response);
        return Result.success();
    }
}
