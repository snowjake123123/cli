package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 用户查询部门下岗位VO对象
 *
 * @author zhangfan
 * @since 2024-04-28
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysPostDeptDataVo", description = "SysPostDeptDataVo对象")
public class SysPostDeptDataVo {

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("岗位编码")
    private String postCode;

    @ApiModelProperty("岗位中文名称")
    private String postName;

    @ApiModelProperty("岗位英文名称")
    private String postEnName;

    @ApiModelProperty("部门id")
    private List<Long> deptIds;

    @ApiModelProperty("岗位状态：0：启用，1：未启用|禁用")
    private String postStatus;
}
