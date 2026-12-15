package com.huake.erp.risk.model.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 风控-例外白名单表-角色维度(RiskWhitelistRole)展示对象
 * <p>按角色聚合展示：一个角色一行，多个豁免模块用「、」连接；moduleId=0 表示全部模块</p>
 *
 * @author workbuddy
 * @since 2026-09-15
 */
@Setter
@Getter
@ApiModel(value = "RiskWhitelistRoleRespVo", description = "风控-例外白名单(角色维度)-展示对象")
public class RiskWhitelistRoleRespVo {

    /**
     * 白名单ID（锚点记录：全部模块行优先，否则取第一条）
     */
    @ApiModelProperty("白名单ID")
    private Long whitelistId;

    /**
     * 豁免角色ID
     */
    @ApiModelProperty("豁免角色ID")
    private Long roleId;

    /**
     * 豁免角色名称
     */
    @ApiModelProperty("豁免角色名称")
    private String roleName;

    /**
     * 锚点模块ID（0=全部模块）
     */
    @ApiModelProperty("锚点模块ID")
    private Long moduleId;

    /**
     * 豁免模块ID集合，0=全部模块
     */
    @ApiModelProperty("豁免模块ID集合，0=全部模块")
    private List<Long> moduleIds;

    /**
     * 豁免模块名称（聚合展示，全部模块时显示"全部模块"）
     */
    @ApiModelProperty("豁免模块名称")
    private String moduleName;

    /**
     * 状态 0-暂停 1-启用（任一启用即视为启用）
     */
    @ApiModelProperty("状态 0-暂停 1-启用")
    private Integer status;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 该角色全部分录ID集合（供行级删除/启停用）
     */
    @ApiModelProperty("该角色全部分录ID集合")
    private List<Long> ids;

}