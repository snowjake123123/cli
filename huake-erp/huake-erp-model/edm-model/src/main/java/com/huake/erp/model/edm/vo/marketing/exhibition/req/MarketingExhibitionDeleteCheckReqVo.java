package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会删除检查入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会删除检查入参")
public class MarketingExhibitionDeleteCheckReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8359844208301210410L;

    @ApiModelProperty("展会ID集合")
    private List<Long> exhibitionIds;
}
