package com.feibi.java.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 题目新增/编辑表单 DTO
 */
@Data
public class QuestionFormDTO {

    /** 题目ID（编辑时必填，新增时为空） */
    private Long id;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    @NotBlank(message = "题目内容不能为空")
    @Size(max = 500, message = "题目内容不能超过500字")
    private String title;

    @Size(max = 2000, message = "答案内容不能超过2000字")
    private String answer;

    @Size(max = 255, message = "图片URL不能超过255字")
    private String imageUrl;
}
