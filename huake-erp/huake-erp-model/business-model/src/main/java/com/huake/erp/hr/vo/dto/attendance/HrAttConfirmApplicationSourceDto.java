package com.huake.erp.hr.vo.dto.attendance;

import com.alibaba.fastjson2.annotation.JSONField;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 确认月份内已通过申请的冻结时长来源，仅供内部聚合。
 *
 * @author sunxk
 * @since 2026-11-11
 */
@Getter
@Setter
public class HrAttConfirmApplicationSourceDto {
    @JSONField(serialize = false)
    @ApiModelProperty("批量查询所属用户，仅内部归集，不参与既有事实哈希")
    private Long userId;

    @ApiModelProperty("申请单号，用于缺少逐日冻结依据时提示")
    private String billCode;
    @ApiModelProperty("申请类型：1缺逐日覆盖的跨日请假、2外出、4加班")
    private Integer applyType;
    @ApiModelProperty("提交时固化的开始时间")
    private Date startTime;
    @ApiModelProperty("提交时固化的结束时间，不含结束时刻")
    private Date endTime;
    @ApiModelProperty("申请冻结总分钟")
    private Integer durationMinutes;
    @ApiModelProperty("加班冻结有效分钟，历史未留存时为空")
    private Integer validMinutes;
    @ApiModelProperty("加班逐日结算快照，采用有效分钟，不采用调休入账分钟")
    private String settlementSnapshot;
}
