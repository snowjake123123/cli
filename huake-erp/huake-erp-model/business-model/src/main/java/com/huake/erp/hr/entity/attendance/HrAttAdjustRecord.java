package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 管理员调整考勤记录的审计记录。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName("hr_att_adjust_record")
@ApiModel("考勤调整审计记录")
public class HrAttAdjustRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;
    @ApiModelProperty("考勤调整单号")
    private String adjustCode;
    @ApiModelProperty("员工档案ID")
    private Long employeeId;
    @ApiModelProperty("员工工号快照")
    private String employeeNo;
    @ApiModelProperty("员工姓名快照")
    private String employeeName;
    @ApiModelProperty("部门ID快照")
    private Long deptId;
    @ApiModelProperty("部门名称快照")
    private String deptName;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("考勤业务日期")
    private Date attendanceDate;
    @ApiModelProperty("调整目标类型：1日结果 2打卡事件 3假勤业务 4考勤节点")
    private Integer targetType;
    @ApiModelProperty("被调整的目标记录ID")
    private Long targetId;
    @ApiModelProperty("调整类型：1新增 2更新")
    private Integer adjustType;
    @ApiModelProperty("调整前数据JSON快照")
    private String beforeJson;
    @ApiModelProperty("调整后数据JSON快照")
    private String afterJson;
    @ApiModelProperty("调整原因")
    private String reason;
    @ApiModelProperty("操作人ID")
    private Long operatorId;
    @ApiModelProperty("操作人姓名快照")
    private String operatorName;
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;
    @ApiModelProperty("组织ID")
    private Long orgId;
    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
