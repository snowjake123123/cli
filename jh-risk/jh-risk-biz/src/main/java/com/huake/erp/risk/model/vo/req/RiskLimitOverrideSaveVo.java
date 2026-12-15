package com.huake.erp.risk.model.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 风控-覆盖限额保存VO
 * <p>overrideLimit 为空或 ≤0 表示清除覆盖，恢复走模块默认额</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskLimitOverrideSaveVo", description = "风控-覆盖限额保存VO")
public class RiskLimitOverrideSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1221394728104937578L;

    @ApiModelProperty("覆盖限额ID（编辑时必传，用于定位被修改的记录；为空表示新增）")
    private Long overrideId;

    @ApiModelProperty("覆盖维度 DEPT-部门 ROLE-角色 USER-用户")
    @NotBlank(message = "覆盖维度不能为空")
    private String scopeType;

    @ApiModelProperty("维度对象ID(部门/角色/用户ID)")
    @NotNull(message = "维度对象不能为空")
    private Long scopeId;

    @ApiModelProperty("受控模块ID")
    @NotNull(message = "受控模块不能为空")
    private Long moduleId;

    @ApiModelProperty("覆盖限额，为空或 ≤0 表示清除覆盖")
    private Integer overrideLimit;

}
