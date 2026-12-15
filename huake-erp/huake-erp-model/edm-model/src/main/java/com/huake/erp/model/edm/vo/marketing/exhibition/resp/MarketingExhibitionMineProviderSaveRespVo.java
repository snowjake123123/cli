package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 我的展会服务商保存返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("我的展会服务商保存返参")
public class MarketingExhibitionMineProviderSaveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6661617275052176369L;

    @ApiModelProperty("服务商维护记录ID")
    private Long providerRelId;
}
