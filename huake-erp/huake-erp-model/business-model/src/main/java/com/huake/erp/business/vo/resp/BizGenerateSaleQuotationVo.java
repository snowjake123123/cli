package com.huake.erp.business.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.model.base.annotation.FieldConfig;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.List;

/**
 * 生成销售报价单vo
 *
 * @author lwk
 * @since 2025-07-11
 */
@Getter
@Setter
@ToString
@ApiModel("生成销售报价单vo")
public class BizGenerateSaleQuotationVo {

    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("客户id")
    @NotNull(message = "{NotNull.BizGenerateSaleQuotationVo.customerId}")
    private Long customerId;

    @ApiModelProperty("归属客户id")
    private Long originalCustomerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("国家名称")
    private String countryName;

    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty(value = "交货日期类型;0:指定日期 1:预付款到账 2:尾款到账")
    private Integer deliveryDateType;

    @ApiModelProperty(value = "天数;预付款、尾账到款 有此参数")
    private Integer deliveryDay;

    @ApiModelProperty("报价人id(制单人id)")
    @TableField("prepared_by")
    private Long preparedBy;

    @ApiModelProperty("报价人名称(制单人名称)")
    @TableField("prepared_name")
    private String preparedName;

    @ApiModelProperty(value = "结汇方式id")
    private Long settlementMethodId;

    @ApiModelProperty(value = "结汇方式简写")
    private String abbreviation;

    @ApiModelProperty(value = "结汇方式中文名称")
    @FieldConfig(fieldLabel = "结汇方式", fieldLabelI18n = "field.InqSaleInquiry.settlementMethodCnName")
    private String settlementMethodCnName;

    @ApiModelProperty("销售报价单产品信息实体类")
    private List<BizSaleQuotationProduct> quotationProducts;

    @ApiModelProperty("销售报价单产品信息")
    private List<BizGenerateInquiryQuotationVo> inquiryQuotationVos;
}
