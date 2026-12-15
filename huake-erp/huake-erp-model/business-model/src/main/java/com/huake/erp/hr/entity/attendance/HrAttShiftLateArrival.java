package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * 行政考勤班次晚走次日晚到规则（0~5 条，A 最大者优先命中）。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName("hr_att_shift_late_arrival")
@ApiModel("行政考勤班次晚走次日晚到规则")
public class HrAttShiftLateArrival implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("班次版本行ID（hr_att_shift.id，随版本行复制）")
    @TableField(exist = false)
    private Long shiftId;

    /**
     * 所属不可变班次版本，唯一持久关联。
     */
    @ApiModelProperty("班次版本ID")
    private Long shiftVersionId;

    @ApiModelProperty("下班晚走A（小时），0.5~12，按0.5递增，同一A不重复")
    private BigDecimal lateStayHours;

    @ApiModelProperty("次日可晚到B（小时），0.5~8，按0.5递增")
    private BigDecimal nextDayLateHours;

    @ApiModelProperty("排序号")
    private Integer sortNo;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
