package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 客户来源统计表
 *
 * @author heyangyang
 * @since 2024-06-20
 */
@Getter
@Setter
public class CrmSourceStatisticRespVo {

    /**
     * 渠道名称
     */
    @ApiModelProperty(value = "渠道名称")
    private List<CustomerStatisticBaseRespVo> sourceChannelList;

    /**
     * 区域名称
     */
    @ApiModelProperty(value = "区域名称")
    private List<CustomerStatisticBaseRespVo> regionList;

    /**
     * 国家名称
     */
    @ApiModelProperty(value = "国家名称")
    private List<CustomerStatisticBaseRespVo> countryList;

    /**
     * 来源类别
     */
    @ApiModelProperty(value = "来源类别")
    private List<CustomerStatisticBaseRespVo> sourceTypeList;

    /**
     * 来源方式
     */
    @ApiModelProperty(value = "来源方式")
    private List<CustomerStatisticBaseRespVo> sourceModeList;

}
