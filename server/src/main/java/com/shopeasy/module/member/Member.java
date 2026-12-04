package com.shopeasy.module.member;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("member")
public class Member {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long storeId;

    /**
     * STORE 门店会员，仅本店可用；PREMIUM 高级会员，公司旗下所有门店通用。
     */
    private String memberType;

    private String name;

    private String phone;

    private BigDecimal balance;

    private BigDecimal discount;

    private Long registeredById;

    private String registeredByName;

    private String registeredByNo;

    private LocalDateTime createdAt;
}
