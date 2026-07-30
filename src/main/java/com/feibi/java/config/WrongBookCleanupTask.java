package com.feibi.java.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.feibi.java.entity.WrongBookGuest;
import com.feibi.java.mapper.WrongBookGuestMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.LocalDateTime;

/**
 * 定时任务：每日凌晨清理过期游客错题数据
 * 
 * 游客错题集以 UUID 标识存储在数据库中，
 * 超过指定天数未访问的游客错题将被自动删除，
 * 防止数据库持续膨胀。
 * 
 * 过期天数通过 feibi.guest-wrong-book-expire-days 配置，默认 7 天。
 */
@Configuration
@EnableScheduling
public class WrongBookCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(WrongBookCleanupTask.class);

    private final WrongBookGuestMapper wrongBookGuestMapper;

    @Value("${feibi.guest-wrong-book-expire-days:7}")
    private int expireDays;

    public WrongBookCleanupTask(WrongBookGuestMapper wrongBookGuestMapper) {
        this.wrongBookGuestMapper = wrongBookGuestMapper;
    }

    /**
     * 每日凌晨 2:00 执行过期数据清理
     * 可根据需要调整 cron 表达式或过期天数
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void cleanupExpiredGuestWrongBook() {
        LocalDateTime deadline = LocalDateTime.now().minusDays(expireDays);
        log.info("开始清理 {} 天前的游客错题数据，截止时间: {}", expireDays, deadline);

        int deleted = wrongBookGuestMapper.delete(
                new LambdaQueryWrapper<WrongBookGuest>()
                        .lt(WrongBookGuest::getCreateTime, deadline));

        if (deleted > 0) {
            log.info("游客错题清理完成，共删除 {} 条过期数据", deleted);
        } else {
            log.debug("无过期游客错题数据需要清理");
        }
    }
}
