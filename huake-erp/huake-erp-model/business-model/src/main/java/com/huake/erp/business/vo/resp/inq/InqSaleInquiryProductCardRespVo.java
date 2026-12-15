package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 卡片漏斗数据获取
 *
 * @author heyangyang
 * @since 2026-01-12
 */

@Getter
@Setter
public class InqSaleInquiryProductCardRespVo implements Serializable {

    @ApiModelProperty(value = "查询数据查找 0 全部 1. 未询价 2.待报价 3.已报价 4.有推荐")
    private Integer cartType;

    @ApiModelProperty(value = "数量")
    private Long number;

}
