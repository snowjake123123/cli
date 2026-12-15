package com.huake.erp.user.vo.req;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
 * @author xiaokang
 * @since 2022-12-06
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "SysRoleReqVo", description = "SysRoleReqVo对象")
public class SysRoleReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -7796940245827199310L;

    @ApiModelProperty("角色状态列表: 0-启用，1-未启用")
    private List<Integer> roleStatusList;

    @ApiModelProperty("组织ID列表")
    private List<Long> orgIdList;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门ids")
    private List<Long> deptIds;

    @ApiModelProperty("数据权限类型列表")
    private List<Integer> dataScopeTypes;
    
    @ApiModelProperty("租户ID")
    @JsonIgnore
    private Long tenantId;
}
