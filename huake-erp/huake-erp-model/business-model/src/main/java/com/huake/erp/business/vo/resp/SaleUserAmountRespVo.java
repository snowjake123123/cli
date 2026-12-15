package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleUserAmountRespVo", description = "人员金额返回结果")
public class SaleUserAmountRespVo {

    private Long deptId;
    private Long userId;
    private BigDecimal amount;
}
