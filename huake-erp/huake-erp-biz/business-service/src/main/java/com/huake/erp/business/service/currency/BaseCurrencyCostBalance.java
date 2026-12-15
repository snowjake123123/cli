package com.huake.erp.business.service.currency;

import java.math.BigDecimal;

/**
 * 换币时沿成本流水累计的原币、目标币金额及数量，不保存业务行或 JSON。
 *
 * @param oldAmount 切换前本位金额
 * @param targetAmount 换币后本位金额
 * @param quantity 对应库存或累计分配数量
 * @author 杨海生
 * @since 2026-11-05
 */
public record BaseCurrencyCostBalance(BigDecimal oldAmount, BigDecimal targetAmount, BigDecimal quantity) {
}
