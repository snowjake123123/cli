package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户权限内的用户ID和部门ID VO
 *
 * @author xiaokang
 * @since 2023-12-13
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysAuthUserAndDeptVo", description = "用户权限内的用户ID和部门ID 对象")
public class SysAuthUserAndDeptVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2535754319488038965L;

    @ApiModelProperty("部门")
    private List<SysDept> deptList = new ArrayList<>();

    @ApiModelProperty("用户")
    private List<SysUser> userList = new ArrayList<>();

}
