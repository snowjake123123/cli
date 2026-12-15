package com.huake.erp.fms.declaration.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 报关单申报状态重算行投影：退税申报明细行 + 其所属申报批次归属。
 * <p>由 {@code FmsTaxRefundDeclarationItemMapper.selectRecalcRows} 一次批量查出，
 * 调用方在内存按 报关单号 × HS 聚合，避免按报关单循环查询产生 N+1。</p>
 *
 * @author sunxk
 * @since 2026-09-16
 */
@Getter
@Setter
public class DeclarationRecalcRowVo {

    @ApiModelProperty("报关单号（去除商品项号）")
    private String sysCustomsNo;

    @ApiModelProperty("出口商品代码，即HS编码")
    private String hsCode;

    @ApiModelProperty("出口数量")
    private BigDecimal exportQuantity;

    @ApiModelProperty("是否暂不办理：0否、1是，暂不办理行不参与申报数量聚合")
    private Integer suspendFlag;

    @ApiModelProperty("申报批次主表ID，批次行缺失或已删除时为空")
    private Long batchId;

    @ApiModelProperty("申报批次号")
    private String batchNo;

    @ApiModelProperty("申报年月，格式yyyy-MM")
    private String taxPeriod;
}
