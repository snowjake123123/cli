package com.huake.erp.co.vo.req.task;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 任务分页参数
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoTaskManagePageReqVo", description = "任务管理请求对象")
public class CoTaskManagePageReqVo extends PageVO implements Serializable {

    @ApiModelProperty("任务分类 0：全部 1：我负责的 2我参与的 3我创建的 4抄送我的 5待处理的 " +
            "6进行中的 7已完成的 8已暂停的 9已关闭的")
    private Integer category;

    @ApiModelProperty("任务标签漏斗")
    private List<String> taskTags;

    @ApiModelProperty("模板启用禁用漏斗，0启用 1禁用")
    private List<Integer> enables;

    @ApiModelProperty("等级漏斗")
    private List<Integer> taskLevels;

    @ApiModelProperty("优先级漏斗")
    private List<Long> priorityLevelIds;

    @ApiModelProperty("状态漏斗，5待处理的 6进行中的 7已完成的 8已暂停的 9已关闭的")
    private List<Integer> states;

    @ApiModelProperty("类型漏斗，0标准 1常规")
    private List<Integer> types;

    @ApiModelProperty("负责人漏斗")
    private List<String> mainIds;

    @ApiModelProperty(value = "负责人漏斗", hidden = true)
    private List<Long> mains;

    @ApiModelProperty("参与人漏斗")
    private List<String> joinIds;

    @ApiModelProperty("抄送人漏斗")
    private List<String> remindIds;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("时间类型 0创建时间，1计划开始时间，2计划结束时间，3期望完成时间，4实际开始时间，5实际开始时间")
    private Integer dateType;

    @ApiModelProperty(value = "当前登录人", hidden = true)
    private Long currentUserId;

    @ApiModelProperty(value = "当前任务id")
    private Long taskId;

    /**
     * 任务id
     */
    @ApiModelProperty("任务id")
    private List<Long> taskIds;

    /**
     * 排除的任务id
     */
    @ApiModelProperty("排除的任务id")
    private List<Long> excludeTaskIds;

    /**
     * 查询空的人类型，如参与人或抄送人
     * 0 时参与人   1是抄送人
     */
    @ApiModelProperty(value = "查询空的人类型", hidden = true)
    private Integer personType;

    public void setJoinIds(List<String> joinIds) {
        this.joinIds = joinIds.stream()
                .map(joinId -> CommonConstants.EMPTY_NAME.equals(joinId) ? CommonConstants.EMPTY_ID_STR : joinId)
                .collect(Collectors.toList());
    }

    public void setRemindIds(List<String> remindIds) {
        this.remindIds = remindIds.stream()
                .map(remindId -> CommonConstants.EMPTY_NAME.equals(remindId) ? CommonConstants.EMPTY_ID_STR : remindId)
                .collect(Collectors.toList());
    }

    public void setTaskTags(List<String> taskTags) {
        this.taskTags = taskTags.stream()
                .map(taskTag -> CommonConstants.EMPTY_NAME.equals(taskTag) ? CommonConstants.EMPTY_ID_STR : taskTag)
                .collect(Collectors.toList());
    }
}
