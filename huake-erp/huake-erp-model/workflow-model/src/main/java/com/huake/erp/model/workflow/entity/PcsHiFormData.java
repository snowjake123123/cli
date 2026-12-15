package com.huake.erp.model.workflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 历史-流程表单变量实体类
 *
 * @author wangkai
 * @since 2023-02-23
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_hi_form_data")
@ApiModel(value = "PcsHiFormData", description = "流程中心-历史-流程表单变量 实体类")
public class PcsHiFormData implements Serializable {
    @Serial
    private static final long serialVersionUID = 849502658050946524L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "流程实例ID")
    private Long instId;

    @ApiModelProperty(value = "流程运行实例ID")
    private Long executionId;

    @ApiModelProperty(value = "字段名")
    private String fCol;

    @ApiModelProperty(value = "字段类型")
    private String fType;

    @ApiModelProperty(value = "字段值，长度超出不予存储")
    private String fVal;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}
