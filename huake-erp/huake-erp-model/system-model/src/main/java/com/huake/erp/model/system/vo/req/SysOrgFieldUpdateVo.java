package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 字段模块
 *
 * @author wangkai
 * @since 2023-06-29
 */
@Data
@ApiModel(value = "sysOrgFieldUpdateVo", description = "字段模块")
public class SysOrgFieldUpdateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6831782636396017593L;

    @ApiModelProperty(value = "字段ID")
    @NotNull
    private Long fieldId;

    @ApiModelProperty(value = "是否启用 true-是 false-否")
    @NotNull
    private Boolean isEnable;

    @ApiModelProperty(value = "是否必录 true-是 false-否")
    @NotNull
    private Boolean isRequired;
}
