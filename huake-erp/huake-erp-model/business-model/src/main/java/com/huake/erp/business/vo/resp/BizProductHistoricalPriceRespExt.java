package com.huake.erp.business.vo.resp;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-11-05
 */
@Getter
@Setter
@ToString
@ApiModel("报价单历史价列表响应类")
public class BizProductHistoricalPriceRespExt implements Serializable {
    @Serial
    private static final long serialVersionUID = -3164336163772814376L;

    @ApiModelProperty("列表数据")
    private Page<BizProductHistoricalPriceRespVo> priceRespVoPage;

    @ApiModelProperty("产品平均数量")
    private String pdAverageQuantity;

    @ApiModelProperty("产品平均单价")
    private String pdAverageUnitPrice;

}
