package com.huake.erp.message.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.message.dao.MessageNotifyItemKeyMapper;
import com.huake.erp.message.dao.MessageNotifyItemMapper;
import com.huake.erp.message.entity.MessageNotifyItem;
import com.huake.erp.message.entity.MessageNotifyItemKey;
import com.huake.erp.message.vo.NotifyMenuNodeVo;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息通知配置项进程内缓存。
 * <p>平台表很小且只随发版脚本变化，整表加载，过期后下次访问时重新加载；加载失败沿用旧数据，并在短时间后重试，
 * 避免脚本未执行完时的一次失败让配置项长时间为空。同时缓存平台菜单所属的一级模块，供配置项按一级模块显示。</p>
 *
 * @author kian
 * @since 2026-10-27
 */
@Slf4j
@Component
public class NotifyItemCache {

    private static final long EXPIRE_MILLIS = 10L * 60 * 1000;

    private static final long RETRY_MILLIS = 30L * 1000;

    private static final int MAX_MENU_DEPTH = 20;

    @Resource
    private MessageNotifyItemMapper messageNotifyItemMapper;
    @Resource
    private MessageNotifyItemKeyMapper messageNotifyItemKeyMapper;

    private volatile Snapshot snapshot;

    /**
     * 按消息Key取所属配置项
     *
     * @param msgKey 消息Key
     * @return 配置项；未映射或已下线返回 null
     */
    public MessageNotifyItem getByMsgKey(String msgKey) {
        return msgKey == null ? null : current().byMsgKey.get(msgKey);
    }

    /**
     * 按编码取配置项
     *
     * @param itemCode 配置项编码
     * @return 配置项；不存在或已下线返回 null
     */
    public MessageNotifyItem getByCode(String itemCode) {
        return itemCode == null ? null : current().byCode.get(itemCode);
    }

    /**
     * 某一级模块下的有效配置项，按排序号升序
     *
     * @param groupCode 一级模块编码
     * @return 配置项
     */
    public List<MessageNotifyItem> listByGroup(String groupCode) {
        return current().byCode.values().stream().filter(item -> item.getGroupCode().equals(groupCode)).toList();
    }

    /**
     * 全部有效配置项，按排序号升序
     *
     * @return 配置项
     */
    public List<MessageNotifyItem> listItems() {
        return List.copyOf(current().byCode.values());
    }

    /**
     * 菜单所属的一级模块（顶级菜单 ID）
     *
     * @param menuId 菜单ID
     * @return 一级模块菜单ID；未知菜单或上级链路断开返回 null
     */
    public Long moduleOf(Long menuId) {
        return menuId == null ? null : current().moduleByMenu.get(menuId);
    }

    private Snapshot current() {
        Snapshot s = snapshot;
        if (s != null && System.currentTimeMillis() < s.expireAt) {
            return s;
        }
        synchronized (this) {
            s = snapshot;
            if (s != null && System.currentTimeMillis() < s.expireAt) {
                return s;
            }
            try {
                snapshot = load();
                log.info("消息通知配置项已加载：配置项 {} 个，消息Key映射 {} 个，菜单 {} 个", snapshot.byCode.size(),
                        snapshot.byMsgKey.size(), snapshot.moduleByMenu.size());
            } catch (Exception e) {
                log.error("加载消息通知配置项失败，沿用已有数据，{} 秒后重试", RETRY_MILLIS / 1000, e);
                snapshot = s != null ? new Snapshot(s.byCode, s.byMsgKey, s.moduleByMenu, RETRY_MILLIS)
                        : new Snapshot(Map.of(), Map.of(), Map.of(), RETRY_MILLIS);
            }
            return snapshot;
        }
    }

    private Snapshot load() {
        List<MessageNotifyItem> items = messageNotifyItemMapper.selectList(new LambdaQueryWrapper<MessageNotifyItem>()
                .eq(MessageNotifyItem::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        Map<String, MessageNotifyItem> byCode = new LinkedHashMap<>();
        items.stream()
                .sorted(Comparator.comparing(MessageNotifyItem::getSort, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(item -> byCode.put(item.getItemCode(), item));

        Map<String, MessageNotifyItem> byMsgKey = new HashMap<>();
        for (MessageNotifyItemKey itemKey : messageNotifyItemKeyMapper.selectList(null)) {
            MessageNotifyItem item = byCode.get(itemKey.getItemCode());
            if (item != null) {
                byMsgKey.put(itemKey.getMessageKey(), item);
            }
        }
        return new Snapshot(byCode, byMsgKey, moduleByMenu(messageNotifyItemMapper.selectMenuNodes()), EXPIRE_MILLIS);
    }

    /**
     * 沿上级链路找到顶级菜单（parent_id = 0）；链路断开或成环的菜单不归属任何模块
     */
    static Map<Long, Long> moduleByMenu(List<NotifyMenuNodeVo> nodes) {
        Map<Long, Long> parentOf = new HashMap<>();
        for (NotifyMenuNodeVo node : nodes) {
            if (node.getMenuId() != null) {
                parentOf.put(node.getMenuId(), node.getParentId());
            }
        }
        Map<Long, Long> result = new HashMap<>();
        for (Long menuId : parentOf.keySet()) {
            Long current = menuId;
            for (int depth = 0; depth < MAX_MENU_DEPTH && current != null; depth++) {
                Long parent = parentOf.get(current);
                if (parent == null) {
                    current = null;
                } else if (parent == 0L) {
                    result.put(menuId, current);
                    break;
                } else {
                    current = parent;
                }
            }
        }
        return result;
    }

    private static final class Snapshot {
        private final Map<String, MessageNotifyItem> byCode;
        private final Map<String, MessageNotifyItem> byMsgKey;
        private final Map<Long, Long> moduleByMenu;
        private final long expireAt;

        private Snapshot(Map<String, MessageNotifyItem> byCode, Map<String, MessageNotifyItem> byMsgKey,
                         Map<Long, Long> moduleByMenu, long ttlMillis) {
            this.byCode = byCode;
            this.byMsgKey = byMsgKey;
            this.moduleByMenu = moduleByMenu;
            this.expireAt = System.currentTimeMillis() + ttlMillis;
        }
    }
}
