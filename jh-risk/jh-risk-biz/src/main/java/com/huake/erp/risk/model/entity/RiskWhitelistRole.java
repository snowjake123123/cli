package com.huake.erp.risk.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.List;

/**
 * 风控-例外白名单表-角色维度(RiskWhitelistRole)实体类
 * <p>角色 × 模块豁免，moduleId=0 表示全部模块。按角色豁免：角色成员变动（增删用户）自动生效，
 * 无需按用户逐条落库。</p>
 *
 * @author workbuddy
 * @since 2026-09-15
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_whitelist_role")
@ApiModel(value = "RiskWhitelistRole", description = "风控-例外白名单(角色维度)-实体类")
public class RiskWhitelistRole extends BaseModel {

    @Serial
    private static final long serialVersionUID = 7314834031024159562L;

    /**
     * 白名单ID
     */
    @ApiModelProperty("白名单ID")
    @TableId
    private Long whitelistId;

    /**
     * 豁免角色ID(sys_role.role_id)
     */
    @ApiModelProperty("豁免角色ID")
    @NotNull(message = "豁免角色不能为空")
    private Long roleId;

    /**
     * 受控模块ID，0=全部模块
     */
    @ApiModelProperty("受控模块ID，0=全部模块")
    private Long moduleId;

    /**
     * 状态 0-暂停 1-启用
     */
    @ApiModelProperty("状态 0-暂停 1-启用")
    private Integer status;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 豁免模块ID集合（批量保存用，0=全部模块；不入库）
     */
    @TableField(exist = false)
    @ApiModelProperty("豁免模块ID集合，0=全部模块")
    private List<Long> moduleIds;

}