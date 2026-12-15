package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 部门表
 *
 * @author sunxk
 * @since 2022-12-02
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_dept")
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysDept", description = "部门实体")
public class SysDept extends BaseModel {

    @Serial
    private static final long serialVersionUID = -3838415005802304916L;

    @ApiModelProperty("部门id")
    @TableId(value = "dept_id", type = IdType.ASSIGN_ID)
    private Long deptId;

    @ApiModelProperty("部门编码")
    private String deptCode;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    /**
     * 父部门id
     */
    @ApiModelProperty("父部门id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long parentId;

    /**
     * 部门名称
     */
    @ApiModelProperty("部门名称")
    private String deptName;

    /**
     * 部门英文名称
     */
    @ApiModelProperty("部门英文名称")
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
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long deptLeader;
    /**
     * 联系电话
     */
    @ApiModelProperty("联系电话")
    private String deptPhone;
    /**
     * 邮箱
     */
    @ApiModelProperty("邮箱")
    private String deptEmail;
    /**
     * 部门状态(0:启用，1禁用)
     */
    @ApiModelProperty("部门状态0:启用，1禁用")
    private Integer deptStatus;

    @ApiModelProperty("备注")
    private String remarks;


}
