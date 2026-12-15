package com.huake.erp.business.vo.req;

import com.huake.erp.crm.vo.req.StatisticCommonReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 销售订单类型分析报表入参
 *
 * @author jiangzc
 * @since 2023-12-20
 **/
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizSaleTypeReportStatisticReqVo", description = "销售类型客户类型报表入参")
@Data
public class BizSaleTypeReportStatisticReqVo extends StatisticCommonReqVo {


    @ApiModelProperty(value = "制单人id")
    private List<Long> createUserIds;


    @ApiModelProperty(value = "单据类型")
    private List<Integer> orderTypes;
}
