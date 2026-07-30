package com.feibi.java.config;

import com.feibi.java.security.CustomUserDetailsService;
import com.feibi.java.security.LoginFailureHandler;
import com.feibi.java.security.LoginSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/**
 * Spring Security 安全配置
 * 1. 密码使用 BCrypt 加密
 * 2. 后台管理接口 /admin/** 仅管理员可访问
 * 3. 游客可访问首页、刷题、错题集等公开页面
 * 4. 开启 CSRF 防护，Cookie 方式存放 token，前端 JS 可读取
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final LoginSuccessHandler loginSuccessHandler;
    private final LoginFailureHandler loginFailureHandler;

    public SecurityConfig(CustomUserDetailsService userDetailsService,
                          LoginSuccessHandler loginSuccessHandler,
                          LoginFailureHandler loginFailureHandler) {
        this.userDetailsService = userDetailsService;
        this.loginSuccessHandler = loginSuccessHandler;
        this.loginFailureHandler = loginFailureHandler;
    }

    /**
     * BCrypt 密码加密器，cost 默认 10
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // 授权规则
            .authorizeHttpRequests(auth -> auth
                // 静态资源放行
                .requestMatchers("/css/**", "/js/**", "/images/**", "/uploads/**", "/*.jpg", "/*.png", "/webjars/**", "/favicon.ico").permitAll()
                // 公开页面：首页、刷题、错题集、登录、登出
                .requestMatchers("/", "/index", "/quiz/**", "/wrong-book/**", "/login", "/logout", "/error").permitAll()
                // 管理后台：仅 ADMIN 角色
                .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")
                // 其余请求需登录
                .anyRequest().authenticated()
            )
            // 表单登录
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")
                .successHandler(loginSuccessHandler)
                .failureHandler(loginFailureHandler)
                .permitAll()
            )
            // 登出
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            // CSRF 防护：Cookie 仓库，HttpOnly=false 以便前端 JS 读取 token 并在 AJAX 请求头中带上
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                // 显式设置请求属性处理器，兼容 Spring Security 6 的 XorCsrfTokenRequestAttributeHandler
                // 确保表单 _csrf 值与 XSRF-TOKEN cookie 值一致
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                // 登出与登录由 Spring Security 处理，CSRF 自动生效
            )
            // 会话管理：登录后创建会话
            .sessionManagement(session -> session
                .maximumSessions(1)
                .maxSessionsPreventsLogin(false)
            )
            // 用户信息服务
            .userDetailsService(userDetailsService);

        return http.build();
    }
}
