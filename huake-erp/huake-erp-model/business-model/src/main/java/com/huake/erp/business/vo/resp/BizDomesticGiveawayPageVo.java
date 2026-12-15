package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 赠品订单内销列表分页列表响应实体类
 *
 * @author kimi
 * @since 2024-08-20
 **/

@Getter
@Setter
@ToString
@ApiModel("赠品订单内销列表分页列表响应实体类")
public class BizDomesticGiveawayPageVo {

    @ApiModelProperty(name = "主键id")
    private Long orderId;

    @ApiModelProperty("主单id")
    private Long saleOrderId;

    @ApiModelProperty(name = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty(name = "单据编号")
    private String orderCode;

    @ApiModelProperty(name = "单据状态", notes = "1未完成 2执行中 3已完成 4 已作废")
    private Integer orderStatus;

    @ApiModelProperty(name = "客户Id")
    private String customerId;

    @ApiModelProperty(name = "主单类型")
    private Integer sourceOrderType;

    @ApiModelProperty(name = "客户编码")
    private String customerCode;

    @ApiModelProperty(name = "客户名称")
    private String customerName;

    @ApiModelProperty(name = "国家")
    private String countryName;

    @ApiModelProperty(name = "制单人名称")
    private String preparedName;

    @ApiModelProperty(name = "币别")
    private String currencyType;

    @ApiModelProperty(name = "交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty(name = "审核状态")
    private Integer approvalStatus;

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

    @ApiModelProperty(name = "订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(name = "本位币金额")
    private String baseCurrencyTotalOrderAmount;

    @ApiModelProperty(name = "客户城市")
    private String customerCity;

    @ApiModelProperty(name = "销售部门")
    private String saleDepartment;

    @ApiModelProperty(value = "销售类型 1 样品单 2 新签订单 3 复购订单 4 赠品单")
    private Integer saleType;
}
