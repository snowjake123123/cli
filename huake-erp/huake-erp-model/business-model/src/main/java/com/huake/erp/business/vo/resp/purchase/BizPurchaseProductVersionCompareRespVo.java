package com.huake.erp.business.vo.resp.purchase;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * 采购订单版本对比-产品分页响应实体类
 *
 * @author 杨海生
 * @since 2026-02-27
 */
@Getter
@Setter
@ApiModel("采购订单版本对比-产品分页响应实体类")
public class BizPurchaseProductVersionCompareRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("基准版本产品分页列表")
    private Page<BizPurchaseOrderProduct> baseProducts;

    @ApiModelProperty("目标版本产品分页列表")
    private Page<BizPurchaseOrderProduct> targetProducts;

    @ApiModelProperty("基准版本产品差异字段Map，key为产品ID，value为差异字段Map")
    private Map<Long, Map<String, Boolean>> baseDiffFields;

    @ApiModelProperty("目标版本产品差异字段Map，key为产品ID，value为差异字段Map")
    private Map<Long, Map<String, Boolean>> targetDiffFields;
}
