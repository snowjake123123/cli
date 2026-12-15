package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysDept;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-01-13
 */
@Getter
@Setter
public class SysDeptFindUserAndPostVo extends SysDeptFindUserVo {

    @ApiModelProperty("删除的部门信息")
    private List<SysDept> deletedDept;

    @ApiModelProperty("删除的岗位部门信息")
    private List<SysPostDeptDataVo> deletedPostDept;

}
