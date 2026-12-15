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
 * 被面谈人员工档案卡片（面谈详情"员工档案"tab 只读展示，GGXM-2771 重构 R-04）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkIntervieweeFileVo", description = "被面谈人员工档案卡片")
public class HrTalkIntervieweeFileVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("员工档案id")
    private Long employeeId;

    @ApiModelProperty("员工编号")
    private String employeeCode;

    @ApiModelProperty("员工工号")
    private String employeeJobNumber;

    @ApiModelProperty("头像")
    private String avatar;

    @ApiModelProperty("姓名")
    private String employeeName;

    @ApiModelProperty("员工状态名称(在职/离职等)")
    private String employeeStatusName;

    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("离职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date leaveDate;

    @ApiModelProperty("司龄(展示文案)")
    private String serviceYears;

    @ApiModelProperty("员工类型名称")
    private String employeeTypeName;

    @ApiModelProperty("联系电话")
    private String phone;
}
