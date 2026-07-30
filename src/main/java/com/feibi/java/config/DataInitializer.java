package com.feibi.java.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.feibi.java.common.Constants;
import com.feibi.java.entity.AdminUser;
import com.feibi.java.mapper.AdminUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 数据初始化器
 * 应用启动时确保默认管理员账号存在且密码已正确 BCrypt 加密：
 * - 若 admin 账号不存在 → 创建（密码 admin123 的 BCrypt）
 * - 若 admin 账号存在但密码为占位符 INIT_BY_APPLICATION → 替换为正确 BCrypt
 * - 其他情况不修改，避免覆盖管理员修改过的密码
 */
@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    public ApplicationRunner initDataRunner(AdminUserMapper adminUserMapper,
                                            PasswordEncoder passwordEncoder) {
        return args -> {
            AdminUser admin = adminUserMapper.selectOne(
                    new LambdaQueryWrapper<AdminUser>()
                            .eq(AdminUser::getUsername, Constants.DEFAULT_ADMIN_USERNAME));
            if (admin == null) {
                AdminUser user = new AdminUser();
                user.setUsername(Constants.DEFAULT_ADMIN_USERNAME);
                user.setPassword(passwordEncoder.encode(Constants.DEFAULT_ADMIN_PASSWORD));
                user.setRealName("超级管理员");
                user.setStatus(1);
                adminUserMapper.insert(user);
                log.info("默认管理员账号已创建: {} / {}", Constants.DEFAULT_ADMIN_USERNAME, Constants.DEFAULT_ADMIN_PASSWORD);
            } else if (Constants.INIT_PLACEHOLDER.equals(admin.getPassword())) {
                admin.setPassword(passwordEncoder.encode(Constants.DEFAULT_ADMIN_PASSWORD));
                adminUserMapper.updateById(admin);
                log.info("默认管理员密码占位符已替换为 BCrypt 加密结果");
            } else {
                log.info("默认管理员账号已存在，跳过初始化");
            }
        };
    }
}
