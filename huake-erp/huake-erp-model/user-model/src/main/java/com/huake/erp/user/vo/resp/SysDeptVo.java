package com.huake.erp.user.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 部门VO对象
 *
 * @author xiaokang
 * @since 2022-11-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysDeptVo", description = "SysDeptVo 对象")
public class SysDeptVo {

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("父部门id")
    private Long parentId;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("部门编码")
    private String deptCode;

    @ApiModelProperty("所属组织名称")
    private String orgName;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("部门英文名称")
    private String deptEnName;

    @ApiModelProperty("顺序")
    private Integer deptOrder;

    @ApiModelProperty("部门负责人")
    private Long deptLeader;

    @ApiModelProperty("部门负责人名称")
    private String deptLeaderName;

    @ApiModelProperty("联系电话")
    private String deptPhone;

    @ApiModelProperty("邮箱")
    private String deptEmail;

    @ApiModelProperty("部门状态 0:启用，1禁用")
    private Integer deptStatus;

    @ApiModelProperty("删除标志")
    private Integer deleteFlag;

    @ApiModelProperty("创建人")
    private String createBy;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("上级部门名称")
    private String parentDeptName;

}
