package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 补卡剩余次数查询结果。
 *
 * @author sunxk
 * @since 2026-10-08
 */
@Getter
@Setter
@ApiModel("补卡剩余次数查询结果")
public class HrAttPatchRemainTimesRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("允许补卡：0否 1是")
    private Integer patchAllowFlag;

    @ApiModelProperty("限制补卡次数：0否 1是")
    private Integer patchTimesLimitFlag;

    @ApiModelProperty("剩余补卡次数；未开启次数限制时返回-1，开启时下限为0")
    private Integer remainTimes;

    @ApiModelProperty("每人每自然月补卡次数上限")
    private Integer patchTimesPerMonth;

    @ApiModelProperty("当月已占用次数（审批中+已生效）")
    private Integer monthUsed;

    @ApiModelProperty("目标业务日考勤组是否限制补卡日期：0否 1是；不影响迟到早退时长及次数限制")
    private Integer patchDayLimitFlag;

    @ApiModelProperty("目标业务日考勤组允许申请过去N天内的补卡；仅patchDayLimitFlag=1时生效，0表示仅当天")
    private Integer patchLimitDays;

    @ApiModelProperty("可补类型，逗号分隔：1缺卡 2迟到 3早退 4正常")
    private String patchType;

    /**
     * 目标业务日额度与节点资格共同采用的考勤组版本ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;
}
