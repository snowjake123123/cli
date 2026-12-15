package com.huake.erp.user.event;

import com.huake.erp.user.vo.req.UserEmployeeSyncDTO;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 账号同步事件
 * 用于 SysAccount 发生变更时，向 HR 员工模块等回传变更的全局基本信息，达到真正的双向锁死同步。
 */
@Getter
public class AccountSyncEvent extends ApplicationEvent {

    private final UserEmployeeSyncDTO syncDTO;
    
    private final String actionType;

    public static final String ACTION_UPDATE = "UPDATE";

    public AccountSyncEvent(Object source, UserEmployeeSyncDTO syncDTO, String actionType) {
        super(source);
        this.syncDTO = syncDTO;
        this.actionType = actionType;
    }
}
