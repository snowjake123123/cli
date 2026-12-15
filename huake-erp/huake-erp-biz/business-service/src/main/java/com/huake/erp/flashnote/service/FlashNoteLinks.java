package com.huake.erp.flashnote.service;

import com.huake.erp.flashnote.entity.FlashNoteRelation;

import java.util.List;

/**
 * 一条云记在当前账号下的关联明细和卡片主对象展示值。
 *
 * @param relations 实际关联记录，按创建顺序
 * @param contextType 首个关联类型，无关联时取历史主对象类型
 * @param contextName 经权限过滤后的主对象名称
 * @author kian
 * @since 2026-11-23
 */
record FlashNoteLinks(List<FlashNoteRelation> relations, String contextType, String contextName) {
}
