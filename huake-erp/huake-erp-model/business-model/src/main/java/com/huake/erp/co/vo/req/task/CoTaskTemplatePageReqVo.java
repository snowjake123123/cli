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
 * 任务模板分页请求对象
 *
 * @author lw
 * @date 2024/10/30
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoTaskTemplatePageReqVo", description = "任务模板分页请求对象")
public class CoTaskTemplatePageReqVo extends PageVO implements Serializable {

    @ApiModelProperty("模板分类 0：全部 1：常用")
    private Integer category;

    @ApiModelProperty("任务模板id集合")
    private List<Long> taskTemplateIds;

    @ApiModelProperty("任务标签漏斗")
    private List<String> taskTags;

    @ApiModelProperty("模板启用禁用漏斗，0启用 1禁用")
    private List<Integer> enables;

    @ApiModelProperty("等级漏斗")
    private List<Integer> taskLevels;

    @ApiModelProperty("优先级漏斗")
    private List<Long> priorityLevelIds;

    @ApiModelProperty("类型漏斗，0标准 1常规")
    private List<Integer> taskTypes;

    @ApiModelProperty("负责人类型漏斗 0：员工 1：岗位 2：部门")
    private Integer mainType;

    @ApiModelProperty(value = "人员类型", hidden = true)
    private List<Integer> types;

    @ApiModelProperty("负责人漏斗")
    private List<String> mainIds;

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

    @ApiModelProperty("时间类型 0创建时间，1最近下发时间，2下次下发时间")
    private Integer dateType;

    @ApiModelProperty(value = "当前登录人", hidden = true)
    private Long currentUserId;

    @ApiModelProperty(value = "常用模板统计时间）", hidden = true)
    private Date commonTemplateDate;

    /**
     * 查询空的人类型，如参与人或抄送人
     * 0 时参与人   1是抄送人
     */
    @ApiModelProperty(value = "查询空的人类型", hidden = true)
    private Integer personType;

    public void setMainIds(List<String> mainIds) {
        this.mainIds = mainIds.stream()
                .map(mainId -> CommonConstants.EMPTY_NAME.equals(mainId) ? CommonConstants.EMPTY_ID_STR : mainId)
                .collect(Collectors.toList());
    }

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
        this.taskTags = taskTags.stream().map(tag -> CommonConstants.EMPTY_NAME.equals(tag) ? CommonConstants.EMPTY_ID_STR : tag)
                .collect(Collectors.toList());
    }
}
