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
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 工厂发货单
 *
 * @author xiaokang
 * @since 2025-04-08
 */
@Getter
@Setter
@TableName("biz_factory_invoice_order")
@ApiModel(value = "工厂发货单基础实体类")
public class BizFactoryInvoiceOrder extends BaseModel {

    @Serial
    private static final long serialVersionUID = -5897565050512587505L;

    @ApiModelProperty(value = "主键id")
    @TableId(value = "notice_id", type = IdType.ASSIGN_ID)
    private Long noticeId;
    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号", notes = "调用编码规则生成传入")
    private String orderCode;
    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期", notes = "")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTime;

    /**
     * 单据状态: 1 未完成 2 已完成'
     */
    @ApiModelProperty(value = "单据状态: 1 未完成 3 已完成 ")
    private Integer orderStatus;
    /**
     * 预计到货日期
     */
    @ApiModelProperty(value = "预计到货日期", notes = "默认当前日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectArrivalTime;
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
     * 源单类型
     */
    @ApiModelProperty(value = "源单类型")
    private String purchaseTypeName;
    /**
     * 源单类型
     */
    @ApiModelProperty(value = "源单类型")
    private Integer purchaseType;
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

    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;

    /**
     * 供应商名称
     */
    @ApiModelProperty(value = "供应商名称")
    private String supplierName;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @TableField(exist = false)
    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @TableField(exist = false)
    @ApiModelProperty(value = "销售订单id")
    private Long saleId;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @TableField("instance_id")
    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("是否自动创建")
    @TableField("is_auto_create")
    private Boolean isAutoCreate = false;
    /**
     * 制单人id
     */
    @ApiModelProperty(value = "制单人id")
    private Long preparedBy;
    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    private String preparedName;
    /**
     * 协作人id
     */
    @ApiModelProperty(value = "协作人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long cooperationBy;

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;
    @TableField(exist = false)
    private String cooperationName;
    @TableField(exist = false)
    @ApiModelProperty(value = "跟单员名称")
    private String followerName;
}
