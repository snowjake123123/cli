package com.huake.erp.model.workflow.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.enums.PcsBillOperationScenarioEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 定义-流程模型(PcsReModel)表实体类
 *
 * @author wangkai
 * @since 2023-02-23
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_re_model")
@ApiModel(value = "PcsReModel", description = "流程中心-定义-流程模型 实体类")
public class PcsReModel implements Serializable {


    @Serial
    private static final long serialVersionUID = -41649225038028973L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "流程分类ID")
    @NotNull(message = "{NotNull.PcsReModel.categoryId}")
    private Long categoryId;

    @ApiModelProperty(value = "流程名称")
    @NotEmpty(message = "{NotEmpty.PcsReModel.name}")
    private String name;

    @ApiModelProperty(value = "部署状态 true-已部署，false-未部署")
    private Boolean isEnabled;

    @ApiModelProperty(value = "描述")
    private String description;

    @ApiModelProperty(value = "创建人")
    private Long createBy;

    @ApiModelProperty(value = "创建人名称")
    @TableField(exist = false)
    private String realName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "最后修改人")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty(value = "最后修改时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @ApiModelProperty(value = "系统单据ID")
    private Long billId;

    @ApiModelProperty(value = "系统单据名称")
    private String billName;

    @ApiModelProperty(value = "系统单据操作场景")
    private Integer billOperationScenario;

    @ApiModelProperty(value = "系统单据操作场景描述")
    @TableField(exist = false)
    private String billOperationScenarioDesc;

    @ApiModelProperty("所属单据编码")
    @TableField(exist = false)
    private String billCode;

    @ApiModelProperty(value = "触发器ID，流程通过的自动执行任务，多个以,分割")
    private String agreeTrigger;

    @ApiModelProperty(value = "触发器ID，流程驳回的自动执行任务，多个以,分割")
    private String rejectTrigger;

    @ApiModelProperty(value = "触发器ID，流程拒绝的自动执行任务，多个以,分割")
    private String returnTrigger;

    @ApiModelProperty(value = "触发器ID，取消流程的自动执行任务，多个以,分割")
    private String cancelTrigger;

    @ApiModelProperty(value = "版本号")
    private Integer version;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    public String getBillOperationScenarioDesc() {
        if (billOperationScenario != null) {
            this.billOperationScenarioDesc = PcsBillOperationScenarioEnum.getByCode(billOperationScenario).getDesc();
        }
        return billOperationScenarioDesc;
    }
}
