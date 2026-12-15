package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 我的展会服务商删除入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("我的展会服务商删除入参")
public class MarketingExhibitionMineProviderDeleteReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -242287921853505218L;

    @ApiModelProperty("服务商维护记录ID集合")
    private List<Long> providerRelIds;
}
