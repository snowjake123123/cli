package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 我的展会移出返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("我的展会移出返参")
public class MarketingExhibitionMineRemoveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2446414470578363710L;

    @ApiModelProperty("移出数量")
    private Integer removedCount;
}
