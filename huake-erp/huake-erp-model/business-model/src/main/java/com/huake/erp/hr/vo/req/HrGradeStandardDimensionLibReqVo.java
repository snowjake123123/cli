package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 关键维度库请求参数
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeStandardDimensionLibReqVo", description = "关键维度库请求参数")
public class HrGradeStandardDimensionLibReqVo extends PageVO {

    @ApiModelProperty(value = "维度名称")
    private String dimensionName;

    @ApiModelProperty(value = "维度分类")
    private Long dimensionCategory;

    @ApiModelProperty(value = "状态")
    private List<Integer> enables;

    @ApiModelProperty(value = "创建人漏斗过滤")
    private List<Long> funnelCreateBys;
}
