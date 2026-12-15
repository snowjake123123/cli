package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 销售业绩曲线图响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-27
 */
@Getter
@Setter
@ToString
@ApiModel("销售业绩曲线图响应实体类")
public class BizSalesPerformanceGraphRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -302567532574810822L;

    @ApiModelProperty("主年份客户资产价值")
    private List<BizCrmAssetVal> primaryCrmAssetVal;

    @ApiModelProperty("次要年份客户资产价值")
    private List<BizCrmAssetVal> minorCrmAssetVal;

    @ApiModelProperty("主年份客户资产价值")
    private List<BizReceivedPerformance> primaryReceivedPerformances;

    @ApiModelProperty("次要年份客户资产价值")
    private List<BizReceivedPerformance> minorReceivedPerformances;

    @ApiModelProperty("主年份资产增值率")
    private Map<Integer, String> primaryAddedRateMap;

    @ApiModelProperty("次要年份资产增值率")
    private Map<Integer, String> minorAddedRateMap;


}
