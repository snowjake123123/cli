package com.huake.erp.co.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 会议列表查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("会议列表查询参数实体类")
public class CoConferenceReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -8382939849094549070L;

    @ApiModelProperty("0 我的会议， 1 团队会议")
    private Integer tab;

    @ApiModelProperty("0 全部会议， 1 我主持的，2 我参与的， 3我创建的， 4 未开始的， 5进行中的， 6 已结束的， 7 已取消的")
    private Integer category;

    @ApiModelProperty("会议状态 CoConferenceStatusEnum")
    private List<Integer> statuses;

    @ApiModelProperty("会议类型")
    private List<Long> conferenceType;

    private Boolean conferenceTypeContainsNegativeOne;

    @ApiModelProperty("会议等级")
    private List<Integer> conferenceLevel;

    @ApiModelProperty("会议id集合")
    private List<Long> ids;

    @ApiModelProperty("主持人")
    private List<Long> userIds;

    private Boolean includeNullModerator;

    @ApiModelProperty("参会人员")
    private List<Long> confereeIds;

    @ApiModelProperty("参会部门")
    private List<Long> deptIds;

    @ApiModelProperty("创建人")
    private List<Long> creatorIds;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("时间筛选类型： 0 创建时间，1 预约开始时间，2 预约结束时间")
    private Integer timeType;

    @ApiModelProperty("预约时间排序标识 desc|asc")
    private String appointmentTimeSort;

    @ApiModelProperty("创建时间排序标识 desc|asc")
    private String createTimeSort;

    @ApiModelProperty(value = "会议id集合", hidden = true)
    private List<Long> conferenceIds;

    @ApiModelProperty(value = "排除的会议id集合", hidden = true)
    private List<Long> excludeConferenceIds;

    @ApiModelProperty(value = "获取未关联会议时使用", hidden = true)
    private String relationKeyWord;

}
