package com.huake.erp.risk.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 风控-覆盖限额表(RiskLimitOverride)实体类
 * <p>部门/角色/用户 × 模块，仅用于提高额度，生效限额取 max</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_limit_override")
@ApiModel(value = "RiskLimitOverride", description = "风控-覆盖限额-实体类")
public class RiskLimitOverride extends BaseModel {

    @Serial
    private static final long serialVersionUID = 7712394728104937564L;

    /**
     * 覆盖限额ID
     */
    @ApiModelProperty("覆盖限额ID")
    @TableId
    private Long overrideId;
    /**
     * 覆盖维度 DEPT-部门 ROLE-角色 USER-用户
     */
    @ApiModelProperty("覆盖维度 DEPT-部门 ROLE-角色 USER-用户")
    @NotBlank(message = "覆盖维度不能为空")
    private String scopeType;
    /**
     * 维度对象ID
     */
    @ApiModelProperty("维度对象ID(部门/角色/用户ID)")
    @NotNull(message = "维度对象不能为空")
    private Long scopeId;
    /**
     * 受控模块ID
     */
    @ApiModelProperty("受控模块ID")
    @NotNull(message = "受控模块不能为空")
    private Long moduleId;
    /**
     * 覆盖限额
     */
    @ApiModelProperty("覆盖限额(≥1)，生效限额 = 命中的覆盖取最大（覆盖优先于模块默认）")
    @NotNull(message = "覆盖限额不能为空")
    @Min(value = 1, message = "覆盖限额必须大于0")
    private Integer overrideLimit;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

}
