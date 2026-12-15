package com.huake.erp.system.manage;

import com.huake.erp.model.system.vo.req.AddCustomerScheduleVo;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class HuakeEvent<T> extends ApplicationEvent {

    private AddCustomerScheduleVo addCustomerScheduleVo;

    public HuakeEvent(AddCustomerScheduleVo addCustomerScheduleVo) {
        super(addCustomerScheduleVo);
        this.addCustomerScheduleVo = addCustomerScheduleVo;
    }
}
