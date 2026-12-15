package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 销售订单分页数据返回
 *
 * @author heyangyang
 * @since 2023-05-30
 */
@Getter
@Setter
@ToString
@ApiModel("销售订单分页数据返回")
public class BizSaleOrderPageRespVo implements Serializable {

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    private Long id;

    @ApiModelProperty("版本号")
    private Integer version;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String code;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期 格式yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据类型12 内销订单 13 出口订单")
    private Integer documentType;

    @ApiModelProperty(value = "销售类型：1 样品单 2 新签订单 3 复购订单")
    private Integer saleType;

    /**
     * 单据状态
     */
    @ApiModelProperty(value = "单据状态 1 未完成 2 执行中 3 已完成 4 已作废")
    private Integer documentStatus;

    /**
     * 客户ID
     */
    @ApiModelProperty(value = "客户ID")
    private Long customerId;

    /**
     * 客户编码
     */
    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    /**
     * 客户名称
     */
    @ApiModelProperty(value = "客户名称")
    private String customerName;

    /**
     * 联系人ID
     */
    @ApiModelProperty(value = "联系人ID")
    private Long contactId;

    /**
     * 联系人名称
     */
    @ApiModelProperty(value = "联系人名称")
    private String contactName;

    /**
     * 国家
     */
    @ApiModelProperty(value = "国家")
    private String customerCountryName;

    /**
     * 销售部门名称
     */
    @ApiModelProperty(value = "销售部门名称")
    private String deptName;

    /**
     * 制单人Id
     */
    @ApiModelProperty(value = "制单人Id")
    private Long preparedBy;

    /**
     * 制单人
     */
    @ApiModelProperty(value = "制单人名称")
    private String preparedName;

    /**
     * 订单金额
     */
    @ApiModelProperty(value = "订单金额")
    private BigDecimal totalOrderAmount;


    @ApiModelProperty(value = "币别Id")
    private Long currencyId;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    private String currencyName;

    @ApiModelProperty(value = "销售订单币别名称")
    private String saleCurrencyName;

    @ApiModelProperty(value = "订单本位币金额")
    private BigDecimal baseCurrencyTotalOrderAmount;

    /**
     * 收款状态 0 未收款 1 部分收款 2 已收款
     */
    @ApiModelProperty(value = "收款状态 0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;

    /**
     * 入库状态: 0 未入库 1 部分入库 2 已入库
     */
    @ApiModelProperty(value = "入库状态: 0 未入库 1 部分入库 2 已入库")
    private Integer warehousingStatus;

    /**
     * 出运状态 0 未出运 1 部分出运  2 已出运
     */
    @ApiModelProperty(value = "出运状态 0 未出运 1 部分出运  2 已出运")
    private Integer shipmentStatus;

    /**
     * 开票金额
     */
    @ApiModelProperty(value = "开票金额")
    private BigDecimal invoicingAmount;

    /**
     * 收款金额
     */
    @ApiModelProperty(value = "收款金額")
    private BigDecimal receiptAmount;

    /**
     * 开票冻结金额
     */
    @ApiModelProperty(value = "开票冻结金额")
    private BigDecimal invoicingFrozenAmount;

    /**
     * 是否开票 0 否 1 是
     */
    @ApiModelProperty(value = "是否开票 0 否 1 是")
    private Boolean invoice;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    private BigDecimal submitDateRate;

    @ApiModelProperty(value = "供货计划单id")
    private Long supplyPlanId;

    @ApiModelProperty(value = "供货计划单编码")
    private String supplyPlanCode;

    @ApiModelProperty(value = "供货计划单制单人id")
    private Long supplyPlanPreparedBy;

    @ApiModelProperty(value = "供货计划单制单人名称")
    private String supplyPlanPreparedName;
}
