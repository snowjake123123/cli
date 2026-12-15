package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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
 * 员工档案基本信息实体类
 *
 * @author jiangzc
 * @since 2026-04-01
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("员工档案基本信息实体类")
@TableName("hr_employee_file_base")
public class HrEmployeeFileBase implements Serializable {

    @Serial
    private static final long serialVersionUID = 5133530066216190293L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("user_id")
    @ApiModelProperty("用户id")
    private Long userId;

    @TableField("employee_code")
    @ApiModelProperty("员工编码，唯一")
    private String employeeCode;

    @TableField("employee_job_number")
    @ApiModelProperty("员工工号")
    private String employeeJobNumber;

    @TableField("employee_name")
    @ApiModelProperty("姓名")
    private String employeeName;

    @TableField("english_name")
    @ApiModelProperty("英文名")
    private String englishName;

    @TableField("gender")
    @ApiModelProperty("性别：1-男 2-女 3-其他")
    private String gender;

    @TableField("birth_date")
    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthDate;

    @TableField("calendar_type")
    @ApiModelProperty("日期类型：1阳历，2阴历")
    private Integer calendarType;

    @TableField("phone")
    @ApiModelProperty("联系电话")
    private String phone;

    @TableField("wechat")
    @ApiModelProperty("微信号码")
    private String wechat;

    @TableField("personal_email")
    @ApiModelProperty("联系邮箱")
    private String personalEmail;

    @TableField("nation")
    @ApiModelProperty("民族，存储汉字")
    private String nation;

    @TableField("political_status")
    @ApiModelProperty("政治面貌：1-中共党员 2-中共预备党员 3-共青团员 4-民主党派 5-无党派人士 6-群众")
    private Integer politicalStatus;

    @TableField("marital_status")
    @ApiModelProperty("婚姻状况：1-未婚 2-已婚 3-离异 4-丧偶")
    private Integer maritalStatus;

    @TableField("residential_address")
    @ApiModelProperty("居住地址")
    private String residentialAddress;

    @TableField("household_address")
    @ApiModelProperty("户籍地址")
    private String householdAddress;

    @TableField("first_work_date")
    @ApiModelProperty("首次参加工作时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date firstWorkDate;

    @TableField("foreign_language")
    @ApiModelProperty("外语语种，多个值使用逗号分隔")
    private String foreignLanguage;

    @TableField("foreign_language_level")
    @ApiModelProperty("外语等级")
    private String foreignLanguageLevel;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    /**
     * 入职日期（面谈跑批联查 hr_employee_file_job 的非持久化附加字段）
     */
    @ApiModelProperty(value = "入职日期(联查hr_employee_file_job)", hidden = true)
    @TableField(exist = false)
    private Date entryDate;

    /**
     * 转正日期（联查 hr_employee_file_job）
     */
    @ApiModelProperty(value = "转正日期(联查hr_employee_file_job)", hidden = true)
    @TableField(exist = false)
    private Date regularDate;

    /**
     * 在职状态: 1 试用期 2 已转正 3 已离职 4 退休 5 待岗（联查）
     */
    @ApiModelProperty(value = "在职状态(联查)", hidden = true)
    @TableField(exist = false)
    private Integer employeeStatus;

    /**
     * 主岗部门id（联查 hr_employee_file_dept_post，is_main=1）
     */
    @ApiModelProperty(value = "主岗部门id(联查)", hidden = true)
    @TableField(exist = false)
    private Long deptId;

    /**
     * 主岗部门名称（联查 sys_dept）
     */
    @ApiModelProperty(value = "主岗部门名称(联查sys_dept)", hidden = true)
    @TableField(exist = false)
    private String deptName;

    /**
     * 主岗岗位id（联查 hr_employee_file_dept_post，is_main=1）
     */
    @ApiModelProperty(value = "主岗岗位id(联查)", hidden = true)
    @TableField(exist = false)
    private Long postId;

    /**
     * 主岗直属主管员工档案id（联查 hr_employee_file_dept_post.direct_manager_id，存员工ID非账号ID）
     */
    @ApiModelProperty(value = "主岗直属主管员工档案id(联查)", hidden = true)
    @TableField(exist = false)
    private Long directManagerId;

}
