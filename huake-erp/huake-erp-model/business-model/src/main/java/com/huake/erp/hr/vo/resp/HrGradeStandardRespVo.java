package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.model.base.vo.PostIdName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 通用职级标准响应结果
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeStandardRespVo", description = "通用职级标准响应结果")
public class HrGradeStandardRespVo extends HrGradeStandard {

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
    private List<PostIdName> applicablePosts;

    @ApiModelProperty("更新人名称")
    private String updateName;
}
