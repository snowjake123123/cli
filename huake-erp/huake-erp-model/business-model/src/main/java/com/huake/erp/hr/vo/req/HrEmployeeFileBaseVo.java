package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 员工档案基础信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrEmployeeFileBaseVo", description = "员工档案基础信息实体类")
public class HrEmployeeFileBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4022940307554012942L;

    @ApiModelProperty("员工编号")
    private String employeeCode;

    @ApiModelProperty("员工工号")
    @NotBlank(message = "{NotBlank.HrEmployeeFileBaseVo.employeeId}")
    private String employeeId;

    @ApiModelProperty("中文名")
    private String chineseName;

    @ApiModelProperty("英文名")
    private String englishName;

    @ApiModelProperty("性别")
    @NotNull(message = "{NotNull.HrEmployeeFileBaseVo.gender}")
    private Integer gender;

    @ApiModelProperty("婚姻状况")
    private boolean maritalStatus;

    @ApiModelProperty("身份证号码")
    private String idNumber;

    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @NotNull(message = "{NotNull.HrEmployeeFileBaseVo.birthDate}")
    private Date birthDate;

    @ApiModelProperty("部门id")
    @NotNull(message = "{NotNull.HrEmployeeFileBaseVo.deptId}")
    private Long deptId;

    @ApiModelProperty("部门名称")
    @NotBlank(message = "{NotBlank.HrEmployeeFileBaseVo.deptName}")
    private String deptName;

    @ApiModelProperty("岗位id")
    @NotNull(message = "{NotNull.HrEmployeeFileBaseVo.postId}")
    private Long postId;

    @ApiModelProperty("岗位名称")
    @NotBlank(message = "{NotBlank.HrEmployeeFileBaseVo.postName}")
    private String postName;

    @ApiModelProperty("学历")
    @NotNull(message = "{NotNull.HrEmployeeFileBaseVo.education}")
    private Integer education;

    @ApiModelProperty("名族")
    private String nation;

    @ApiModelProperty("籍贯")
    private String nativePlace;

    @ApiModelProperty("户籍")
    private String censusRegister;

}
