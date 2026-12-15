package com.huake.erp.business.vo.req;

import com.huake.erp.crm.vo.req.StatisticCommonReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 销售业绩曲线图请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-29
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("销售业绩曲线图请求参数实体类")
public class BizSalesPerformanceGraphReqVo extends StatisticCommonReqVo {
    @Serial
    private static final long serialVersionUID = -2271118056959092884L;

    @ApiModelProperty("主年份")
    private String primaryYear;

    @ApiModelProperty("次要年份")
    private String minorYear;

    @ApiModelProperty("月份")
    private String month;

    @ApiModelProperty("时间过滤参数")
    private String timeParam;

}
