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
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 生产任务单-基础信息(BizProductionOrderBase)实体类
 *
 * @author jiangzc
 * @since 2023-06-12
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("生产任务单-基础信息")
@TableName("biz_production_order_base")
public class BizProductionOrderBase extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 2478090904264596045L;
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键id")
    private Long id;
    /**
     * 流程id
     */
    @ApiModelProperty(value = "流程id")
    private Long instanceId;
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
    private Date orderTime;
    /**
     * 单据状态：1未完成 2执行中 3已完成 4已作废
     */
    @ApiModelProperty(value = "单据状态：1未完成 2执行中 3已完成 4已作废")
    private Integer orderStatus;
    /**
     * 审核状态;
     */
    @ApiModelProperty(value = "审核状态")
    private Integer flowStatus;
    /**
     * 源单类型：1-内销订单, 2-出口订单
     */
    @ApiModelProperty(value = "源单类型：12-内销订单, 13-出口订单")
    private Integer saleType;

    @ApiModelProperty(value = "销售订单Id")
    private Long saleId;

    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;

    @ApiModelProperty(value = "销售订单制单人Id")
    private Long saleCreateBy;

    @ApiModelProperty(value = "销售订单制单人Id")
    private String saleCreateName;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    private String sourceOrderCode;
    /**
     * 源制单人id
     */
    @ApiModelProperty(value = "源制单人id")
    private Long sourcePreparedBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty(value = "源制单人名称")
    private String sourcePreparedName;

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
    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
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
    private String customerCode;

    @ApiModelProperty(value = "部门id")
    private Long deptId;
    /**
     * 生产单位
     */
    @ApiModelProperty(value = "生产单位")
    private String deptName;
    /**
     * 预计交货日期
     */
    @ApiModelProperty(value = "预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date estimatedDeliveryDate;

    @ApiModelProperty(value = "费用金额")
    private BigDecimal totalCostAmount;

    /**
     * 订单备注
     */
    @ApiModelProperty(value = "订单备注")
    private String remark;
    /**
     * 收款状态: 0 未收款 1 部分收款 2 已收款
     */
    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;
    /**
     * 入库状态: 0 未入库 1 部分入库 2 已入库
     */
    @ApiModelProperty(value = "入库状态: 0 未入库 1 部分入库 2 已入库")
    private Integer entryStatus;

    @ApiModelProperty(value = "付款状态: 0 未付款 1 部分付款 2 已付款")
    private Integer paymentStatus;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 生产单位
     */
    @ApiModelProperty(value = "生产单位")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String orgName;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    /**
     * 创建人名称
     */
    @ApiModelProperty(value = "创建人名称")
    private String createName;

    @ApiModelProperty(value = "是否暂存")
    private Boolean isTemp;


    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;
    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long cooperationBy;

    @ApiModelProperty("来源 0 新建 1 自动生成")
    private Integer source;

}
