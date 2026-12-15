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
 * 风控-例外白名单表(RiskWhitelist)实体类
 * <p>用户 × 模块豁免，moduleId=0 表示全部模块</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_whitelist")
@ApiModel(value = "RiskWhitelist", description = "风控-例外白名单-实体类")
public class RiskWhitelist extends BaseModel {

    @Serial
    private static final long serialVersionUID = 2213394728104937565L;

    /**
     * 白名单ID
     */
    @ApiModelProperty("白名单ID")
    @TableId
    private Long whitelistId;
    /**
     * 豁免用户ID
     */
    @ApiModelProperty("豁免用户ID")
    @NotNull(message = "豁免用户不能为空")
    private Long userId;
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
