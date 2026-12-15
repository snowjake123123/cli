package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 行政考勤加班额度规则（同一周期最多一条，最多三条：日/周/月）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_overtime_quota")
@ApiModel("行政考勤加班额度规则（同一周期最多一条，最多三条：日/周/月）")
public class HrAttOvertimeQuota implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("加班规则版本行ID（随版本行复制）")
    private Long ruleId;

    @ApiModelProperty("适用日期类型，逗号分隔：[1工作日 2休息日 3节假日]")
    private String dateType;

    @ApiModelProperty("累计加班时长周期：1每日 2每周 3每月")
    private Integer period;

    @ApiModelProperty("上限（小时），0.5~240，步长 0.5")
    private BigDecimal limitHours;

    @ApiModelProperty("超额处理：1时长不计入加班 2员工不可申请加班 3管理员收到提示")
    private Integer overHandle;


    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
