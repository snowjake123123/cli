package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-06-06
 */
@Setter
@Getter
@ToString(callSuper = true)
public class SysBuildInDept implements Serializable {


    @Serial
    private static final long serialVersionUID = 3805072875886551508L;

    @ApiModelProperty("部门id")
    @TableId(value = "dept_id", type = IdType.ASSIGN_ID)
    private Long deptId;

    @ApiModelProperty("父部门id")
    private Long parentId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("部门英文名称")
    private String deptEnName;

    @ApiModelProperty("顺序")
    private Integer deptOrder;

    private Long createBy;

    private String createName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    private Long updateBy;

    private String updateName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;


}
