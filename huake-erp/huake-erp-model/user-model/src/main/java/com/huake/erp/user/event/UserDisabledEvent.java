package com.huake.erp.user.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 用户被禁用事件（如 AI Agent 令牌：账号在所有组织均被禁用时自动吊销）
 */
@Getter
public class UserDisabledEvent extends ApplicationEvent {

    private final List<Long> userIds;

    public UserDisabledEvent(Object source, Collection<Long> userIds) {
        super(source);
        this.userIds = new ArrayList<>(userIds);
    }
}
