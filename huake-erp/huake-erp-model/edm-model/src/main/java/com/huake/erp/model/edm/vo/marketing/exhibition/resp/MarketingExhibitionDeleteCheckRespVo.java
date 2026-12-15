package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会删除检查返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会删除检查返参")
public class MarketingExhibitionDeleteCheckRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2103014370792965564L;

    @ApiModelProperty("是否允许删除")
    private Boolean allowDelete;

    @ApiModelProperty("检查结果明细")
    private List<MarketingExhibitionDeleteCheckItemRespVo> items;
}
