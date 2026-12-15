package com.huake.erp.crm.runner;

import com.huake.erp.crm.service.es.CrmCustomerEsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 启动时把登记的增量字段 mapping 同步到所有存量客户索引并更新索引模板；
 * 应用完全就绪后自动触发存量客户 ES 文档回填（给新字段补值），发版后无需手工调任何接口。
 * <p>
 * mapping 在 InitializingBean 阶段同步执行，早于任何业务写入，规避 dynamic 抢建字段（见可行性方案风险 2）；
 * 回填在 ApplicationReadyEvent 后异步执行，不阻塞启动，字段未变更时由版本水位自动跳过。
 * 单个索引失败不阻断启动，只告警；存在失败索引时跳过回填，避免缺 mapping 的索引被 dynamic 抢建。
 * 回填开关：{@code huake.elasticsearch.increment.backfill.enabled}，默认开启。
 *
 * @author 苗朝府
 * @date 2026-10-22
 */
@Slf4j
@Component
public class CrmEsMappingIncrementInit implements InitializingBean, ApplicationListener<ApplicationReadyEvent> {
    /**
     * 是否开启了es查询，默认为false关闭
     */
    @Value("${huake.elasticsearch.enabled:false}")
    private boolean esEnabled;
    /**
     * 增量字段变更后是否自动回填存量客户ES文档，默认开启
     */
    @Value("${huake.elasticsearch.increment.backfill.enabled:true}")
    private boolean backfillEnabled;
    @Resource
    private CrmCustomerEsService crmCustomerEsService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    /**
     * 本次启动是否已完成增量mapping同步（全部索引成功），决定就绪后是否触发回填
     */
    private volatile boolean incrementMappingReady = false;

    @Override
    public void afterPropertiesSet() {
        if (!esEnabled) {
            log.info("----ES未启用，跳过增量mapping同步----");
            return;
        }
        Map<String, Object> mappingResult;
        try {
            mappingResult = crmCustomerEsService.applyMappingIncrement();
        } catch (Exception e) {
            // 增量mapping失败不阻断启动：缺新字段只影响新查询，不影响存量查询
            log.error("启动时增量同步mapping出现异常", e);
            return;
        }
        if (mappingResult.isEmpty()) {
            // ES未启用或无增量字段登记，无需回填
            return;
        }
        Object failed = mappingResult.get("failed");
        if (failed instanceof Map && !((Map<?, ?>) failed).isEmpty()) {
            log.error("增量mapping存在失败索引，跳过本次数据回填（避免dynamic抢建字段），修复后重启重试，failed={}", failed);
            return;
        }
        if (!Boolean.TRUE.equals(mappingResult.get("templateUpdated"))) {
            log.error("客户索引模板更新未确认，跳过本次数据回填");
            return;
        }
        incrementMappingReady = true;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        if (!incrementMappingReady) {
            return;
        }
        if (!backfillEnabled) {
            log.info("增量字段回填开关已关闭（huake.elasticsearch.increment.backfill.enabled=false），跳过");
            return;
        }
        // 应用已完全就绪，后台执行回填，不阻塞启动
        threadPoolTaskExecutor.execute(crmCustomerEsService::backfillIncrementFieldsIfNeeded);
        log.info("增量字段回填任务已提交后台执行");
    }
}
