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
 * 员工档案列表查询响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
@Getter
@Setter
@ToString
@ApiModel(description = "员工档案列表查询响应实体类", value = "HrEmployeeFilePageRespVo")
public class HrEmployeeFilePageRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8527036312521250297L;

    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("关联用户ID（NULL表示未关联用户）")
    private Long userId;

    @ApiModelProperty("员工编码")
    private String employeeCode;

    @ApiModelProperty("员工工号")
    private String employeeJobNumber;

    @ApiModelProperty("头像")
    private String profilePhoto;

    @ApiModelProperty("姓名")
    private String employeeName;

    @ApiModelProperty("英文名")
    private String englishName;

    @ApiModelProperty("所属部门（主部门）")
    private String deptNameStr;

    @ApiModelProperty("岗位名称（主岗位）")
    private String postNameStr;

    @ApiModelProperty("员工状态：1-试用期 2-已转正 3-已离职 4-退休 5-待岗/停工")
    private Integer employeeStatus;

    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("离职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date leaveDate;

    @ApiModelProperty("员工类型：1-全职 2-兼职 3-实习 4-劳务派遣 5-外包 6-退休返聘 8-顾问 9-其他")
    private Integer employeeType;

    @ApiModelProperty("联系方式")
    private String phone;

    @ApiModelProperty("司龄")
    private String serviceYears;

    @ApiModelProperty("【司龄】首次入职本公司日期")
    private Date firstEntryDate;

    @ApiModelProperty("【司龄】最近一次入职日期")
    private Date lastEntryDate;

    @ApiModelProperty("【司龄】最后一次离职日期（NULL=在职）")
    private Date lastLeaveDate;

}
