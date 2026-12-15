package com.huake.erp.crm.listeners;

import com.huake.erp.model.system.vo.req.AddCustomerScheduleVo;
import com.huake.erp.system.manage.HuakeEvent;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
@Slf4j
public class AddCustomerScheduleEventListener implements ApplicationListener<HuakeEvent> {
    @Resource
    private CrmFollowedUpCommonService followedUpCommonService;

    @SneakyThrows
    @Async
    @Override
    public void onApplicationEvent(HuakeEvent huakeEvent) {
        //do add customer schedule
        AddCustomerScheduleVo addCustomerScheduleVo = huakeEvent.getAddCustomerScheduleVo();
        followedUpCommonService.handlerSchedule(addCustomerScheduleVo.getUserIds(), addCustomerScheduleVo.getCustomerId());
    }
}
