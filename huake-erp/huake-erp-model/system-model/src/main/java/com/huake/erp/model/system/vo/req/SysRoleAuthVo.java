package com.huake.erp.model.system.vo.req;

import com.huake.erp.user.entity.SysRoleDataPermissionCustom;
import com.huake.erp.user.vo.resp.SysRoleMenuVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.List;

/**
 * @author xiaokang
 * @since 2023-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysRoleAuthVo", description = "角色权限授权VO对象")
public class SysRoleAuthVo extends SysRoleMenuVo {

    @Serial
    private static final long serialVersionUID = 5338184914879710320L;

    /**
     * @see com.huake.erp.model.base.enums.DataScopeEnum
     */
    @ApiModelProperty("数据权限类型")
    @NotNull(message = "{NotNull.SysRoleAuthVo.dataScopeType}")
    private Integer dataScopeType;

    @ApiModelProperty("自定义授权信息")
    private List<SysRoleDataPermissionCustom> customs;

}
