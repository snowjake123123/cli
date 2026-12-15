package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 员工档案基本信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-05
 */
@Getter
@Setter
@ToString
@ApiModel(description = "员工档案基本信息响应实体类", value = "HrEmployeeFileBaseRespVo")
public class HrEmployeeFileBaseRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4277511807829403911L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("员工编号")
    private String employeeCode;

    @ApiModelProperty("员工工号")
    private String employeeJobNumber;

    @ApiModelProperty("姓名")
    private String employeeName;

    @ApiModelProperty("英文名")
    private String englishName;

    @ApiModelProperty("性别")
    private Integer gender;

    @ApiModelProperty("婚姻状况")
    private boolean maritalStatus;

    @ApiModelProperty("身份证号码")
    private String idNumber;

    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthDate;

    @ApiModelProperty("年龄")
    private Integer age;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("学历")
    private Integer education;

    @ApiModelProperty("名族")
    private String nation;

    @ApiModelProperty("籍贯")
    private String nativePlace;

    @ApiModelProperty("户籍")
    private String censusRegister;

}
