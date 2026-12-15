package com.huake.erp.wms.internal.model;

import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.vo.resp.WmsOutboundProductVo;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * 出库单产品同次装配结果。
 *
 * <p>承载详情/产品列表链路一次装配中已加载的产品实体行，
 * 供后续溯源等阶段复用，避免同一请求内重复查询。</p>
 *
 * @author 杨海生
 * @since 2026-09-16
 */
@Getter
@RequiredArgsConstructor
public class OutboundProductAssembly {

    /**
     * 组装完成的出库产品展示列表。
     */
    private final List<WmsOutboundProductVo> products;

    /**
     * 出库单产品实体行（同一次查询加载，供溯源阶段复用）。
     */
    private final List<WmsOutboundDeliveryProduct> productRows;
}
