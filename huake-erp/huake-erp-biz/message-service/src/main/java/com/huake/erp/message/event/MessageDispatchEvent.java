package com.huake.erp.message.event;

import com.huake.erp.message.entity.MessageInfo;
import com.huake.erp.message.vo.MessageJumpParamVo;
import java.util.List;

/**
 * 业务事务提交后需要即时推送的站内消息及跳转信息，不另建通知任务。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param message 已持久化或非持久化的消息内容
 * @param jumps 随消息一起保存的页面跳转信息
 */
public record MessageDispatchEvent(MessageInfo message, List<MessageJumpParamVo> jumps) {
}
