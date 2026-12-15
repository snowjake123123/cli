package com.huake.erp.wms.entity;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-12-19
 */

@Data
@ApiModel(description = "报关单证基础信息表")
@TableName("wms_declaration_documents_base")
@EqualsAndHashCode(of = {"documentId", "documentCode"})
public class WmsDeclarationDocumentsBase {

    @ApiModelProperty(value = "单证主键id")
    @TableId(value = "document_id")
    private Long documentId;

    @ApiModelProperty(value = "发货单类型 0-普通单 1-合并单")
    private Integer invoiceType;

    @ApiModelProperty(value = "是否被合并 true-是 false-否")
    private Boolean isMerged;

    @ApiModelProperty(value = "母单ID/合并单ID，当是否被合并=1时生效")
    private Long parentId;

    @ApiModelProperty(value = "单证编码")
    @TableField("document_code")
    private String documentCode;

    @ApiModelProperty(value = "单证日期")
    @TableField("document_date")
    @JSONField(format = "yyyy-MM-dd")
    private Date documentDate;

    @ApiModelProperty(value = "单证状态 1-未完成 3-已完成")
    @TableField("document_status")
    private Integer documentStatus;

    @ApiModelProperty(value = "销售Id")
    @TableField("sale_ids")
    private String saleIds;

    @ApiModelProperty(value = "销售单号")
    @TableField("sale_no")
    private String saleNo;

    @ApiModelProperty(value = "客户名称")
    @TableField("customer_id")
    private Long customerId;

    @ApiModelProperty("客户原始id")
    private Long originalCustomerId;

    @ApiModelProperty(value = "客户名称")
    @TableField("customer_name")
    private String customerName;

    @ApiModelProperty(value = "客户地址")
    @TableField("customer_address")
    private String customerAddress;

    @ApiModelProperty(value = "客户所在国家id")
    @TableField("customer_country_id")
    private Long customerCountryId;

    @ApiModelProperty(value = "客户所在国家")
    @TableField("customer_country_name")
    private String customerCountryName;

    @ApiModelProperty(value = "联系人")
    @TableField("contact_name")
    private String contactName;

    @ApiModelProperty(value = "联系人电话")
    @TableField("contact_phone")
    private String contactPhone;

    @ApiModelProperty(value = "币别id")
    @TableField("currency_id")
    private Long currencyId;

    @ApiModelProperty(value = "币别")
    @TableField("currency_name")
    private String currencyName;
    /**
     * 币别符号
     */
    @ApiModelProperty(value = "币别符号")
    @TableField(exist = false)
    private String currencySymbol;

    @ApiModelProperty(value = "源单id")
    @TableField("source_order_id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单编号")
    @TableField("source_order_code")
    private String sourceOrderCode;

    @ApiModelProperty(value = "源单类型")
    @TableField("source_order_type")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "选中的销售订单id")
    @TableField("selected_sale_order_id")
    private Long selectedSaleOrderId;

    @ApiModelProperty(value = "选中的销售订单类型")
    @TableField("selected_sale_type")
    private Integer selectedSaleType;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("产品金额合计")
    @TableField("total_product_amount")
    private BigDecimal totalProductAmount;

    @ApiModelProperty("费用金额合计")
    @TableField("total_expenses_amount")
    private BigDecimal totalExpensesAmount;

    @ApiModelProperty("包装信息合计")
    @TableField("total_package_information")
    private BigDecimal totalPackageInformation;

    @ApiModelProperty("交货日期")
    @JSONField(format = "yyyy-MM-dd")
    private Date deliveryDate;

    @ApiModelProperty(value = "备注")
    @TableField("remark")
    private String remark;

    @ApiModelProperty(value = "打印状态")
    @TableField("print_status")
    private Integer printStatus;

    @ApiModelProperty(value = "打印次数")
    @TableField("print_times")
    private Integer printTimes;

    @ApiModelProperty(value = "创建人id")
    @TableField("create_by")
    private Long createBy;

    @ApiModelProperty(value = "创建人名称")
    @TableField("create_name")
    private String createName;

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;

    @ApiModelProperty(value = "跟单员名称")
    @TableField(value = "follower_name", exist = false)
    private String followerName;

    @ApiModelProperty(value = "创建时间")
    @TableField("create_time")
    private Date createTime;

    @ApiModelProperty(value = "更新人")
    @TableField("update_by")
    private Long updateBy;

    @ApiModelProperty(value = "更新时间")
    @TableField("update_time")
    private Date updateTime;

    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    @ApiModelProperty(value = "冻结状态")
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus;

    /**
     * 客户订单号
     */
    @ApiModelProperty(value = "客户订单号")
    @TableField(exist = false)
    private String customerOrderNumber;

    @ApiModelProperty(value = "产品合并状态")
    @TableField("product_merged_status")
    private Boolean productMergedStatus;

    @ApiModelProperty("BizOrderSourceEnum : 0 新增， 1 生成")
    private Integer source;
}
