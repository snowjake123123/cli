package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-04-17
 */
@Getter
@Setter
public class HrEmployeeFileDeptPostRespVo implements Serializable {
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("员工ID")
    private Long employeeId;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("岗位ID")
    private Long postId;

    @ApiModelProperty("直属主管ID")
    private Long directManagerId;

    @ApiModelProperty("分属主管ID")
    private Long subManagerId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("岗位名称")
    private Boolean isMain;

    @ApiModelProperty("直属主管姓名")
    private String directManagerName;

    @ApiModelProperty("分属主管姓名")
    private String subManagerName;
}
