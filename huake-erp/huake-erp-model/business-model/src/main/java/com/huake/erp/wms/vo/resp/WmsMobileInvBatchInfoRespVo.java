package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 手机端-库存余额批次信息页返回。
 *
 * @author 杨海生
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("手机端-库存余额批次信息页返回")
public class WmsMobileInvBatchInfoRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    /**
     * SKU 编码
     */
    @ApiModelProperty(value = "SKU 编码")
    private String skuPdCode;

    /**
     * 产品规格
     */
    @ApiModelProperty(value = "产品规格")
    private String specsCnName;

    /**
     * 批次卡片列表
     */
    @ApiModelProperty(value = "批次卡片列表")
    private List<WmsMobileInvBatchRespVo> batches;
}
