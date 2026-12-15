package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author kimi
 * @since 2023-05-26
 **/
@Setter
@Getter
@ToString
@EqualsAndHashCode
public class SysUserDeptReportVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1740701982113261037L;

    @ApiModelProperty("id")
    private Long userId;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("用户编号")
    private String userCode;

    @ApiModelProperty("姓名")
    private String realName;

    @ApiModelProperty("英文名")
    private String userEnName;

    @ApiModelProperty("用户性别 0男1女")
    private Integer sex;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("部门id")
    private Long deptId;
}
