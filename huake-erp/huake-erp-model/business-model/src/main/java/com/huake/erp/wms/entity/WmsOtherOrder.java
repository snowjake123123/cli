package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 其它入库单、其它出库单主表公共字段。
 *
 * <p>该抽象类只复用 Java 字段，不对应独立数据表；具体表由
 * {@link WmsOtherInOrder}、{@link WmsOtherOutOrder} 分别映射。</p>
 *
 * @author kimi
 * @since 2026-08-12
 */
@Getter
@Setter
@ApiModel(value = "WmsOtherOrder", description = "其它出入库单主表公共字段")
public abstract class WmsOtherOrder extends BaseModel {
    /**
     * 所属组织ID。
     */
    @ApiModelProperty("所属组织ID")
    private Long orgId;
    /**
     * 来源单据ID。
     */
    @ApiModelProperty("来源单据ID")
    private Long sourceBillId;
    /**
     * 来源单据编号。
     */
    @ApiModelProperty("来源单据编号")
    private String sourceBillCode;
    /**
     * 费用金额合计。
     */
    @ApiModelProperty("费用金额合计")
    private BigDecimal totalExpensesAmount;
    /**
     * 其它出入库单主键。
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("其它出入库单主键")
    private Long otherId;
    /**
     * 审批流程状态。
     */
    @ApiModelProperty("审批流程状态")
    private Integer flowState;
    /**
     * 单据类型：14其它出库，15其它入库。
     */
    @ApiModelProperty("单据类型：14其它出库，15其它入库")
    private Integer billType;
    /**
     * 单据业务状态。
     */
    @ApiModelProperty("单据业务状态")
    private Integer billStatus;
    /**
     * 审批流程实例ID。
     */
    @ApiModelProperty("审批流程实例ID")
    private Long instanceId;
    /**
     * 单据编号。
     */
    @ApiModelProperty("单据编号")
    private String billCode;
    /**
     * 单据日期。
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    private Date billDate;
    /**
     * 业务类型。
     */
    @ApiModelProperty("业务类型")
    private Integer businessType;
    /**
     * 业务类型名称，仅用于展示。
     */
    @TableField(exist = false)
    @ApiModelProperty("业务类型名称")
    private String businessTypeName;
    /**
     * 仓库ID。
     */
    @ApiModelProperty("仓库ID")
    private Long warehouseId;
    /**
     * 仓库管理员ID。
     */
    @ApiModelProperty("仓库管理员ID")
    private Long warehouseKeeperId;
    /**
     * 仓库名称。
     */
    @ApiModelProperty("仓库名称")
    private String warehouseName;
    /**
     * 仓库管理员名称。
     */
    @ApiModelProperty("仓库管理员名称")
    private String warehouseKeeperName;
    /**
     * 备注。
     */
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 打印状态。
     */
    @ApiModelProperty("打印状态")
    private Integer printStatus;
    /**
     * 打印次数。
     */
    @ApiModelProperty("打印次数")
    private Integer printTimes;
    /**
     * 制单人ID。
     */
    @ApiModelProperty("制单人ID")
    private Long preparedBy;
    /**
     * 制单人名称。
     */
    @ApiModelProperty("制单人名称")
    private String preparedName;
}
