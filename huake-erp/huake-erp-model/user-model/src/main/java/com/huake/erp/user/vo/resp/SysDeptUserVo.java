package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysUser;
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
@ApiModel(value = "SysDeptUserVo", description = "SysDeptUserVo 对象")
public class SysDeptUserVo {

    @ApiModelProperty("组织Id")
    private Long deptId;

    @ApiModelProperty("组织名称")
    private String deptName;

    @ApiModelProperty("部门信息")
    private List<SysUser> users;

}
