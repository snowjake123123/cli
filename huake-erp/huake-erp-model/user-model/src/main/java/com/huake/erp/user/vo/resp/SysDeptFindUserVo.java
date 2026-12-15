package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysDept;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 部门查询用户,岗位VO对象
 *
 * @author zhangfan
 * @since 2024-04-28
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysDeptFindUserVo", description = "SysDeptFindUserVo 对象")
public class SysDeptFindUserVo {

    @ApiModelProperty("部门信息")
    private List<SysDept> dept;

    @ApiModelProperty("用户部门信息")
    private List<SysUserDeptDataVo> userDept;

    @ApiModelProperty("岗位部门信息")
    private List<SysPostDeptDataVo> postDept;

}
