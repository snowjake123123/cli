package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.Date;

/**
 * 出库检验单
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_out_quality_inspection")
@ApiModel(value = "WmsOutQualityInspection对象", description = "出库检验单")
public class WmsOutQualityInspection extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 出库检验单id
     */
    @ApiModelProperty(value = "出库检验单id")
    @TableId(value = "inspection_id", type = IdType.ASSIGN_ID)
    private Long inspectionId;

    /**
     * 来源订单id
     */
    @ApiModelProperty(value = "来源订单id")
    @TableField(value = "source_inspection_id")
    private Long sourceInspectionId;

    /**
     * 出库检验单号
     */
    @ApiModelProperty(value = "出库检验单号")
    @TableField("inspection_code")
    private String inspectionCode;

    /**
     * 单据状态0-未完成 1-执行中  2-已完成
     */
    @ApiModelProperty(value = "单据状态 1-未完成 2-执行中  3-已完成")
    @TableField("inspection_status")
    private Integer inspectionStatus;

    /**
     * 审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空
     */
    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    @TableField(value = "flow_state")
    private Integer flowState;

    /**
     * 检验类型 0-初检 1-复检
     */
    @ApiModelProperty(value = "检验类型 0-初检 1-复检")
    @TableField("inspection_type")
    private Integer inspectionType;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField("document_date")
    private Date documentDate;

    /**
     * 检验结果0-未检验 1-部分合格 2-不合格 3-合格
     */
    @ApiModelProperty(value = "检验结果0-未检验 1-部分合格 2-不合格 3-合格")
    @TableField("inspection_result")
    private Integer inspectionResult;

    /**
     * 检验员id
     */
    @ApiModelProperty(value = "检验员id")
    @TableField("inspector_id")
    private Long inspectorId;

    /**
     * 检验员姓名
     */
    @ApiModelProperty(value = "检验员姓名")
    @TableField("inspector_name")
    private String inspectorName;

    /**
     * 出库检验单备注
     */
    @ApiModelProperty(value = "出库检验单备注")
    @TableField("order_remarks")
    private String orderRemarks;


    /**
     * 源单类型 0 出运计划单
     */
    @ApiModelProperty(value = "源单类型")
    @TableField("source_bill_type")
    private Integer sourceBillType;

    /**
     * 审核流程id
     */
    @ApiModelProperty(value = "审核流程id")
    @TableField("instance_id")
    private Long instanceId;

    /**
     * 所属组织id
     */
    @ApiModelProperty(value = "所属组织id")
    @TableField("org_id")
    private Long orgId;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
