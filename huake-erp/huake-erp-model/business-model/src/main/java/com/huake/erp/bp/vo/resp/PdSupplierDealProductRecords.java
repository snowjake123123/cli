package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 供货商档案-成交记录列表响应（按产品）
 *
 * @author jiangzc
 * @since 2023-04-17
 */
@Setter
@Getter
@ToString
@ApiModel("供货商档案-成交记录列表响应（按产品）")
public class PdSupplierDealProductRecords {

    @ApiModelProperty(name = "单据编号")
    private String pdCode;

    @ApiModelProperty(name = "缩略图")
    private String imgPath;

    @ApiModelProperty(name = "中文名称")
    private String pdCnName;

    @ApiModelProperty(name = "中文规格")
    private String specsCnName;

    @ApiModelProperty(name = "中文型号")
    private String pdCnModel;

    @ApiModelProperty(name = "购买次数")
    private Integer purchasesNum;

    @ApiModelProperty(name = "总销量")
    private Integer totalSales;

    @ApiModelProperty(name = "总金额")
    private BigDecimal totalAmount;
}
