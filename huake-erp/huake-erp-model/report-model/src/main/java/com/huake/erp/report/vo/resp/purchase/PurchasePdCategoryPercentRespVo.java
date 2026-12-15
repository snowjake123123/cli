package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 采购订单执行分析报表数据响应实体类(产品分类)
 *
 * @author lw
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单执行分析报表数据响应实体类(产品分类)")
public class PurchasePdCategoryPercentRespVo extends PurchaseAmountNumBaseRespVo {

    @Serial
    private static final long serialVersionUID = 275355478478478478L;

    @ApiModelProperty("产品分类名称")
    private String pdCategory;
}