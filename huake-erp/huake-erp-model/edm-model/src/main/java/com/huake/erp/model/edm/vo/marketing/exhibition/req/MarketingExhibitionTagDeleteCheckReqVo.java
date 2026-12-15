package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会标签删除检查入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会标签删除检查入参")
public class MarketingExhibitionTagDeleteCheckReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5396719608908967545L;

    @ApiModelProperty("标签ID集合")
    private List<Long> tagIds;
}
