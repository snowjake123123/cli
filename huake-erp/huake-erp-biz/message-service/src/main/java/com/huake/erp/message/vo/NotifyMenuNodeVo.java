package com.huake.erp.message.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 平台菜单节点（只取 ID 与上级 ID），用于把用户菜单归到一级模块
 *
 * @author kian
 * @since 2026-10-28
 */
@Getter
@Setter
public class NotifyMenuNodeVo {

    private Long menuId;

    private Long parentId;
}
