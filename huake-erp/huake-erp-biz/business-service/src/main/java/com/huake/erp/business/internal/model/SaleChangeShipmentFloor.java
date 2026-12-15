package com.huake.erp.business.internal.model;

import java.math.BigDecimal;

/**
 * 原出运产品行的标品、赠品及总数量不能减少到的下限。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param normal 已出库及尚未出库的已完成直发需保留的标品最低数量
 * @param giveaway 已出库及尚未出库的已完成直发需保留的赠品最低数量
 * @param total 还需保留的有效普通分配计入后，本行不能低于的总数量
 * @param cancelled 本次在该出运行取消的普通分配数量，需同时从本批发货量中扣减
 */
public record SaleChangeShipmentFloor(BigDecimal normal, BigDecimal giveaway, BigDecimal total, BigDecimal cancelled) {
}
