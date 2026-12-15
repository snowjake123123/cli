package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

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
public class PurchasePdCategoryDetailRespVo extends PurchaseExecutionDetailBaseRespVo {

    @Serial
    private static final long serialVersionUID = 271256462383559607L;

    @ApiModelProperty("产品分类列表")
    List<PurchasePdCategoryPercentRespVo> pdCategoryPercentList;

}