package com.huake.erp.job.jobhandler.hr;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.service.PerfEvaluationService;
import com.huake.erp.hr.service.scheme.PerfSchemeService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考核方案自动分发处理
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-09
 */
@Slf4j
@Component
public class SchemeAutoDistributeJob {

    @Resource
    private PerfSchemeService schemeService;
    @Resource
    private PerfEvaluationService evaluationService;

    @XxlJob("schemeAutoDistributeJob")
    public void schemeAutoDistributeJobHandle() {
        XxlJobHelper.log("定时任务【绩效-考核方案自动分发处理】 >>> {}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

        log.info("定时任务【绩效-考核方案自动分发处理】 >>> {}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

        // 获取所有待分发的方案
        List<PerfSchemeBase> schemeBases = schemeService.getDistributeData();
        log.info("待分发方案数量：{}", schemeBases.size());
        // 筛选出今天需要分发的方案
        LocalDate now = LocalDate.now();
        Set<Long> schemeIds = schemeBases.stream()
                .filter(i -> Objects.nonNull(i.getEvaluateTime()) && !i.getEvaluateTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().isAfter(now))
                .map(PerfSchemeBase::getId).collect(Collectors.toSet());
        log.info("今天要分发的方案id：{}", schemeIds);
        if (CollUtil.isNotEmpty(schemeIds)) {
            schemeService.distribute(schemeIds);
        }

        // 评估人逾期处理
        log.info("定时任务【绩效-考核方案】评估人逾期处理 start ");
        evaluationService.overdueProcessing();
        log.info("定时任务【绩效-考核方案】评估人逾期处理 end ");

    }

}
