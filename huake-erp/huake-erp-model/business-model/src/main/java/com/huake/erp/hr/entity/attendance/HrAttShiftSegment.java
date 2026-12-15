package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.typehandler.HrAttLocalTimeTypeHandler;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤班次时段（1~3 段，每段生成上班/下班两节点）。
 *
 * <p>随班次版本行复制：shift_id 指向 hr_att_shift.id（版本行主键）。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName(value = "hr_att_shift_segment", autoResultMap = true)
@ApiModel("行政考勤班次时段")
public class HrAttShiftSegment implements Serializable {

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

    @ApiModelProperty("时段序号，1~3，第1段为默认时段不可删除")
    private Integer segmentNo;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("上班时间（HH:mm），决定应上班时间")
    @TableField(typeHandler = HrAttLocalTimeTypeHandler.class)
    private Date onTime;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("下班时间（HH:mm），须晚于上班时间")
    @TableField(typeHandler = HrAttLocalTimeTypeHandler.class)
    private Date offTime;

    @ApiModelProperty("下班时间跨日：0否 1是，最多跨日一次")
    private Integer offNextDayFlag;

    @ApiModelProperty("上班需打卡：0否 1是")
    private Integer onPunchFlag;

    @ApiModelProperty("上班最早可提前打卡（分钟），0~360")
    private Integer onEarlyMinutes;

    @ApiModelProperty("上班晚于该分钟数记为迟到，0~240")
    private Integer onLateMinutes;

    @ApiModelProperty("上班晚于该分钟数关闭窗口并记缺卡，1~360")
    private Integer onAbsentMinutes;

    @ApiModelProperty("下班需打卡：0否 1是")
    private Integer offPunchFlag;

    @ApiModelProperty("下班最晚可延后打卡（分钟），0~600")
    private Integer offDelayMinutes;

    /**
     * 提前下班超过该分钟数记早退，0表示早于应下班时间即记；单位分钟，0~240。
     */
    @ApiModelProperty("提前下班超过该分钟数记早退，0~240，0表示早于应下班时间即记")
    private Integer offEarlyMinutes;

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
