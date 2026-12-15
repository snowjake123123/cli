package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.req.BizDomesticOrderProductAdd;
import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 销售询价单生成内销订单VO
 * 用于内销订单新增页面数据填充
 *
 * @author 杨海生
 * @since 2026-01-14
 */
@Getter
@Setter
@ToString
@ApiModel("销售询价单生成内销订单VO")
public class BizGenerateDomesticOrderVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    // ========== 基础信息 ==========

    @ApiModelProperty("ID")
    private Long id;

    @ApiModelProperty("单据日期（系统当前时间）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetDate;

    @ApiModelProperty("客户ID")
    private Long customerId;

    @ApiModelProperty("归属客户id")
    private Long originalCustomerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("交货日期（询价单交期）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty(value = "交货日期类型;0:指定日期 1:预付款到账 2:尾款到账")
    private Integer deliveryDateType;

    @ApiModelProperty(value = "天数;预付款、尾账到款 有此参数")
    private Integer deliveryDay;

    @ApiModelProperty("结算方式ID")
    private Long settlementMethodId;

    @ApiModelProperty("结算方式名称")
    private String settlementMethodName;

    @ApiModelProperty("币别ID")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("报价人ID（当前用户）")
    private Long quoterId;

    @ApiModelProperty("报价人名称")
    private String quoterName;

    @ApiModelProperty("来源询价单ID")
    private Long sourceInquiryId;

    @ApiModelProperty("来源询价单编码")
    private String sourceInquiryCode;

    // ========== 产品信息 ==========

    @ApiModelProperty("产品信息列表")
    private List<BizDomesticOrderProductAdd> products;

    @ApiModelProperty("销售报价单产品信息")
    private List<BizGenerateInquiryQuotationVo> inquiryQuotationVos;
}
