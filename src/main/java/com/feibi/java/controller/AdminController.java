package com.feibi.java.controller;

import com.feibi.java.dto.CategoryTreeNode;
import com.feibi.java.security.SecurityUser;
import com.feibi.java.service.AiGenerateService;
import com.feibi.java.service.CategoryService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * 管理后台页面控制器
 * 所有 /admin/** 路径由 SecurityConfig 强制要求 ADMIN 角色
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final CategoryService categoryService;
    private final AiGenerateService aiGenerateService;

    public AdminController(CategoryService categoryService, AiGenerateService aiGenerateService) {
        this.categoryService = categoryService;
        this.aiGenerateService = aiGenerateService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal SecurityUser user, Model model) {
        model.addAttribute("adminName", user.getRealName() != null ? user.getRealName() : user.getUsername());
        model.addAttribute("aiEnabled", aiGenerateService.isAiEnabled());
        return "admin/dashboard";
    }

    @GetMapping("/questions")
    public String questionManage(Model model) {
        List<CategoryTreeNode> tree = categoryService.listCategoryTree();
        model.addAttribute("categories", tree);
        return "admin/question-manage";
    }

    @GetMapping("/categories")
    public String categoryManage(Model model) {
        List<CategoryTreeNode> tree = categoryService.listCategoryTree();
        model.addAttribute("categories", tree);
        return "admin/category-manage";
    }

    @GetMapping("/ai-generate")
    public String aiGenerate(Model model) {
        boolean enabled = aiGenerateService.isAiEnabled();
        model.addAttribute("aiEnabled", enabled);
        if (!enabled) {
            model.addAttribute("aiTip", "未检测到 DEEPSEEK_API_KEY 环境变量，AI生成功能已隐藏");
        }
        return "admin/ai-generate";
    }

    @GetMapping("/images")
    public String imageUpload(Model model) {
        return "admin/image-upload";
    }
}
