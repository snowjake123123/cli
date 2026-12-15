package com.huake.erp.co.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 查询未关联任务、会议请求对象
 *
 * @author lwk
 * @date 2025/02/26
 */
@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(description = "协同办公关系分页请求参数")
public class CoRelationReqVo extends PageVO {
    /**
     * 当前对象主id
     */
    @ApiModelProperty("当前对象主id")
    private Long objectId;
    /**
     * 当前对象id类型(1:会议 2:计划 3:任务 4:目标)
     */
    @ApiModelProperty("当前对象id类型(1:会议 2:计划 3:任务 4:复审)")
    private Integer objectType;

    /**
     * 关联id类型(1:会议 2:计划 3:任务)
     */
    @ApiModelProperty("关联id类型(1:会议 2:计划 3:任务 4:复审)")
    private Integer relationType;

    @ApiModelProperty("状态漏斗")
    private List<Integer> states;

    @ApiModelProperty("优先级漏斗")
    private List<Long> priorityLevelIds;

    @ApiModelProperty("负责人漏斗")
    private List<Long> mainIds;

    @ApiModelProperty("会议类型")
    private List<Long> conferenceType;
}
