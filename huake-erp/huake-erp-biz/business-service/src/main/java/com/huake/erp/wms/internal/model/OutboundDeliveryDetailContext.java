package com.huake.erp.wms.internal.model;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliveryVo;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 出库单详情及其 WMS 执行展示上下文。
 *
 * @author kimi0614
 * @since 2026-08-18
 */
@Getter
@RequiredArgsConstructor
public class OutboundDeliveryDetailContext {

    /**
     * ERP 出库单详情查询结果。
     */
    private final BaseResult<WmsOutboundDeliveryVo> detailResult;

    /**
     * 同次详情组装取得的 WMS 执行事实展示结果。
     */
    private final OutboundExecutionDisplayResult executionDisplay;
}
