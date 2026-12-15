package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.hr.entity.HrGradeStandardDimension;
import com.huake.erp.hr.entity.HrGradeStandardItem;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 通用职级标准详情响应结果
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeStandardDetailRespVo", description = "通用职级标准详情响应结果")
public class HrGradeStandardDetailRespVo extends HrGradeStandard {

    @ApiModelProperty("职级代码")
    private String levelFullMark;

    @ApiModelProperty("职级名称")
    private String levelName;

    @ApiModelProperty("职级层级")
    private Integer levelRank;

    @ApiModelProperty("职级启用状态：0-启用，1-禁用")
    private Integer levelEnable;

    @ApiModelProperty("所属通道名称")
    private String channelName;

    @ApiModelProperty("适用岗位列表")
    private List<HrGradeLevelPostRespVo> applicablePosts;

    @ApiModelProperty("入围标准项列表")
    private List<HrGradeStandardItem> standardItems;

    @ApiModelProperty("关键维度列表")
    private List<HrGradeStandardDimension> standardDimensions;

    @ApiModelProperty("更新人名称")
    private String updateName;
}
