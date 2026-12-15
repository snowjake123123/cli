package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.typehandler.HrAttBusinessDateTypeHandler;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 行政考勤组特殊日期，用于覆盖工作周的日期类型（调休、额外打卡日等）。
 *
 * <p>可选未来日期，考勤组内唯一。跟随主表最新版本。
 * 表含 delete_flag 等公共字段，继承 {@link BaseModel}，org_id 自声明。</p>
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@TableName(value = "hr_att_group_special_date", autoResultMap = true)
@ApiModel("行政考勤组特殊日期")
public class HrAttGroupSpecialDate extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("考勤组ID（hr_att_group.id）")
    @TableField(exist = false)
    private Long groupId;

    /**
     * 所属不可变组版本，不冗余稳定组ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    @ApiModelProperty("特殊日期，考勤组内唯一")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(typeHandler = HrAttBusinessDateTypeHandler.class)
    private Date specialDate;

    @ApiModelProperty("特殊日期类型：1其他打卡日期 2无需打卡日期")
    private Integer dateType;

    @ApiModelProperty("引用班次ID（hr_att_shift.id），其他打卡日期必填，无需打卡日期为空")
    @TableField(exist = false)
    private Long shiftId;

    /**
     * 明确引用的不可变班次版本。
     */
    @ApiModelProperty("班次版本ID")
    private Long shiftVersionId;

    @ApiModelProperty("原因，选填1~100字")
    private String reason;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;
}
