package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 补卡申请差异表。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_patch", excludeProperty = "deleteFlag")
@ApiModel("补卡申请")
public class HrAttPatch extends HrAttApplyBaseModel {

    @ApiModelProperty("申请ID")
    private Long applyId;
    @ApiModelProperty("目标业务日期")
    private Date targetDate;
    @ApiModelProperty("打卡节点ID，关联 hr_att_day_node.id")
    private Long nodeId;
    @ApiModelProperty("节点方向：1上班 2下班")
    private Integer nodeDirection;
    @ApiModelProperty("应打卡时间快照")
    private Date shouldTime;
    @ApiModelProperty("补卡时间")
    private Date patchTime;
    @ApiModelProperty("补卡类型")
    private Integer patchType;
    @ApiModelProperty("提交时当月剩余次数快照")
    private Integer remainTimes;
}
