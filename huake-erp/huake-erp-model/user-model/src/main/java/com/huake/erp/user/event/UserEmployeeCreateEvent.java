package com.huake.erp.user.event;

import com.huake.erp.user.vo.req.UserEmployeeSyncDTO;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 用户创建员工同步事件
 */
@Getter
public class UserEmployeeCreateEvent extends ApplicationEvent {

    private final UserEmployeeSyncDTO syncDTO;

    public UserEmployeeCreateEvent(Object source, UserEmployeeSyncDTO syncDTO) {
        super(source);
        this.syncDTO = syncDTO;
    }
}
