package com.feibi.java.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.feibi.java.entity.AdminUser;
import com.feibi.java.mapper.AdminUserMapper;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * 自定义用户详情服务：根据用户名加载管理员账号
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final AdminUserMapper adminUserMapper;

    public CustomUserDetailsService(AdminUserMapper adminUserMapper) {
        this.adminUserMapper = adminUserMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (username == null || username.trim().isEmpty()) {
            throw new UsernameNotFoundException("用户名不能为空");
        }
        AdminUser admin = adminUserMapper.selectOne(
                new LambdaQueryWrapper<AdminUser>().eq(AdminUser::getUsername, username.trim()));
        if (admin == null) {
            throw new UsernameNotFoundException("账号不存在");
        }
        if (admin.getStatus() == null || admin.getStatus() != 1) {
            throw new UsernameNotFoundException("账号已被禁用");
        }
        return new SecurityUser(admin);
    }
}
