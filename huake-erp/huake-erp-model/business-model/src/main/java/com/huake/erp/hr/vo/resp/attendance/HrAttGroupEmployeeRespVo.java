package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤组需要打卡或无需打卡范围中的有效员工信息。
 *
 * @author lwk
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel("考勤组范围员工响应")
public class HrAttGroupEmployeeRespVo {

    /**
     * 员工档案主键，不是用户ID。
     */
    @ApiModelProperty("员工档案ID")
    private Long id;

    /**
     * 员工当前关联的有效用户ID。
     */
    @ApiModelProperty("关联用户ID")
    private Long userId;

    /**
     * 员工档案编码。
     */
    @ApiModelProperty("员工编码")
    private String employeeCode;

    /**
     * 员工档案中的工号。
     */
    @ApiModelProperty("员工工号")
    private String employeeJobNumber;

    /**
     * 员工档案中的当前姓名。
     */
    @ApiModelProperty("员工姓名")
    private String employeeName;

    /**
     * 当前任职状态：1试用期，2已转正，4退休，5待岗或停工。
     */
    @ApiModelProperty("员工状态：1试用期 2已转正 4退休 5待岗或停工")
    private Integer employeeStatus;

    /**
     * 当前任职信息的入职日期，按GMT+8输出yyyy-MM-dd。
     */
    @ApiModelProperty("入职日期，格式yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    /**
     * 员工类型：1全职，2兼职，3实习，4劳务派遣，5外包，6退休返聘，8顾问，9其他。
     */
    @ApiModelProperty("员工类型：1全职 2兼职 3实习 4劳务派遣 5外包 6退休返聘 8顾问 9其他")
    private Integer employeeType;
}
