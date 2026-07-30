package com.feibi.java.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 分类新增/编辑表单 DTO
 */
@Data
public class CategoryFormDTO {

    private Long id;

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 64, message = "分类名称不能超过64字")
    private String name;

    @NotNull(message = "父分类不能为空，顶级分类请填0")
    private Long parentId;

    private Integer sort;
}
