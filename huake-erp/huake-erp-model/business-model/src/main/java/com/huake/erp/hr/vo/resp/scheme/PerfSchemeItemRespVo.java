package com.huake.erp.hr.vo.resp.scheme;

import com.huake.erp.hr.entity.PerfIndicatorAppraisalCriteria;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 考核项目下拉
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-08
 */
@Getter
@Setter
@ToString
@ApiModel("考核项目下拉")
public class PerfSchemeItemRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8124861480004964574L;

    @ApiModelProperty("所选考核项目id")
    private Long id;

    @ApiModelProperty("指标编号")
    private String code;

    @ApiModelProperty("所选考核项目")
    private String itemName;

    @ApiModelProperty("指标分类")
    private String categoryName;

    @ApiModelProperty("考核细则")
    private String byLaw;

    @ApiModelProperty("考核类型;1：岗位考核，2：部门考核")
    private Integer type;

    @ApiModelProperty("考核周期;1：月度，2：季度，3：年度")
    private Integer appraisalCycle;

    @ApiModelProperty("指标性质;1：定性指标，2：定量指标")
    private Integer property;

    @ApiModelProperty("考核权重/分值")
    private String weightOrScore;

    @ApiModelProperty("评估说明")
    private String appraisalNotes;

    @ApiModelProperty("评估标准")
    private List<PerfIndicatorAppraisalCriteria> description;

}
