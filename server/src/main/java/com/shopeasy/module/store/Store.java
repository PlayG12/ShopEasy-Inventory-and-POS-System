package com.shopeasy.module.store;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("store")
public class Store {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String code;

    /**
     * 门店类型：FOOD 食品店，HARDWARE 五金杂货店。
     */
    private String businessType;

    private String phone;

    private String address;

    /**
     * 1 营业，0 停业。
     */
    private Integer status;

    private LocalDateTime createdAt;
}
