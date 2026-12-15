package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 职级档案响应结果
 *
 * @author lwk
 * @since 2026-06-15
 */
@Getter
@Setter
@ApiModel(value = "HrGradeArchiveRespVo", description = "职级档案响应结果")
public class HrGradeArchiveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("档案ID")
    private Long archiveId;

    @ApiModelProperty("档案编号")
    private String archiveCode;

    @ApiModelProperty("员工ID")
    private Long employeeId;

    @ApiModelProperty("员工编号")
    private String employeeCode;

    @ApiModelProperty("员工工号")
    private String employeeJobNumber;

    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("职级等级")
    private String primaryLevelName;

    @ApiModelProperty("专业等级")
    private String professionalLevelName;

    @ApiModelProperty("管理等级")
    private String managerLevelName;

    @ApiModelProperty("技术等级")
    private String technicalLevelName;

    @ApiModelProperty("合伙等级")
    private String partnerLevelName;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty(value = "创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人")
    private Long updateBy;

    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("更新人名称")
    private String updateName;

}
