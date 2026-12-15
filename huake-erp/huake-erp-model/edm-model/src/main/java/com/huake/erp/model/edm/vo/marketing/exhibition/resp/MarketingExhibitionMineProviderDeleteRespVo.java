package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 我的展会服务商删除返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("我的展会服务商删除返参")
public class MarketingExhibitionMineProviderDeleteRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5389987794333125640L;

    @ApiModelProperty("删除数量")
    private Integer deletedCount;
}
