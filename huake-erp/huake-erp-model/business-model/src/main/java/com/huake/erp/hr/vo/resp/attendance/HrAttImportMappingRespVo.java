package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 导入人员映射响应。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("导入人员映射响应")
public class HrAttImportMappingRespVo {
    /**
     * 人员映射记录ID，保存人员选择时作为mappingId回传。
     */
    @ApiModelProperty(value = "人员映射记录ID，保存人员选择时作为mappingId回传")
    private Long id;

    /**
     * 钉钉文件中的员工姓名，用于人员匹配。
     */
    @ApiModelProperty(value = "钉钉文件中的员工姓名，用于人员匹配")
    private String externalEmployeeName;

    /**
     * 钉钉文件中的外部工号，仅展示，不作为系统员工ID。
     */
    @ApiModelProperty(value = "钉钉文件中的外部工号，仅展示，不作为系统员工ID")
    private String externalJobNumber;

    /**
     * 人员映射状态：1已匹配、2待确认、3已忽略。
     */
    @ApiModelProperty(value = "人员映射状态：1已匹配、2待确认、3已忽略", allowableValues = "1,2,3")
    private Integer mappingStatus;

    /**
     * 人员映射方式：1自动、2手动、3忽略。
     */
    @ApiModelProperty(value = "人员映射方式：1自动、2手动、3忽略", allowableValues = "1,2,3")
    private Integer mappingMethod;

    /**
     * 匹配的当前组织员工档案ID，未匹配或忽略时可为空。
     */
    @ApiModelProperty(value = "匹配的当前组织员工档案ID，未匹配或忽略时可为空")
    private Long employeeId;

    /**
     * 匹配员工的系统工号快照。
     */
    @ApiModelProperty(value = "匹配员工的系统工号快照")
    private String employeeNo;

    /**
     * 匹配员工的系统姓名快照。
     */
    @ApiModelProperty(value = "匹配员工的系统姓名快照")
    private String employeeName;

    /**
     * 匹配员工的任职状态快照，3表示已离职。
     */
    @ApiModelProperty(value = "匹配员工的任职状态快照，3表示已离职")
    private Integer employeeStatus;

    /**
     * 匹配员工是否已离职，由employeeStatus=3派生。
     */
    @ApiModelProperty(value = "匹配员工是否已离职，由employeeStatus=3派生")
    private Boolean systemEmployeeResigned;

    /**
     * 日期过滤后该人员仍参与映射的来源行数，单位：行。
     */
    @ApiModelProperty(value = "日期过滤后该人员仍参与映射的来源行数，单位：行")
    private Integer rowCount;
}
