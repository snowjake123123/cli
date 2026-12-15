package com.huake.erp.model.edm.entity;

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
 * 邮件追踪开关
 *
 * @author xiaokang
 * @since 2024-07-17
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "edm_trace_config")
@ApiModel(value = "EdmTraceConfig", description = "邮件追踪开关-实体类")
public class EdmTraceConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 575559287318158188L;

    @ApiModelProperty("id")
    @TableId
    private Long id;

    @ApiModelProperty("追踪开关")
    private Boolean traceSwitch;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;

}


