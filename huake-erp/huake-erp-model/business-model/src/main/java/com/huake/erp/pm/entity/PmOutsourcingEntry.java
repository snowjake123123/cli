package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.util.Date;

/**
 * 委外入库单基础信息表(PmOutsourcingEntry)实体类
 *
 * @author kimi
 * @since 2025-07-10
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "pm_outsourcing_entry")
@ApiModel(value = "PmOutsourcingEntry", description = "委外入库单-实体类")
public class PmOutsourcingEntry extends BaseModel {

    @Serial
    private static final long serialVersionUID = 949602079571107637L;
    /**
     * 主键id
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long entryId;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    @TableField(value = "flow_state")
    private Integer flowState;
    /**
     * 审核流程id
     */
    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String billCode;

    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;
    /**
     * 入库日期
     */
    @ApiModelProperty("入库日期")
    @NotNull(groups = {SubmitGroup.class, UpdateGroup.class}, message = "{NotNull.PmOutsourcingEntry.entryDate}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;
    /**
     * 业务类型 不调用基础资料以及辅助资料，0采购入库1委外入库
     */
    @ApiModelProperty("业务类型")
    private Integer entryType;

    @ApiModelProperty(value = "业务类型名称,可不传", hidden = true)
    @TableField(exist = false)
    private String entryTypeName;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceBillId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceBillCode;
    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型")
    private Integer sourceBillType;
    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型名称，可不传值")
    @TableField(exist = false)
    private String sourceBillTypeName;
    /**
     * 单据状态 0未完成1已完成
     */
    @ApiModelProperty("单据状态")
    private Integer billStatus;
    /**
     * 委外部门id
     */
    @ApiModelProperty("委外部门id")
    private Long proDeptId;
    /**
     * 委外部门名称
     */
    @ApiModelProperty("委外部门名称")
    private String proDeptName;
    /**
     * 委外单位id
     */
    @ApiModelProperty(value = "委外单位id")
    @TableField("supplier_id")
    private Long supplierId;

    /**
     * 委外单位名称
     */
    @ApiModelProperty(value = "委外单位名称")
    @TableField("supplier_name")
    private String supplierName;

    /**
     * 源制单人id
     */
    @ApiModelProperty("源制单人id")
    private Long sourceBillPreparedId;

    /**
     * 源单制单人
     */
    @ApiModelProperty("源单制单人")
    private String sourceBillPreparedName;

    @ApiModelProperty(value = "预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;
    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;
    /**
     * 备注
     */
    @Size(groups = {SubmitGroup.class, UpdateGroup.class},
            max = NumberConstants.TWO_HUNDRED, message = "{Size.PmOutsourcingEntry.remarks}")
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;
    /**
     * 检验状态
     */
    @ApiModelProperty("检验状态 2 未检验、3 已送检、4 已检验")
    private Integer inspectionStatus;
    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    @NotBlank(groups = SubmitGroup.class, message = "{NotBlank.PmOutsourcingEntry.warehouseName}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String warehouseName;
    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.PmOutsourcingEntry.warehouseId}")
    private Long warehouseId;

    @ApiModelProperty("单据来源 0新增1生成")
    private Integer source;

    @ApiModelProperty("父委外入库单ID")
    private Long sourceEntryId;

    @ApiModelProperty("拆单原因")
    private String splitReason;

    @ApiModelProperty("销售订单订单号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    String saleOrderCode;
    
    @ApiModelProperty("销售订单订单号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long saleOrderId;

    @ApiModelProperty("销售订单订单号")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long saleOrderCreateBy;

    @ApiModelProperty("销售订单制单人")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String saleOrderCreateName;

    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus = Boolean.FALSE;

    @TableField("wms_guard_prepare_operation_id")
    private String wmsGuardPrepareOperationId;

    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long cooperationBy;

    /**
     * 协作人名称
     */
    @ApiModelProperty(value = "协作人名称")
    @TableField(exist = false)
    private String cooperationName;
}

