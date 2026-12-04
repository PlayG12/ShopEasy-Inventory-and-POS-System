package com.shopeasy.module.category;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("category")
public class Category {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    /**
     * 适用类型：FOOD 食品店，HARDWARE 五金杂货店，COMMON 通用。
     */
    private String businessType;

    private Integer sort;

    private LocalDateTime createdAt;
}
