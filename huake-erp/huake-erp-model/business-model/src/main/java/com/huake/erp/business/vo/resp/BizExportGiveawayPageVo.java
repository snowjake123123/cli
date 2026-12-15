package com.huake.erp.business.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 赠品订单出口分页列表响应实体类
 *
 * @author kimi
 * @since 2024-08-20
 **/

@Getter
@Setter
@ToString
@ApiModel("赠品订单出口分页列表响应实体类")
public class BizExportGiveawayPageVo {

    @ApiModelProperty(name = "主键id")
    private Long orderId;

    @ApiModelProperty("主单id")
    private Long saleOrderId;

    @ApiModelProperty(name = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    @ApiModelProperty(name = "单据编号")
    private String code;

    @ApiModelProperty(name = "单据状态", notes = "1未完成 2执行中 3已完成 4 已作废")
    private Integer documentStatus;

    @ApiModelProperty(name = "客户Id")
    private String customerId;

    @ApiModelProperty(name = "主单类型")
    private Integer sourceOrderType;

    @ApiModelProperty(name = "客户编码")
    private String customerCode;

    @ApiModelProperty(name = "客户名称")
    private String customerName;

    @ApiModelProperty(name = "国家")
    private String customerCountryName;
    /**
     * 客户订单号
     */
    @ApiModelProperty(value = "客户订单号")
    private String customerOrderNumber;

    /**
     * 订单有效期
     */
    @ApiModelProperty(value = "订单有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderValidityPeriod;


    @ApiModelProperty(name = "制单人名称")
    private String createName;

    @ApiModelProperty(name = "币别")
    private String currencyName;

    /**
     * 销售部门名称
     */
    @ApiModelProperty(value = "销售部门名称")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizExportGiveawayPageVo.deptName}")
    @Size(max = 20, message = "{Size.BizExportGiveawayPageVo.deptName}")
    private String deptName;

    @ApiModelProperty(name = "交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty(name = "审核状态")
    private Integer flowState;

    @ApiModelProperty(name = "主单收款状态")
    private Integer receiptStatus;

    @ApiModelProperty(name = "入库状态")
    private Integer warehousingStatus;

    @ApiModelProperty(name = "出运状态")
    private Integer shipmentStatus;

    @ApiModelProperty(name = "开票状态")
    private Integer invoicingStatus;

    @ApiModelProperty(name = "订单备注")
    private String remark;
    /**
     * 订单金额
     */
    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    /**
     * 本位币订单金额
     */
    @TableField(value = "base_currency_order_amount")
    private BigDecimal baseCurrencyOrderAmount;

    @ApiModelProperty(name = "客户城市")
    private String customerCity;

    @ApiModelProperty(name = "销售部门")
    private String saleDepartment;

    @ApiModelProperty(value = "销售类型 1 样品单 2 新签订单 3 复购订单 4 赠品单")
    private Integer saleType;

}
