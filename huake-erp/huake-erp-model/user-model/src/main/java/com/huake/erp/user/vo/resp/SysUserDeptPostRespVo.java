package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 部门负责人、部门、岗位关联数据获取
 *
 * @author heyangyang
 * @since 2024-12-21
 */
@Getter
@Setter
public class SysUserDeptPostRespVo implements Serializable {

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("部门负责人id")
    private Long userId;

    @ApiModelProperty("部门负责人名称")
    private String userName;

    @ApiModelProperty("部门负责人岗位id")
    private Long postId;

    @ApiModelProperty("部门负责人岗位名称")
    private String postName;

}
