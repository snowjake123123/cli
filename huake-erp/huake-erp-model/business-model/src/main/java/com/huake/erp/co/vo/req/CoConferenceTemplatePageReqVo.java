package com.huake.erp.co.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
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

/**
 * 会议模板分页请求对象
 *
 * @author lw
 * @date 2024/10/30
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoConferenceTemplatePageReqVo", description = "会议模板分页请求对象")
public class CoConferenceTemplatePageReqVo extends PageVO implements Serializable {

    @ApiModelProperty("模板分类 0：全部 1：常用")
    private Integer category;

    @ApiModelProperty("模板id列表")
    private List<Long> templateIds;

    @ApiModelProperty("模板启用禁用漏斗，0启用 1禁用")
    private List<Integer> enables;

    @ApiModelProperty("周期漏斗")
    private List<Long> autos;

    @ApiModelProperty("等级漏斗")
    private List<Integer> conferenceLevels;

    @ApiModelProperty("会议类型")
    private List<Long> conferenceType;

    @ApiModelProperty("主持人漏斗")
    private List<Long> moderatorIds;

    @ApiModelProperty("参会人员漏斗")
    private List<Long> confereeIds;

    @ApiModelProperty("参会部门漏斗")
    private List<Long> confereeDeptIds;

    @ApiModelProperty("创建人")
    private List<Long> creatorIds;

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

    @ApiModelProperty(value = "常用模板统计时间", hidden = true)
    private Date commonTemplateDate;

    @ApiModelProperty(value = "当前用户可见范围id", hidden = true)
    private List<Long> visibleIds;

}
