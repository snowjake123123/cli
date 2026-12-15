package com.huake.erp.business.vo.resp.crm;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 成交客户分析表返回数据
 *
 * @author heyangyang
 * @since 2025-05-15
 */

@Getter
@Setter
@ApiModel(value = "CrmDealStatisticCountRespVo", description = "成交客户分析表返回数据")
public class CrmDealStatisticCountRespVo implements Serializable {


    @Serial
    private static final long serialVersionUID = 7340084284806414152L;

    @ApiModelProperty("列表数据")
    private List<CrmStatisticCountRespVo> statisticList;

    @ApiModelProperty("其他数据")
    private CrmStatisticCountRespVo otherData;

}
