package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * @author xiaokang
 * @since 2022-12-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysDeptUpsertVo", description = "部门新增|编辑VO")
public class SysDeptUpsertVo {

    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysDeptUpsertVo.deptId}")
    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门编码")
    private String deptCode;

    @ApiModelProperty("所属组织id")
    @NotNull(message = "{NotNull.SysDeptUpsertVo.orgId}")
    private Long orgId;

    @ApiModelProperty("部门状态 0:启用，1禁用")
    @NotNull(message = "{NotNull.SysDeptUpsertVo.deptStatus}")
    private Integer deptStatus;

    /**
     * 父部门id
     */
    @ApiModelProperty("父部门id")
    private Long parentId;

    /**
     * 部门名称
     */
    @ApiModelProperty("部门名称")
    @Size(max = 20, message = "{Size.SysDeptUpsertVo.deptName}")
    @NotBlank(message = "{NotBlank.SysDeptUpsertVo.deptName}")
    private String deptName;

    /**
     * 部门英文名称
     */
    @ApiModelProperty("部门英文名称")
    @Size(max = 64, message = "{Size.SysDeptUpsertVo.deptEnName}")
    private String deptEnName;
    /**
     * 顺序
     */
    @ApiModelProperty("顺序")
    private Integer deptOrder;
    /**
     * 部门负责人
     */
    @ApiModelProperty("部门负责人")
    private Long deptLeader;
    /**
     * 联系电话
     */
    @Size(max = 11, message = "{Size.SysDeptUpsertVo.deptPhone}")
    @ApiModelProperty("联系电话")
    private String deptPhone;
    /**
     * 邮箱
     */
    @Size(max = 50, message = "{Size.SysDeptUpsertVo.deptEmail}")
    @ApiModelProperty("邮箱")
    private String deptEmail;

    @ApiModelProperty("备注")
    private String remarks;

}
