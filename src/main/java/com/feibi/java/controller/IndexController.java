package com.feibi.java.controller;

import com.feibi.java.dto.CategoryTreeNode;
import com.feibi.java.security.SecurityUtils;
import com.feibi.java.service.CategoryService;
import com.feibi.java.service.WrongBookService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * 首页控制器
 * - /   → 入场动画页（星穹铁道风格）
 * - /index → 刷题前台主页（题库选择）
 */
@Controller
public class IndexController {

    private final CategoryService categoryService;
    private final WrongBookService wrongBookService;

    public IndexController(CategoryService categoryService, WrongBookService wrongBookService) {
        this.categoryService = categoryService;
        this.wrongBookService = wrongBookService;
    }

    /**
     * 入场动画页（星穹铁道风格启动画面）
     * 用户必须手动点击「游客通道」或「管理员通道」才能继续
     */
    @GetMapping("/")
    public String entrance() {
        return "entrance";
    }

    /**
     * 刷题前台主页
     */
    @GetMapping("/index")
    public String index(Model model, HttpServletRequest request) {
        List<CategoryTreeNode> tree = categoryService.listCategoryTree();
        model.addAttribute("categories", tree);
        model.addAttribute("siteName", "菲比学Java");
        model.addAttribute("wrongCount", wrongBookService.countWrongBook(request));
        model.addAttribute("adminLoggedIn", SecurityUtils.isAdminLoggedIn());
        return "index";
    }
}
