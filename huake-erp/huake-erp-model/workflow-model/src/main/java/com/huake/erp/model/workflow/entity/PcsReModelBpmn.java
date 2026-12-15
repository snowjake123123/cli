package com.huake.erp.model.workflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 定义-流程模型(PcsReModel)表实体类
 *
 * @author wangkai
 * @since 2023-02-23
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_re_model_bpmn")
@ApiModel(value = "PcsReModelBpmn", description = "流程中心-定义-流程模型Bpmn 实体类")
public class PcsReModelBpmn implements Serializable {
    private static final long serialVersionUID = -41649225038028973L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "流程模型ID")
    private Long modelId;

    @ApiModelProperty(value = "流程内容, BPMN")
    private byte[] bpmn;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}
