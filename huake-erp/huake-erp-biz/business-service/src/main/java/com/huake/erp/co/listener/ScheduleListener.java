package com.huake.erp.co.listener;

import com.huake.erp.co.service.CoConferenceTemplateService;
import com.huake.erp.co.service.CoTaskManageService;
import com.huake.erp.co.service.CoTaskTemplateService;
import com.huake.erp.schedule.event.ScheduleEvent;
import com.huake.erp.schedule.vo.ScheduleExecutorParamVo;
import com.huake.erp.wms.service.WmsInvWarningService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 异步监听日志事件
 *
 * @author liuzhouyang
 * @since 2023-01-01
 */
@Slf4j
@Data
@RequiredArgsConstructor
@Component
public class ScheduleListener {

    @Resource
    private CoTaskManageService taskManageService;
    @Resource
    private CoTaskTemplateService taskTemplateService;
    @Resource
    private CoConferenceTemplateService conferenceTemplateService;
    @Resource
    private WmsInvWarningService wmsInvWarningService;

    /**
     * 监听生成任务事件
     *
     * @param event 监听生成任务事件
     */
    @Async("virThreadPoolExecutor")
    @EventListener(value = ScheduleEvent.class, condition = "#root.event.source.objectType == T(com.huake.erp.model.base.enums.ScheduleObjTypeEnum).TASK_TEMPLATE_SCHEDULE.objType")
    public void generateTask(ScheduleEvent event) {
        try {
            ScheduleExecutorParamVo paramVo = (ScheduleExecutorParamVo) event.getSource();
            log.info("生成任务，参数：{}", paramVo);
            taskTemplateService.generateTask(paramVo.getObjectId());
            log.info("生成任务结束");
        } catch (Exception e) {
            log.error("生成任务失败", e);
        }
    }

    /**
     * 监听生成任务事件
     *
     * @param event 监听生成任务事件
     */
    @Async("virThreadPoolExecutor")
    @EventListener(value = ScheduleEvent.class, condition = "#root.event.source.objectType == T(com.huake.erp.model.base.enums.ScheduleObjTypeEnum).TASK_EXPIRE_REMIND.objType")
    public void taskExpireRemind(ScheduleEvent event) {
        try {
            ScheduleExecutorParamVo paramVo = (ScheduleExecutorParamVo) event.getSource();
            log.info("任务逾期提醒，参数：{}", paramVo);
            taskManageService.sendTaskExpireMessage(paramVo.getObjectId());
            log.info("任务逾期提醒任务结束");
        } catch (Exception e) {
            log.error("任务逾期提醒失败", e);
        }
    }

    /**
     * 监听会议模板生成会议事件
     *
     * @param event 会议模板生成会议事件
     */
    @Async("virThreadPoolExecutor")
    @EventListener(value = ScheduleEvent.class, condition = "#root.event.source.objectType == T(com.huake.erp.model.base.enums.ScheduleObjTypeEnum).CONFERENCE_TEMPLATE_SCHEDULE.objType")
    public void generateConference(ScheduleEvent event) {
        try {
            ScheduleExecutorParamVo paramVo = (ScheduleExecutorParamVo) event.getSource();
            log.info("会议模板生成会议，参数：{}", paramVo);
            conferenceTemplateService.generateConference(paramVo.getObjectId(), paramVo.getTriggerTime());
            log.info("会议模板生成会议结束");
        } catch (Exception e) {
            log.error("会议模板生成会议失败", e);
        }
    }

    @Async("virThreadPoolExecutor")
    @EventListener(value = ScheduleEvent.class, condition = "#root.event.source.objectType == T(com.huake.erp.model.base.enums.ScheduleObjTypeEnum).INVENTORY_WARNING_SCHEDULE.objType")
    public void generateInventoryWarning(ScheduleEvent event) {
        try {
            ScheduleExecutorParamVo paramVo = (ScheduleExecutorParamVo) event.getSource();
            log.info("库存预警提醒，参数：{}", paramVo);
            wmsInvWarningService.generateInventoryWarning(paramVo.getObjectId(), paramVo.getTriggerTime());
            log.info("库存预警提醒结束");
        } catch (Exception e) {
            log.error("库存预警提醒失败", e);
        }
    }
}
