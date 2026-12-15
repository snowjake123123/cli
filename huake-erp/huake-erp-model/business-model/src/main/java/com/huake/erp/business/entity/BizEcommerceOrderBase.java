package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 电商订单主表
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("biz_ecommerce_order_base")
@ApiModel(value = "BizEcommerceOrderBase对象", description = "电商订单主表")
public class BizEcommerceOrderBase extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "order_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long orderId;

    @ApiModelProperty("单据编号")
    private String orderCode;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date orderDate;

    @ApiModelProperty("单据类型 135-跨境订单 136-在线订单")
    private Integer orderType;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty("单据状态")
    private Integer orderStatus;

    @ApiModelProperty("流程id")
    private Long instanceId;

    @ApiModelProperty("客户建档状态")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer customerProfileStatus;

    @ApiModelProperty("客户id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long customerId;

    @ApiModelProperty(value = "原始客户id")
    @TableField("original_customer_id")
    private Long originalCustomerId;

    @ApiModelProperty("客户编码")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerCode;

    @ApiModelProperty("客户名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerName;

    @ApiModelProperty("客户简称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerShortName;

    @ApiModelProperty("客户国家")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerCountryName;

    @ApiModelProperty("客户城市")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerCity;

    @ApiModelProperty("联系人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long customerUserId;

    @ApiModelProperty("联系人")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerUser;

    @ApiModelProperty("联系电话")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerNumber;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("订单有效期")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date validityPeriod;

    @ApiModelProperty(value = "交货日期类型", notes = "0:指定日期 1:预付款到帐 2:尾款到账")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer deliveryDateType;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("指定交货日期")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date deliveryDate;

    @ApiModelProperty(value = "天数", notes = "预付款、尾账到款 有此参数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer day;

    @ApiModelProperty("币别id")
    @TableField(value = "currency_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long currencyId;

    @ApiModelProperty("币别名称")
    @TableField(value = "currency_name", updateStrategy = FieldStrategy.ALWAYS)
    private String currencyName;

    @ApiModelProperty("销售公司id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long saleCompanyId;

    @ApiModelProperty("销售公司名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String saleCompany;

    @ApiModelProperty("销售部门id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long saleDepartmentId;

    @ApiModelProperty("销售部门名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String saleDepartment;

    @ApiModelProperty("运输方式id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long shippingTypeId;

    @ApiModelProperty("运输方式名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String shippingTypeName;

    @ApiModelProperty("订单备注")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;

    @ApiModelProperty("产品总金额")
    private BigDecimal totalProductAmount;

    @ApiModelProperty("本位币产品总金额")
    private BigDecimal baseCurrencyTotalProductAmount;

    @ApiModelProperty("费用金额")
    private BigDecimal totalExpensesAmount;

    @ApiModelProperty("本位币费用金额")
    private BigDecimal baseCurrencyTotalExpensesAmount;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("本位币订单金额")
    private BigDecimal baseCurrencyTotalOrderAmount;

    @ApiModelProperty("出库状态 0-未出库 1-部分出库 2-已出库")
    private Integer outboundStatus;

    @ApiModelProperty("收款状态")
    private Integer receiptStatus;

    @ApiModelProperty("收款金额")
    private BigDecimal receiptAmount;

    @ApiModelProperty("电商出库单id")
    private Long outboundBillId;

    @ApiModelProperty("电商出库单编号")
    private String outboundBillCode;

    @ApiModelProperty("地址标签id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long addressLabelId;

    @ApiModelProperty("地址标签")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String addressLabel;

    @ApiModelProperty("物流国家id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long countryId;

    @ApiModelProperty("物流国家")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String countryName;

    @ApiModelProperty("物流省/州id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long provinceId;

    @ApiModelProperty("物流省/州")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String provinceName;

    @ApiModelProperty("物流城市id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long cityId;

    @ApiModelProperty("物流城市")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String cityName;

    @ApiModelProperty("运输单号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String logisticsTrackingNo;

    @ApiModelProperty("承运商")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String logisticsCarrier;

    @ApiModelProperty("包裹数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer parcelCount;

    @ApiModelProperty("运费")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal freight;

    @ApiModelProperty("物流备注")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String logisticsRemark;

    @ApiModelProperty("物流详细地址")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String detailAddress;

    @ApiModelProperty("账户ID")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long accountId;

    @ApiModelProperty("收款账户")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String bankAccountType;

    @ApiModelProperty("账户名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String accountName;

    @ApiModelProperty("银行账户")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String bankAccount;

    @ApiModelProperty("开户行")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String bankOfDeposit;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("提交时间")
    private Date submitDate;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty("原币兑组织本位币的提交汇率")
    private BigDecimal submitDateRate;

    @ApiModelProperty("是否暂存")
    private Boolean isTemp;

    @ApiModelProperty("制单人")
    @TableField(value = "prepared_by", updateStrategy = FieldStrategy.ALWAYS)
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    @TableField(value = "prepared_name", updateStrategy = FieldStrategy.ALWAYS)
    private String preparedName;

    @ApiModelProperty("协作人")
    @TableField(value = "cooperation_by", updateStrategy = FieldStrategy.ALWAYS)
    private Long cooperationBy;

    @TableField(exist = false)
    @ApiModelProperty("协作人名称")
    private String cooperationName;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("更新人名称")
    private String updateName;

    @ApiModelProperty("组织id")
    private Long orgId;
}
