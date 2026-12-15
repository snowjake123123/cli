package com.huake.erp.user.vo.resp;

import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.user.entity.SysRole;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 角色列表VO对象
 *
 * @author xiaokang
 * @since 2022-11-02
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString
@ApiModel(value = "SysRoleVo", description = "SysRoleVo对象")
public class SysRoleVo extends SysRole {
    @Serial
    private static final long serialVersionUID = 3377737684757454005L;

    /**
     * @see com.huake.erp.user.enums.RoleTypeEnum
     */
    @ApiModelProperty("角色类型名称")
    private String roleTypeName;

    @ApiModelProperty("内置角色名称")
    private String buildInRoleName;

    /**
     * @see com.huake.erp.model.base.enums.EnableDisableEnum
     */
    @ApiModelProperty("角色状态名称")
    private String roleStatusName;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty(value = "更新人名称")
    private String updateName;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("数据权限类型")
    private Integer dataScopeType;

    @ApiModelProperty("部门信息")
    private List<DeptIdName> deptList;

}
