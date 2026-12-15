package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 本人指定日逐单申请，类名保留兼容，不再按申请类型或假期类型聚合。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("本人指定日逐单申请")
public class HrAttMyApplicationGroupRespVo {
    /**
     * 内部来源，用于恢复钉钉历史时间，不增加接口字段。
     */
    @JsonIgnore
    private Integer source;

    /**
     * 当前申请单ID，用于跳转单据详情。
     */
    @ApiModelProperty("申请单ID，用于跳转单据详情")
    private Long applyId;

    /**
     * 申请类型：1请假 2外出 3出差 4加班。
     */
    @ApiModelProperty("申请类型：1请假 2外出 3出差 4加班")
    private Integer applyType;

    /**
     * 请假类型ID，其他申请类型为空。
     */
    @ApiModelProperty("请假类型ID，其他申请类型为空")
    private Long leaveTypeId;

    /**
     * 假期类型名称快照。
     */
    @ApiModelProperty("假期类型名称快照")
    private String leaveTypeName;

    /**
     * 当前申请整单时长展示快照，例如1天、0.5天、3小时；缺少快照时为空。
     */
    @ApiModelProperty("申请整单时长展示快照，例如1天、0.5天、3小时；缺少快照时为空")
    private String durationText;

    /**
     * 当前申请原始开始时间，上海时区，不裁剪到选中业务日。
     */
    @ApiModelProperty("申请原始开始时间，上海时区yyyy-MM-dd HH:mm")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date startTime;

    /**
     * 当前申请原始结束时间，上海时区，不裁剪到选中业务日。
     */
    @ApiModelProperty("申请原始结束时间，上海时区yyyy-MM-dd HH:mm")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date endTime;
}
