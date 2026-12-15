package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;


/**
 * 生产退料入库单表(PmProductionReturnEntry)实体类
 *
 * @author xiaokang
 * @since 2025-07-18 16:30:34
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "pm_production_return_entry")
@ApiModel(value = "PmProductionReturnEntry", description = "生产退料入库单表-实体类")
public class PmProductionReturnEntry extends BaseModel {

    @Serial
    private static final long serialVersionUID = 231776889580838698L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId
    private Long entryId;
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
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;
    /**
     * 单据来源
     */
    @ApiModelProperty("单据来源")
    private Integer source;
    /**
     * 入库类型 1标准入库2赠品 3次品
     */
    @ApiModelProperty("入库类型 1标准入库2赠品 3次品")
    private Integer entryType;
    /**
     * 单据状态 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废
     */
    @ApiModelProperty("单据状态 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废")
    private Integer billStatus;
    /**
     * 订单冻结状态
     */
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus = Boolean.FALSE;
    /**
     * 退料部门id
     */
    @ApiModelProperty("退料部门id")
    private Long returnDeptId;
    /**
     * 退料部门名称
     */
    @ApiModelProperty("退料部门名称")
    private String returnDeptName;
    /**
     * 制单人名称
     */
    @ApiModelProperty("制单人名称")
    private String preparedName;
    /**
     * 退料人id
     */
    @ApiModelProperty("退料人id")
    private Long returnerBy;
    /**
     * 退料人名称
     */
    @ApiModelProperty("退料人名称")
    private String returnerName;
    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;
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
     * 源制单人id
     */
    @ApiModelProperty("源制单人id")
    private Long sourceBillPreparedId;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String sourceBillPreparedName;
    /**
     * 审核流程id
     */
    @ApiModelProperty("审核流程id")
    private Long instanceId;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    private Integer flowState;
    /**
     * 预计交货日期
     */
    @ApiModelProperty("预计交货日期")
    private String returnReason;
    /**
     * 退料仓库id
     */
    @ApiModelProperty("退料仓库id")
    private Long warehouseId;
    /**
     * 退料仓库名称
     */
    @ApiModelProperty("退料仓库名称")
    private String warehouseName;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;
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
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;

    /**
     * WMS 退料确认入库操作号。
     */
    @ApiModelProperty("WMS退料确认入库操作号")
    private String wmsInboundOperationId;

    /**
     * WMS 操作保护准备操作号。
     */
    @ApiModelProperty("WMS操作保护准备操作号")
    private String wmsGuardPrepareOperationId;

    /**
     * WMS 退料冲销入库操作号。
     */
    @ApiModelProperty("WMS退料冲销入库操作号")
    private String wmsReverseOperationId;

    /**
     * WMS 远程状态：0失败，1成功。
     */
    @ApiModelProperty("WMS远程状态：0失败，1成功")
    private Integer wmsRemoteStatus;

    /**
     * WMS 远程错误码。
     */
    @ApiModelProperty("WMS远程错误码")
    private String wmsRemoteErrorCode;

    /**
     * WMS 远程错误信息。
     */
    @ApiModelProperty("WMS远程错误信息")
    private String wmsRemoteErrorMessage;

}


