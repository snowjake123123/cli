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
 * 行政考勤加班日期类型规则（工作日/休息日/节假日各一条）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_overtime_date_rule")
@ApiModel("行政考勤加班日期类型规则（工作日/休息日/节假日各一条）")
public class HrAttOvertimeDateRule implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("加班规则版本行ID（随版本行复制）")
    private Long ruleId;

    @ApiModelProperty("日期类型：1工作日 2休息日 3节假日")
    private Integer dateType;

    @ApiModelProperty("是否允许加班：0否 1是")
    private Integer allowFlag;

    @ApiModelProperty("加班时长计算方式：1按申请时长 2按打卡和申请时段交集 3按打卡时长")
    private Integer calcType;

    @ApiModelProperty("允许上班前时段：0否 1是，仅工作日")
    private Integer allowBeforeWorkFlag;

    @ApiModelProperty("允许班次内休息时段：0否 1是，仅工作日")
    private Integer allowRestSegmentFlag;

    @ApiModelProperty("允许下班后时段：0否 1是，仅工作日")
    private Integer allowAfterWorkFlag;

    @ApiModelProperty("上班前N分钟不计加班，0~240")
    private Integer beforeWorkIgnoreMinutes;

    @ApiModelProperty("下班后N分钟不计加班，0~240")
    private Integer afterWorkIgnoreMinutes;

    @ApiModelProperty("取整方式：1向下取整 2向上取整 3四舍五入")
    private Integer roundMode;

    @ApiModelProperty("加班时长单位：1天（按1天取整）3小时（按0.5小时取整）；新建未传默认3，修改未传保留原值")
    private Integer durationUnit;

    @ApiModelProperty("班次日时长（小时），1~24，步长 0.5，默认 8，天数折算统一取该值")
    private BigDecimal dayHours;

    @ApiModelProperty("最小加班时长限制：0不限制 1限制")
    private Integer minLimitFlag;

    @ApiModelProperty("上班前段最小值（小时），0.5~24，步长 0.5")
    private BigDecimal minBeforeWorkHours;

    @ApiModelProperty("班次内休息段最小值（小时），0.5~24，步长 0.5")
    private BigDecimal minRestHours;

    @ApiModelProperty("下班后段最小值（小时），0.5~24，步长 0.5")
    private BigDecimal minAfterWorkHours;

    @ApiModelProperty("单日总最小值（小时），0.5~24，步长 0.5")
    private BigDecimal minTotalHours;

    @ApiModelProperty("扣除休息时间：1不扣除 2固定休息时段")
    private Integer restDeductType;

    @ApiModelProperty("结算方式：1加班费 2转调休 3员工申请时选择 4仅记录")
    private Integer settleType;

    @ApiModelProperty("转调休目标假期类型ID（hr_att_leave_type.id）")
    private Long compLeaveTypeId;

    @ApiModelProperty("换算比例，1单位加班=X单位调休（天制按天，小时制按小时），0.10~5.00")
    private BigDecimal compRatio;


    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;
    @ApiModelProperty("修改人ID")
    private Long updateBy;

    @ApiModelProperty("修改时间")
    private Date updateTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
