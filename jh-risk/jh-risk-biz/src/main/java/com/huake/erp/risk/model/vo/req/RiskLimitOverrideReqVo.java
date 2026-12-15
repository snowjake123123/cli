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
 * 风控-覆盖限额矩阵查询VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskLimitOverrideReqVo", description = "风控-覆盖限额矩阵查询VO")
public class RiskLimitOverrideReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 4421394728104937572L;

    @ApiModelProperty("覆盖维度 DEPT-部门 ROLE-角色 USER-用户")
    private String scopeType;

    @ApiModelProperty("维度对象ID集合，为空则查全部")
    private List<Long> scopeIds;

    @ApiModelProperty("受控模块ID集合，为空则查全部启用监控的模块")
    private List<Long> moduleIds;

    @ApiModelProperty("组织ID（服务端从登录上下文注入，前端无需传）")
    private Long orgId;

}
