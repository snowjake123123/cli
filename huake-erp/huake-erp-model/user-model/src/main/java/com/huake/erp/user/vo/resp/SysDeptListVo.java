package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 部门VO对象
 *
 * @author kimi
 * @since 2022-11-02
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "SysDeptListVo", description = "SysDeptVo 对象")
public class SysDeptListVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9210993150311412819L;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门编码")
    private String deptCode;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("部门英文名称")
    private String deptEnName;

    @ApiModelProperty("顺序")
    private Integer deptOrder;

    @ApiModelProperty("父部门id")
    private Long parentId;

    @ApiModelProperty("部门负责人")
    private Long deptLeader;

    @ApiModelProperty("部门状态")
    private Integer deptStatus;

}
