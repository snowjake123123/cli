package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 销售询价单打印VO
 *
 * @author 杨海生
 * @since 2026-01-17
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "InqSaleInquiryPrintVo", description = "销售询价单打印VO")
public class InqSaleInquiryPrintVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "基础信息")
    private BaseInfo base;

    @ApiModelProperty(value = "产品信息列表")
    private List<InqSaleInquiryProductVo> products;

    /**
     * 基础信息VO
     */
    @Data
    @ApiModel(value = "InqSaleInquiryPrintVo.BaseInfo", description = "销售询价单打印基础信息")
    public static class BaseInfo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        // ========== 公司信息（来自 SysOrganization） ==========

        @ApiModelProperty(value = "公司总机")
        private String telephone;

        @ApiModelProperty(value = "公司电子邮箱")
        private String companyEmail;

        @ApiModelProperty(value = "公司英文名称")
        private String orgNameEn;

        @ApiModelProperty(value = "公司英文地址")
        private String addressEn;

        // ========== 询价人信息 ==========

        @ApiModelProperty(value = "询价人联系电话")
        private String preparedPhone;

        @ApiModelProperty(value = "询价人名称")
        private String preparedName;

        // ========== 单据基本信息（来自 InqSaleInquiry） ==========

        @ApiModelProperty(value = "单据编号")
        private String sheetCode;

        @ApiModelProperty(value = "单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date sheetTime;

        @ApiModelProperty(value = "单据状态")
        private Integer sheetStatus;

        @ApiModelProperty(value = "报价状态")
        private Integer quotationStatus;

        @ApiModelProperty(value = "询价产品总数量")
        private Integer totalProductCount;

        @ApiModelProperty(value = "已报价产品数量")
        private Integer quotedProductCount;

        @ApiModelProperty(value = "采购询价code")
        private String purInquiryCode;

        @ApiModelProperty(value = "报价有效期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date quotationValidity;

        // ========== 客户信息 ==========

        @ApiModelProperty(value = "客户名称")
        private String customerName;

        @ApiModelProperty(value = "客户编码")
        private String customerCode;

        @ApiModelProperty(value = "成交状态")
        private String dealStatus;

        @ApiModelProperty(value = "所属国家名称")
        private String countryName;

        // ========== 结算信息 ==========

        @ApiModelProperty(value = "结汇方式简写")
        private String abbreviation;

        @ApiModelProperty(value = "币别名称")
        private String currencyName;

        // ========== 交货信息 ==========

        @ApiModelProperty(value = "交货日期类型")
        private Integer deliveryDateType;

        @ApiModelProperty(value = "交货日期")
        private String deliveryDate;

        @ApiModelProperty(value = "天数")
        private Integer deliveryDay;

        // ========== 系统信息 ==========

        @ApiModelProperty(value = "删除标志")
        private Integer deleteFlag;

        @ApiModelProperty(value = "租户号")
        private Long tenantId;

        @ApiModelProperty(value = "创建人")
        private Long createBy;

        @ApiModelProperty(value = "创建时间")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date createTime;

        @ApiModelProperty(value = "更新人")
        private Long updateBy;

        @ApiModelProperty(value = "更新时间")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date updateTime;
    }
}
