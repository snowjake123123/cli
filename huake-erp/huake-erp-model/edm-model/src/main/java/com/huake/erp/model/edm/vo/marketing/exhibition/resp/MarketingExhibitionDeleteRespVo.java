package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会删除返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会删除返参")
public class MarketingExhibitionDeleteRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5479324880877565532L;

    @ApiModelProperty("成功标识")
    private Boolean successFlag;

    @ApiModelProperty("删除数量")
    private Integer deletedCount;

    @ApiModelProperty("失败明细")
    private List<MarketingExhibitionDeleteCheckItemRespVo> failedItems;
}
