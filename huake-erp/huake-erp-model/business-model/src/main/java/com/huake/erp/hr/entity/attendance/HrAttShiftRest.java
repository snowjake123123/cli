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
 * 行政考勤班次休息时段（0~3 段，不生成打卡节点，须完整包含在单个上班时段内）。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName(value = "hr_att_shift_rest", autoResultMap = true)
@ApiModel("行政考勤班次休息时段")
public class HrAttShiftRest implements Serializable {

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

    @ApiModelProperty("休息时段序号，1~3")
    private Integer restNo;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息开始时间（HH:mm）")
    @TableField(typeHandler = HrAttLocalTimeTypeHandler.class)
    private Date startTime;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息结束时间（HH:mm）")
    @TableField(typeHandler = HrAttLocalTimeTypeHandler.class)
    private Date endTime;

    @ApiModelProperty("休息结束跨日：0否 1是")
    private Integer endNextDayFlag;

    @ApiModelProperty("计入工作时长：0否（从工作时长扣除） 1是（仅提示不扣时长）")
    private Integer countWorkFlag;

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
