package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 供货商档案详情 -销售询价记录
 *
 * @author kimi
 * @since 2026-07-03
 **/
@Getter
@Setter
@ToString
@ApiModel(value = "InqSupplierInquiryRecordVo", description = "供货商档案详情 -销售询价记录")
public class InqSupplierInquiryRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4275509235786211675L;

    @ApiModelProperty("销售询价单主键id")
    private Long saleInquiryId;

    @ApiModelProperty("销售询价单号")
    private String saleSheetCode;

    @ApiModelProperty("采购询价单主键id")
    private Long purInquiryId;

    @ApiModelProperty("采购询价单编号")
    private String purSheetCode;

    @ApiModelProperty("询价日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date purSheetTime;

    @ApiModelProperty("询价产品id")
    private String pdId;

    @ApiModelProperty("询价产品编号")
    private String pdCode;

    @ApiModelProperty("询价产品名称")
    private String pdCnName;

    @ApiModelProperty("询价产品型号")
    private String pdCnModel;

    @ApiModelProperty("询价skuId")
    private String skuPdId;

    @ApiModelProperty("询价skuCode")
    private String skuPdCode;

    @ApiModelProperty("询价数量")
    private BigDecimal pdNumber;

    @ApiModelProperty("询价单位")
    private String meterUnitName;

    @ApiModelProperty("采购指导价")
    private BigDecimal purchaseGuidancePrice;

}
