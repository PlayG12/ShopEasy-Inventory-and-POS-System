package com.shopeasy.module.purchase.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class PurchaseRequest {

    /**
     * 管理员创建采购单时指定门店；门店员工由后端强制使用本店。
     */
    private Long storeId;

    @NotBlank(message = "请输入供应商")
    @Size(max = 100, message = "供应商不能超过 100 个字符")
    private String supplier;

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;

    @NotEmpty(message = "请至少添加一个商品")
    @Valid
    private List<PurchaseItemRequest> items;
}
