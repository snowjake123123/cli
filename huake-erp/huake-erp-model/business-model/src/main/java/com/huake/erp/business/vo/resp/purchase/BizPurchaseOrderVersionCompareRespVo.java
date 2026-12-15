package com.huake.erp.business.vo.resp.purchase;

import com.huake.erp.business.vo.resp.BizPurchaseOrderRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * 采购订单版本对比响应实体类
 *
 * @author 杨海生
 * @since 2026-02-27
 */
@Getter
@Setter
@ApiModel("采购订单版本对比响应实体类")
public class BizPurchaseOrderVersionCompareRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("基准版本详情（不含产品信息）")
    private BizPurchaseOrderRespVo baseVersion;

    @ApiModelProperty("目标版本详情（不含产品信息）")
    private BizPurchaseOrderRespVo targetVersion;

    @ApiModelProperty("差异字段Map，结构为 {section: {fieldName: true}} 或 {section: {index: {fieldName: true}}}")
    private Map<String, Object> diffFields;
}
