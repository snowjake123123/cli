package com.huake.erp.business.vo.resp.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 询价单产品历史价格VO
 *
 * @author xiaokang
 * @since 2026-01-10
 */
@Getter
@Setter
@ToString
@ApiModel("报价单历史价列表响应类")
public class InquiryProductHistoricalPriceVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -3164336163772814376L;

    @ApiModelProperty("分页数据")
    private Page<InquiryProductHistoricalPricePageVo> priceRespVoPage;

}
