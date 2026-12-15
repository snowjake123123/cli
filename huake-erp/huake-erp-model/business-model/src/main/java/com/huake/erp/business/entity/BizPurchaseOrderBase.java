package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.enums.BizOrderRequestStatusEnum;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 采购订单基础信息实体类
 *
 * @author yuan.y
 * @date 2025/04/28
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单基础信息实体类")
@TableName("biz_purchase_order_base")
public class BizPurchaseOrderBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = -8076408456866875454L;

    @TableId(value = "order_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("订单id")
    private Long orderId;

    @TableField("version")
    @ApiModelProperty("版本号")
    private Integer version;

    @TableField("master_order_id")
    @ApiModelProperty("母单id")
    private Long masterOrderId;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("order_code")
    @ApiModelProperty("订单编号")
    private String orderCode;

    @TableField(value = "order_date")
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @TableField(exist = false)
    @ApiModelProperty("格式化后的单据日期（打印模板需要）")
    private String formatOrderDate;

    @TableField(value = "purchase_type", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("采购类型")
    private Integer purchaseType;

    @TableField("order_status")
    @ApiModelProperty("单据状态")
    private Integer orderStatus;

    /**
     * @see BizOrderRequestStatusEnum
     */
    @TableField("request_status")
    @ApiModelProperty("申请单状态 1未生成，2部分生成，3已生成")
    private Integer requestStatus;

    @TableField("entry_status")
    @ApiModelProperty("入库状态 0-未入库 1-部分入库 2-已入库")
    private Integer entryStatus;

    /**
     * 收票状态：1未收票、2部分收票、3已收票、4无需收票。
     */
    @TableField("invoice_status")
    @ApiModelProperty("收票状态：1未收票、2部分收票、3已收票、4无需收票")
    private Integer invoiceStatus;

    /**
     * 付款状态：1已付款、2部分付款、3未付款、4无需付款。
     */
    @TableField("payment_status")
    @ApiModelProperty("付款状态：1已付款、2部分付款、3未付款、4无需付款")
    private Integer paymentStatus;

    @TableField("instance_id")
    @ApiModelProperty("流程id")
    private Long instanceId;

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

    @TableField(value = "supplier_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("供货商id")
    private Long supplierId;

    @TableField(value = "supplier_code", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("供货商编号")
    private String supplierCode;

    @TableField(value = "supplier_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("供货商名称")
    private String supplierName;

    @TableField(value = "dept_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("部门id")
    private Long deptId;

    @TableField(value = "dept_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("采购公司")
    private String companyName;

    @TableField(value = "country_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("国家")
    private String countryName;

    @TableField(value = "contact_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("联系人id")
    private Long contactId;

    @TableField(value = "contact_num", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("联系人电话")
    private String contactNum;

    @TableField(value = "contact_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("联系人姓名")
    private String contactName;

    @TableField("factory_num")
    @ApiModelProperty("厂家单号")
    private String factoryNum;

    @TableField(value = "currency_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("币别id")
    private Long currencyId;

    @TableField(value = "currency_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("币别名称")
    private String currencyName;

    @TableField("total_product_amount")
    @ApiModelProperty("产品金额合计")
    private BigDecimal totalProductAmount;

    @TableField("total_expenses_amount")
    @ApiModelProperty("费用金额合计")
    private BigDecimal totalExpensesAmount;

    @TableField("total_order_amount")
    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @TableField(value = "base_currency_amount", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("订单本位币金额")
    private BigDecimal baseCurrencyAmount;

    @TableField("sale_order_id")
    @ApiModelProperty("销售单据id")
    private Long saleOrderId;

    @TableField("sale_order_code")
    @ApiModelProperty("销售单单据编号")
    private String saleOrderCode;

    @TableField("sale_create_by")
    @ApiModelProperty("销售单制单人id")
    private Long saleOrderCreateBy;

    @TableField("sale_order_by")
    @ApiModelProperty("销售单制单人名称")
    private String saleOrderBy;

    @TableField("sale_order_type")
    @ApiModelProperty("销售类型；0：新增 1：内销 2：出口 -1：合并单据（主单）")
    private Integer saleOrderType;

    @TableField("source_order_id")
    @ApiModelProperty("来源单据id")
    private Long sourceOrderId;

    @TableField("source_order_code")
    @ApiModelProperty("来源单据编号")
    private String sourceOrderCode;

    @TableField("source_order_create_by")
    @ApiModelProperty("原制单人id")
    private Long sourceOrderCreateBy;

    @TableField("source_order_by")
    @ApiModelProperty("原制单人")
    private String sourceOrderBy;

    @TableField("source_order_type")
    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @TableField("freeze_rel_order_id")
    @ApiModelProperty("库存冻结关联订单id")
    private Long freezeRelOrderId;

    @TableField("freeze_rel_order_code")
    @ApiModelProperty("库存冻结关联订单编码")
    private String freezeRelOrderCode;

    @TableField("freeze_rel_order_type")
    @ApiModelProperty("库存冻结关联订单类型")
    private Integer freezeRelOrderType;

    @TableField("freeze_rel_create_by")
    @ApiModelProperty("库存冻结关联订单制单人id")
    private Long freezeRelCreateBy;

    @TableField("freeze_rel_create_name")
    @ApiModelProperty("库存冻结关联订单制单人名称")
    private String freezeRelCreateName;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField("is_sub_bill")
    @ApiModelProperty("是否是子单")
    private Boolean subBill;

    @TableField("sign_place")
    @ApiModelProperty("签约地点")
    private String signPlace;

    @ApiModelProperty("附件信息")
    @TableField(exist = false)
    private List<BizFileResp> files;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    private BigDecimal submitDateRate;

    @ApiModelProperty(value = "是否暂存")
    private Boolean isTemp;

    @TableField(exist = false)
    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @ApiModelProperty(value = "付款方式-中文释义")
    @TableField(value = "chinese_interpretation")
    private String chineseInterpretation;

    @ApiModelProperty(value = "订单作废状态")
    @TableField(value = "order_freeze_status")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "制单人id")
    @NotNull(message = "{NotNull.BizPurchaseOrderBase.preparedBy}")
    private Long preparedBy;

    @ApiModelProperty(value = "制单人名称")
    @TableField(value = "prepared_name")
    private String preparedName;

    @ApiModelProperty(value = "协作人")
    @TableField(value = "cooperation_by")
    private Long cooperationBy;

    @ApiModelProperty(value = "协作人名称")
    @TableField(exist = false)
    private String cooperationName;

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;

    @ApiModelProperty("跟单员")
    @TableField(exist = false)
    private String followerName;

    @ApiModelProperty("是否是重点标记")
    @TableField(value = "is_key_point_mark")
    private Boolean isKeyPointMark;

    @ApiModelProperty("销售询价单主键id")
    private Long saleInquiryId;

    @ApiModelProperty("销售询价单号")
    private String saleSheetCode;

    @ApiModelProperty("采购询价单主键id")
    private Long purInquiryId;

    @ApiModelProperty("采购询价单编号")
    private String purSheetCode;
}
