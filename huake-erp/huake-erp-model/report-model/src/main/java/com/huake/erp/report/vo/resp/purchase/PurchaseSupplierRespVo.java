package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 供货商分析报表响应实体类
 *
 * @author rex
 * @version 1.0
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString
@ApiModel("供货商产品分析报表响应实体类")
public class PurchaseSupplierRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4568154756689600411L;

    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("供货商编号")
    private String supplierCode;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品型号")
    private String pdCnModel;

    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    @ApiModelProperty("分析类型 1 汇总统计, 2 同比统计, 3 环比统计")
    private Integer analysisType;

}
