package com.feibi.java.dto;

import lombok.Data;

import java.util.List;

/**
 * AI 生成题目结果
 */
@Data
public class AiGenerateResultDTO {

    /** 生成的题目列表 */
    private List<AiQuestionDTO> questions;

    /** 成功入库数量 */
    private int savedCount;

    /** 失败数量 */
    private int failedCount;

    /** 提示信息 */
    private String message;
}
