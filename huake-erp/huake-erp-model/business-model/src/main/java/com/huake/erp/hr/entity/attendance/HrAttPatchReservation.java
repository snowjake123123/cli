package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 补卡节点有效占位。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_patch_reservation", excludeProperty = "deleteFlag")
@ApiModel("补卡节点有效占位")
public class HrAttPatchReservation extends HrAttApplyBaseModel {

    @ApiModelProperty("申请ID")
    private Long applyId;

    @ApiModelProperty("组织用户ID")
    private Long userId;

    @ApiModelProperty("目标日期")
    private Date targetDate;

    @ApiModelProperty("打卡节点ID，关联 hr_att_day_node.id")
    private Long nodeId;

    @ApiModelProperty("占位状态：1审批中 2已生效 3已释放")
    private Integer reservationStatus;

    @TableField(exist = false)
    @ApiModelProperty("有效占位生成列，释放后为NULL")
    private Integer activeFlag;

    @ApiModelProperty("释放时间")
    private Date releaseTime;
}
