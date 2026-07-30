package com.feibi.java.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 登录页控制器
 * 登录提交由 Spring Security 处理（POST /login）
 */
@Controller
public class LoginController {

    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "logout", required = false) String logout,
                            @RequestParam(value = "forbidden", required = false) String forbidden,
                            Model model) {
        if (error != null) {
            model.addAttribute("error", error);
        }
        if (logout != null) {
            model.addAttribute("msg", "已安全退出");
        }
        if (forbidden != null) {
            model.addAttribute("error", "权限不足，请使用管理员账号登录");
        }
        return "login";
    }
}
