package com.feibi.java.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 错题集展示项（包含题目详情）
 */
@Data
public class WrongBookItemDTO {

    private Long wrongId;

    private Long questionId;

    private String title;

    private String answer;

    private String imageUrl;

    private Long categoryId;

    private String categoryName;

    private LocalDateTime createTime;
}
