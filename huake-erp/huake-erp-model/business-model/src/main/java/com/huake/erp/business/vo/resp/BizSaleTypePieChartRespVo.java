package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-12-20
 */

@Setter
@Getter
@ToString
@ApiModel("销售类型饼图反参")
public class BizSaleTypePieChartRespVo implements Serializable {


    @ApiModelProperty("销售类型排行榜")
    private List<BizSaleTypePieChartVo> showList;

    @ApiModelProperty("其他类型")
    private BizSaleTypePieChartVo other;

}
