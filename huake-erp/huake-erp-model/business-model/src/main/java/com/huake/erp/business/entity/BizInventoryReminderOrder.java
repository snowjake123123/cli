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
 * 入库提醒单基础实体类
 *
 * @author
 * @since 2025-04-09
 */
@Getter
@Setter
@TableName("biz_inventory_reminder_order")
@ApiModel(value = "入库提醒单基础实体类")
public class BizInventoryReminderOrder extends BaseModel {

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

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 0未冻结，true 1冻结")
    private Boolean orderFreezeStatus;

    /**
     * 预计到货日期
     */
    @ApiModelProperty(value = "预计到货日期", notes = "默认当前日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectArrivalTime;

    /**
     * 承运商id
     */
    @ApiModelProperty(value = "承运商id", notes = "调去系统供应商档案")
    private Long carrierId;

    /**
     * 承运商名称
     */
    @ApiModelProperty(value = "承运商名称", notes = "可自己填写")
    private String carrierName;

    /**
     * 运输方式
     */
    @ApiModelProperty(value = "运输方式", notes = "调取基础资料-运输方案")
    private String transportMode;

    /**
     * 物流单号
     */
    @ApiModelProperty(value = "物流单号")
    private String logisticsNum;

    /**
     * 仓库接收人id
     */
    @ApiModelProperty(value = "仓库接收人id", notes = "自动检索员工名录")
    private String recipientId;

    /**
     * 仓库接收人名称
     */
    @ApiModelProperty(value = "仓库接收人名称")
    private String recipientName;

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
    @TableField("supplier_id")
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

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;
}
