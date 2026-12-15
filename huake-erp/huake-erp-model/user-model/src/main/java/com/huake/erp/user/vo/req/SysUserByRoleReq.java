package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 查询角色的关联用户参数
 *
 * @author wangkai
 * @since 2023-09-25
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysUserByRoleReq", description = "查询角色的关联用户参数")
public class SysUserByRoleReq extends PageVO {

    @Serial
    private static final long serialVersionUID = -488890519263246514L;

    @ApiModelProperty("角色id")
    private Long roleId;
}