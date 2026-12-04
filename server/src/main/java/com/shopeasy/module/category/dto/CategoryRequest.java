package com.shopeasy.module.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryRequest {

    @NotBlank(message = "请输入分类名称")
    @Size(max = 50, message = "分类名称不能超过 50 个字符")
    private String name;

    /**
     * 管理员新增分类时指定适用门店；为空时作为通用分类。
     */
    private Long storeId;
}
