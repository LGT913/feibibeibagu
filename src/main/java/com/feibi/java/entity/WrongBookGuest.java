package com.feibi.java.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 游客错题集实体
 * 每位游客通过浏览器生成的 UUID 标识，错题数据存入数据库
 */
@Data
@TableName("wrong_book_guest")
public class WrongBookGuest {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 游客唯一标识（浏览器生成的 UUID） */
    private String guestUuid;

    /** 题目ID */
    private Long questionId;

    /** 加入时间 */
    private LocalDateTime createTime;
}
