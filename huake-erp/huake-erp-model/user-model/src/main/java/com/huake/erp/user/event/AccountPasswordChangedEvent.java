package com.huake.erp.user.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 账号密码已修改事件（本人修改、忘记密码重置、管理员重置）
 *
 * <p>处理方：AI Agent 令牌全部销毁（同事务，失败则改密码回滚）；账号下各用户已登录的网页、APP 退出登录（提交后）。</p>
 */
@Getter
public class AccountPasswordChangedEvent extends ApplicationEvent {

    private final List<Long> accountIds;

    /** 修改时间 */
    private final Date changedAt = new Date();

    /** 修改发生的端（PC / APP），用于退出登录提示；为空时按当前请求判断 */
    private final String client;

    public AccountPasswordChangedEvent(Object source, Collection<Long> accountIds) {
        this(source, accountIds, null);
    }

    public AccountPasswordChangedEvent(Object source, Collection<Long> accountIds, String client) {
        super(source);
        this.accountIds = new ArrayList<>(accountIds);
        this.client = client;
    }
}
