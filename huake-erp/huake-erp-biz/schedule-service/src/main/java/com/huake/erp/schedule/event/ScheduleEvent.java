package com.huake.erp.schedule.event;

import com.huake.erp.schedule.vo.ScheduleExecutorParamVo;
import org.springframework.context.ApplicationEvent;

/**
 * 周期执行事件
 *
 * @author lw
 * @date 2024/11/05
 */
public class ScheduleEvent extends ApplicationEvent {

    /**
     * 周期执行参数
     *
     * @param paramVo 周期执行参数
     */
    public ScheduleEvent(ScheduleExecutorParamVo paramVo) {
        super(paramVo);
    }
}
