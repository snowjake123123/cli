package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 我的展会服务商详情入参。
 *
 * @author 杨海生
 * @since 2026-07-10
 */
@Data
@ApiModel("我的展会服务商详情入参")
public class MarketingExhibitionMineProviderDetailReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3949672262629046352L;

    @ApiModelProperty("服务商维护记录ID")
    private Long providerRelId;
}
