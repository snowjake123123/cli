package com.huake.erp.business.entity;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 内销订单基础实体类
 *
 * @author jiangzc
 * @since 2023-03-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("内销订单基础实体类")
@TableName("biz_domestic_order_base")
public class BizDomesticOrderBase extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1701393892135985260L;
    /**
     * 主键id
     */
    @TableId(value = "order_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键id")
    private Long orderId;
    /**
     * 版本号
     */
    @TableField("version")
    @ApiModelProperty("版本号")
    private Integer version;
    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String orderCode;
    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JSONField(format = "yyyy-MM-dd")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date orderDate;
    /**
     * 单据状态; 1未完成 2执行中 3已完成 4已作废
     */
    @ApiModelProperty(value = "单据状态", notes = "1未完成 2执行中 3已完成 4已关闭 5已作废")
    private Integer orderStatus;
    /**
     * 审核状态;
     */
    @ApiModelProperty(value = "审核状态")
    private Integer flowStatus;
    /**
     * 审核流程id
     */
    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;
    /**
     * 销售类型
     */
    @ApiModelProperty(value = "销售类型 1 样品单 2 新签订单 3 复购订单 4 赠品单")
    private Integer saleType;
    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long customerId;

    /**
     * 原始客户id
     */
    @ApiModelProperty(value = "原始客户id")
    @TableField("original_customer_id")
    private Long originalCustomerId;

    /**
     * 客户编码
     */
    @ApiModelProperty(value = "客户编码")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerCode;
    /**
     * 客户名称
     */
    @ApiModelProperty(value = "客户名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerName;

    /**
     * 客户城市
     */
    @ApiModelProperty(value = "客户城市")
    private String customerCountryName;

    /**
     * /**
     * 客户城市
     */
    @ApiModelProperty(value = "客户城市")
    private String customerCity;
    /**
     * 联系人
     */
    @ApiModelProperty(value = "联系人")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long customerUserId;
    /**
     * 联系人
     */
    @ApiModelProperty(value = "联系人")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerUser;
    /**
     * 联系电话
     */
    @ApiModelProperty(value = "联系电话")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String customerNumber;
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
    @JSONField(format = "yyyy-MM-dd")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date validityPeriod;
    /**
     * 中间商id
     */
    @ApiModelProperty(value = "中间商id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long middlemanId;
    /**
     * 中间商名称
     */
    @ApiModelProperty(value = "中间商名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String middlemanName;
    /**
     * 币别id
     */
    @ApiModelProperty(value = "币别id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long currencyTypeId;
    /**
     * 币别
     */
    @ApiModelProperty(value = "币别")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String currencyType;
    /**
     * 销售公司
     */
    @ApiModelProperty(value = "销售公司Id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long saleCompanyId;
    /**
     * 销售公司
     */
    @ApiModelProperty(value = "销售公司")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String saleCompany;
    /**
     * 销售部门
     */
    @ApiModelProperty(value = "销售部门Id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long saleDepartmentId;
    /**
     * 销售部门
     */
    @ApiModelProperty(value = "销售部门")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String saleDepartment;
    /**
     * 制单人
     */
    @ApiModelProperty(value = "制单人")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long preparedBy;
    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    private String preparedName;
    /**
     * 订单备注
     */
    @ApiModelProperty(value = "订单备注")
    private String remark;

    @ApiModelProperty(value = "产品金额合计")
    private BigDecimal totalProductAmount;

    @ApiModelProperty(value = "本位币产品金额总和")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyTotalProductAmount;

    @ApiModelProperty(value = "费用金额合计")
    private BigDecimal totalExpensesAmount;

    @ApiModelProperty(value = "本位币费用金额总和")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyTotalExpensesAmount;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(value = "订单本位币金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyTotalOrderAmount;

    @ApiModelProperty(value = "来源", notes = " 0 新建 1 由采购单生成")
    private Integer source;


    @ApiModelProperty(value = "交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JSONField(format = "yyyy-MM-dd")
    private Date deliveryDate;


    @ApiModelProperty(value = "唛头是否可以修改", hidden = true)
    @TableField(value = "is_mark_modify")
    private Boolean markModify;

    @ApiModelProperty(value = "是否工厂直发 true 是 false 否", hidden = true)
    @TableField(value = "is_factory_direct")
    private Boolean isFactoryDirect;

    /**
     * 收款状态: 0 未收款 1 部分收款 2 已收款
     *
     * @see BizOrderCollectionStatusEnum
     */
    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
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
     * 开票状态 0 未开票 1 部分开票 2 已开票
     */
    @ApiModelProperty(value = "申请开票状态 0 未申请 1 部分申请 2 已申请")
    private Integer invoicingStatus;

    /**
     * 开票金额
     */
    @ApiModelProperty(value = "申请开票金额")
    @TableField(value = "invoicing_amount")
    private BigDecimal invoicingAmount;

    /**
     * 开票冻结金额
     */
    @ApiModelProperty(value = "申请开票冻结金额")
    @TableField(value = "invoicing_frozen_amount")
    private BigDecimal invoicingFrozenAmount;

    /**
     * 开票状态 0 未开票 1 部分开票 2 已开票
     */
    @ApiModelProperty(value = "开票状态  0 未开票 1 部分开票 2 已开票")
    private Integer invoicedStatus;

    /**
     * 开票金额
     */
    @ApiModelProperty(value = "开票金额")
    @TableField(value = "invoiced_amount")
    private BigDecimal invoicedAmount;

    /**
     * 开票冻结金额
     */
    @ApiModelProperty(value = "开票冻结金额")
    @TableField(value = "invoiced_frozen_amount")
    private BigDecimal invoicedFrozenAmount;

    /**
     * 收款金额
     */
    @ApiModelProperty(value = "收款金额")
    @TableField(value = "receipt_amount")
    private BigDecimal receiptAmount;

    @ApiModelProperty(value = "付款方式-中文释义")
    @TableField(value = "chinese_interpretation")
    private String chineseInterpretation;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @JSONField(format = "yyyy-MM-dd")
    private Date shipmentDate;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JSONField(format = "yyyy-MM-dd")
    private Date submitDate;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    private BigDecimal submitDateRate;

    @ApiModelProperty(value = "是否暂存")
    private Boolean isTemp;

    @ApiModelProperty("源单id")
    @TableField("source_order_id")
    private Long sourceOrderId;

    @ApiModelProperty("源单code")
    @TableField("source_order_code")
    private String sourceOrderCode;

    @TableField(value = "shipping_type_id", fill = FieldFill.UPDATE, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("运输方式id")
    private Long shippingTypeId;

    @TableField(value = "shipping_type_name", fill = FieldFill.UPDATE, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("运输方式中文名称")
    private String shippingTypeName;


    @ApiModelProperty(value = "签约地点")
    private String contractPlace;

    @ApiModelProperty(value = "协作人")
    @TableField(value = "cooperation_by", updateStrategy = FieldStrategy.ALWAYS)
    private Long cooperationBy;

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;
}
