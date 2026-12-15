package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.wms.enums.WmsInQualityInspectionCycleEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serial;

/**
 * 入库检验单(WmsInQualityInspection)实体类
 *
 * @author sunxk
 * @since 2023-04-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "wms_in_quality_inspection")
@ApiModel(value = "入库检验单", description = "入库检验单")
public class WmsInQualityInspection extends BaseModel {

    @Serial
    private static final long serialVersionUID = -50227376246638273L;


    @ApiModelProperty("入库检验单id")
    @TableId
    private Long inspectionId;

    @ApiModelProperty("入库检验单号")
    @NotBlank(message = "{NotBlank.WmsInQualityInspection.inspectionCode}")
    private String inspectionCode;

    @ApiModelProperty("单据状态1-未完成 2-执行中 3-已完成 4-已关闭 5-已作废")
    private Integer inspectionStatus;

    @ApiModelProperty(value = "冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    /**
     * @see WmsInQualityInspectionCycleEnum
     */
    @ApiModelProperty("检验类型 0-初检 1-复检")
    private Integer inspectionType;

    @ApiModelProperty("检验结果0-未检验 1-部分合格 2-不合格 3-合格")
    private Integer inspectionResult;

    @ApiModelProperty("检验员id")
    private Long inspectorId;

    @ApiModelProperty("检验员姓名")
    private String inspectorName;

    @ApiModelProperty("审核状态")
    private Integer approvalStatus;

    @ApiModelProperty("入库检验单备注")
    @Size(max = 200, message = "{Size.WmsInQualityInspection.orderRemarks}")
    private String orderRemarks;

    @ApiModelProperty("源单id")
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("源制单人")
    private String sourceBillUserName;
    
    @ApiModelProperty("源制单人id")
    private Long sourceBillUserId;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;

}

