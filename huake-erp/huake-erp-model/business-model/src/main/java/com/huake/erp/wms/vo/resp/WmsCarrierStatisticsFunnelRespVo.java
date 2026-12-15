package com.huake.erp.wms.vo.resp;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 承运商报表动态漏斗候选。
 *
 * @author lwk
 * @since 2026-11-03
 */
@Getter
@Setter
@ApiModel(value = "WmsCarrierStatisticsFunnelRespVo", description = "承运商报表动态漏斗候选")
public class WmsCarrierStatisticsFunnelRespVo {

    /**
     * 筛选值，ID 或枚举编码转为字符串，空值统一 -99。
     */
    @ApiModelProperty(value = "筛选值，ID 或枚举编码转为字符串，空值统一 -99")
    private String value;

    /**
     * 当前语言的筛选展示名。
     */
    @ApiModelProperty(value = "当前语言的筛选展示名")
    private String label;
}
