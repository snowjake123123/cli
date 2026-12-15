package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrGradeLevel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

/**
 * 职级详情返回数据
 *
 * @author lwk
 * @since 2026-06-05
 */
@Getter
@Setter
@ApiModel(value = "HrGradeLevelDetailRespVo", description = "职级详情返回数据")
public class HrGradeLevelDetailRespVo extends HrGradeLevel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("适用岗位列表")
    private List<HrGradeLevelPostRespVo> posts;

    @ApiModelProperty("所属通道名称")
    private String channelName;

    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer channelEnable;

    @ApiModelProperty("通道类别 1-专业类2-管理类3-技术类4-合伙类")
    private Integer channelCategory;
}
