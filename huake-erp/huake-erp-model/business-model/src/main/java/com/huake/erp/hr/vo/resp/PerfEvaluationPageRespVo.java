package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.PerfEvaluation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 分页返回评估人信息
 *
 * @author heyangyang
 * @since 2024-08-21
 */
@ToString(callSuper = true)
@Getter
@Setter
@ApiModel(description = "分页返回评估人信息", value = "PerfEvaluationPageRespVo")
public class PerfEvaluationPageRespVo extends PerfEvaluation {

    @ApiModelProperty(value = "被考核人名称")
    private String assessorName;

    @ApiModelProperty(value = "评估人名称")
    private String appraiserName;

    @ApiModelProperty("考核主体")
    private String name;

    @ApiModelProperty("考核周期")
    private String cycleTimeStr;

    @ApiModelProperty("是否增减分项")
    private Boolean subitem = false;

}
