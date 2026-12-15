package com.huake.erp.business.service.inq.model;

/**
 * 本次合并命中的普通或推荐卡；预览新增卡使用负占位键。
 *
 * @param id      产品卡主键或负占位键
 * @param type    0普通、1推荐
 * @param pdId    产品档案标识
 * @param invalid 是否保持失效
 * @author kimi0614
 * @since 2026-10-22
 */
public record InqMergeProductTarget(Long id, int type, Long pdId, boolean invalid) {
}
