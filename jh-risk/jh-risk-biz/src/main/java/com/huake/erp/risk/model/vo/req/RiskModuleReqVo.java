package com.huake.erp.risk.model.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 风控-受控模块查询VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskModuleReqVo", description = "风控-受控模块查询VO")
public class RiskModuleReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1121394728104937570L;

    @ApiModelProperty("模块ID集合")
    private List<Long> moduleIds;

    @ApiModelProperty("关联菜单ID")
    private Long menuId;

    @ApiModelProperty("启用状态 0-停用 1-启用")
    private Integer enabled;

    @ApiModelProperty("是否仅查询已启用监控的模块(default_limit>=1 且 enabled=1)")
    private Boolean onlyMonitored;

    @ApiModelProperty("组织ID（服务端从登录上下文注入，前端无需传）")
    private Long orgId;

}
