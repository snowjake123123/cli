package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 出口订单基础信息
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("biz_export_order_base")
@ApiModel(value = "BizExportOrderBase对象", description = "出口订单基础信息")
public class BizExportOrderBase extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("version")
    @ApiModelProperty("版本号")
    private Integer version;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    @Size(max = 64, message = "{Size.BizExportOrderBase.code}")
    private String code;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期 格式yyyy-MM-dd")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderBase.documentDate}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    /**
     * 审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空
     */
    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    @TableField(value = "flow_state")
    private Integer flowState;

    /**
     * 单据状态: 1 未完成 2 执行中 3 已完成 4 已作废
     */
    @ApiModelProperty(value = "单据状态: -1 作废中 1 未完成 2 执行中 3 已完成 4 已关闭 5-已作废")
    private Integer documentStatus;

    /**
     * 销售类型：1 样品单 2 新签订单 3 复购订单 4 赠品单
     */
    @ApiModelProperty(value = "销售类型：1 样品单 2 新签订单 3 复购订单 4 赠品单")
    @Range(min = 1, max = 4, message = "{Range.BizExportOrderBase.saleType}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer saleType;

    /**
     * 流程id
     */
    @ApiModelProperty(value = "流程id")
    private Long instanceId;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderBase.customerId}")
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
    @Size(max = 64, message = "{Size.BizExportOrderBase.customerCode}")
    private String customerCode;

    /**
     * 客户名称
     */
    @ApiModelProperty(value = "客户名称")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizExportOrderBase.customerName}")
    private String customerName;

    /**
     * 客户国家信息
     */
    @ApiModelProperty(value = "客户国家信息")
    @Size(max = 50, message = "{Size.BizExportOrderBase.customerCountryName}")
    private String customerCountryName;

    /**
     * 联系人id
     */
    @ApiModelProperty(value = "联系人id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderBase.contactId}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long contactId;

    /**
     * 联系人
     */
    @ApiModelProperty(value = "联系人")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizExportOrderBase.contactName}")
    @Size(max = 64, message = "{Size.BizExportOrderBase.contactName}")
    private String contactName;

    /**
     * 联系电话
     */
    @ApiModelProperty(value = "联系电话")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizExportOrderBase.contactPhone}")
    private String contactPhone;

    /**
     * 客户订单号
     */
    @ApiModelProperty(value = "客户订单号")
    @Size(max = 64, message = "{Size.BizExportOrderBase.customerOrderNumber}")
    private String customerOrderNumber;

    /**
     * 订单有效期
     */
    @ApiModelProperty(value = "订单有效期")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderBase.orderValidityPeriod}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date orderValidityPeriod;

    /**
     * 中间商id
     */
    @ApiModelProperty(value = "中间商id")
    private Long middlemanId;

    /**
     * 中间商名称
     */
    @ApiModelProperty(value = "中间商名称")
    @Size(max = 64, message = "{Size.BizExportOrderBase.middlemanName}")
    private String middlemanName;

    /**
     * 币别Id
     */
    @ApiModelProperty(value = "币别Id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderBase.currencyId}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long currencyId;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    @Size(max = 100, message = "{Size.BizExportOrderBase.currencyName}")
    private String currencyName;

    /**
     * 销售公司
     */
    @ApiModelProperty(value = "销售公司")
    private String orgName;

    /**
     * 销售部门id
     */
    @ApiModelProperty(value = "销售部门id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizExportOrderBase.deptId}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long deptId;

    /**
     * 销售部门名称
     */
    @ApiModelProperty(value = "销售部门名称")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizExportOrderBase.deptName}")
    @Size(max = 20, message = "{Size.BizExportOrderBase.deptName}")
    private String deptName;

    /**
     * 订单备注
     */
    @ApiModelProperty(value = "订单备注")
    @Size(max = 500, message = "{Size.BizExportOrderBase.remark}")
    private String remark;

    /**
     * 交货日期
     */
    @ApiModelProperty(value = "交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date deliveryDate;

    /**
     * 唛头是否可以修改
     */
    @ApiModelProperty(value = "唛头是否可以修改", hidden = true)
    @TableField(value = "is_mark_modify")
    private Boolean markModify;

    /**
     * 是否工厂直发 true 是 false 否
     */
    @ApiModelProperty(value = "是否工厂直发 true 是 false 否")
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
     * 产品合计金额
     */
    @ApiModelProperty(value = "产品合计金额")
    private BigDecimal totalProductAmount;

    /**
     * 本位币产品合计金额
     */
    @TableField(value = "base_currency_total_product_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyTotalProductAmount;

    /**
     * 费用合计金额
     */
    @ApiModelProperty(value = "费用合计金额")
    private BigDecimal totalExpensesAmount;

    /**
     * 本位币费用合计金额
     */
    @TableField(value = "base_currency_total_expenses_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyTotalExpensesAmount;

    /**
     * 订单金额
     */
    @ApiModelProperty(value = "订单金额")
    @TableField(value = "total_order_amount")
    private BigDecimal totalOrderAmount;

    /**
     * 本位币订单金额
     */
    @TableField(value = "base_currency_order_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyOrderAmount;

    /**
     * 收款金额
     */
    @ApiModelProperty(value = "收款金额")
    @TableField(value = "receipt_amount")
    private BigDecimal receiptAmount;

    /**
     * 来源 0 新建 1 由报价单生成
     */
    @ApiModelProperty(value = "来源 0 新建 1 由报价单生成 2 数据导入")
    private Integer source;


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

    @TableField(value = "shipping_type_en_name", fill = FieldFill.UPDATE, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("运输方式英文名称")
    private String shippingTypeEnName;

    /**
     * 创建人名称
     */
    @ApiModelProperty(value = "创建人名称")
    private String createName;

    /**
     * 更新人名称
     */
    @ApiModelProperty(value = "更新人名称")
    private String updateName;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date shipmentDate;

    /**
     * 附件信息
     */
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

    @ApiModelProperty(value = "签约地点")
    private String contractPlace;

    @ApiModelProperty(value = "制单人id")
    @NotNull(message = "{NotNull.BizExportOrderBase.preparedBy}")
    @TableField(value = "prepared_by")
    private Long preparedBy;

    @ApiModelProperty(value = "制单人名称")
    @TableField(value = "prepared_name")
    private String preparedName;

    @ApiModelProperty(value = "协作人")
    @TableField(value = "cooperation_by", updateStrategy = FieldStrategy.ALWAYS)
    private Long cooperationBy;

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;

    @ApiModelProperty("开票状态：0未开票，1部分开票，2全部开票")
    @TableField(value = "invoiced_status")
    private Integer invoicedStatus;
}
