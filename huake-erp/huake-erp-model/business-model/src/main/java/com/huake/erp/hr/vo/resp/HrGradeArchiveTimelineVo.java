package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 职级档案动态时间线条目
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeArchiveTimelineVo", description = "职级档案动态时间线条目")
public class HrGradeArchiveTimelineVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date changeDate;

    @ApiModelProperty("变更类型名称：入职/晋升/降级/平调")
    private String changeTypeName;

    @ApiModelProperty("变更类型：-1入职/1晋升/2降级/3平调")
    private Integer changeType;

    @ApiModelProperty("目标职级代码")
    private String targetLevelFullMark;

    @ApiModelProperty("目标职级名称")
    private String targetLevelName;

    @ApiModelProperty("通道类别：专业/管理/技术/合伙")
    private Integer channelCategory;

    @ApiModelProperty("经办人姓名")
    private String operatorName;

    @ApiModelProperty("顺序")
    private Integer sortOrder;
}
