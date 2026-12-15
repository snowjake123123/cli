package com.huake.erp.message.service;

import com.huake.erp.message.dao.MessageUserNotifySettingMapper;
import com.huake.erp.message.entity.MessageNotifyItem;
import com.huake.erp.message.enums.NotifyChannelEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 消息提醒静音判定：推送时找出关闭了该类提醒的接收人。
 * <p>直接按接收人查设置表（只存关闭的行，走租户+配置项+渠道索引），修改即时生效，无缓存一致性问题。
 * 未映射的消息Key（系统信号、聊天等）、必选配置项一律不静音；任何异常按不静音处理，不影响推送与主业务。</p>
 *
 * @author kian
 * @since 2026-10-27
 */
@Slf4j
@Service
public class NotifyMuteService {

    @Resource
    private NotifyItemCache notifyItemCache;
    @Resource
    private MessageUserNotifySettingMapper messageUserNotifySettingMapper;

    /**
     * 返回接收人中对该消息在指定渠道关闭了提醒的用户
     *
     * @param tenantId 租户ID
     * @param msgKey   消息Key
     * @param channel  渠道
     * @param userIds  接收人
     * @return 静音用户；无则返回空集合
     */
    public Set<Long> mutedUsers(Long tenantId, String msgKey, NotifyChannelEnum channel, Collection<Long> userIds) {
        if (tenantId == null || userIds == null) {
            return Set.of();
        }
        List<Long> receiverIds = userIds.stream().filter(Objects::nonNull).distinct().toList();
        if (receiverIds.isEmpty()) {
            return Set.of();
        }
        try {
            MessageNotifyItem item = notifyItemCache.getByMsgKey(msgKey);
            if (item == null || Boolean.TRUE.equals(item.getIsRequired())) {
                return Set.of();
            }
            return new HashSet<>(messageUserNotifySettingMapper.selectMutedUserIds(
                    tenantId, item.getItemCode(), channel.name(), receiverIds));
        } catch (Exception e) {
            log.warn("消息提醒静音判定失败，按不静音处理 msgKey={} channel={}", msgKey, channel, e);
            return Set.of();
        }
    }
}
