package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.PerfIndicatorAppraisalCriteria;
import com.huake.erp.hr.entity.PerfIndicatorAppraisalLabel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 考核规则详情返回数据
 *
 * @author heyangyang
 * @since 2024-07-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(description = "考核规则详情返回数据", value = "PerfIndicatorBaseInfoDetailRespVo")
public class PerfIndicatorBaseInfoDetailRespVo extends PerfIndicatorBaseInfoPageRespVo implements Serializable {

    @ApiModelProperty("考核标准信息")
    private List<PerfIndicatorAppraisalCriteria> perfIndicatorAppraisalCriteriaList;

    @ApiModelProperty("标签")
    private List<PerfIndicatorAppraisalLabel> perfIndicatorAppraisalLabels;

}
