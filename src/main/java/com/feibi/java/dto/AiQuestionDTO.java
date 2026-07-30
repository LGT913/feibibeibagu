package com.feibi.java.dto;

import lombok.Data;

/**
 * AI 生成的单道题目
 */
@Data
public class AiQuestionDTO {

    /** 题目内容 */
    private String title;

    /** 参考答案 */
    private String answer;

    /** 分类名称（由 AI 输出，后端匹配到具体分类ID） */
    private String category;

    /** 匹配后的分类ID（后端填充） */
    private Long categoryId;
}
