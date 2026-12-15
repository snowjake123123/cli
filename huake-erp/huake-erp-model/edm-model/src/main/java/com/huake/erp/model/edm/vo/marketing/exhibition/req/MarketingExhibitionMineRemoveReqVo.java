package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 我的展会移出入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("我的展会移出入参")
public class MarketingExhibitionMineRemoveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5804913655583452910L;

    @ApiModelProperty("展会ID集合")
    private List<Long> exhibitionIds;
}
