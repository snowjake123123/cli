package com.huake.erp.user.event;

import com.huake.erp.user.vo.req.UserEmployeeSyncDTO;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 用户更新员工同步事件
 */
@Getter
public class UserEmployeeUpdateEvent extends ApplicationEvent {

    private final UserEmployeeSyncDTO syncDTO;

    public UserEmployeeUpdateEvent(Object source, UserEmployeeSyncDTO syncDTO) {
        super(source);
        this.syncDTO = syncDTO;
    }
}
