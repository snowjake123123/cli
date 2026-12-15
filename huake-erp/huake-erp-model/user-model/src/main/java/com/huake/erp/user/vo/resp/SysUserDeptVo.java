package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysDept;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author xiaokang
 * @since 2022-12-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysUserDeptVo", description = "SysUserDeptVo 对象")
public class SysUserDeptVo {

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("部门信息")
    private List<SysDept> dept;

}
