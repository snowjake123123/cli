package com.huake.erp.business.service.inq.model;

import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;

import java.util.Map;
import java.util.Set;

/**
 * APP当前产品的报价校验快照，所有数据库数据在外层批量加载。
 *
 * @param inquiryId   当前已锁采购头
 * @param productId   当前产品卡
 * @param type        0普通，1推荐
 * @param permissions 当前用户产品权限
 * @param quotes      当前头全部报价
 * @param touched     全请求已修改或删除报价，用于拒绝重复操作
 * @param users       当前用户及下级
 * @param manager     是否总经理
 * @author kimi0614
 * @since 2026-10-22
 */
public record InqAppQuotationScope(Long inquiryId, Long productId, Integer type,
                                   Map<String, Map<String, Object>> permissions,
                                   Map<Long, InqPurInquiryProductQuotation> quotes,
                                   Set<Long> touched, Set<Long> users, boolean manager) {
}
