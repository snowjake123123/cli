package com.huake.erp.business.service;

import com.huake.erp.business.dao.BizDomesticOrderBaseMapper;
import com.huake.erp.business.dao.BizDomesticOrderProductMapper;
import com.huake.erp.business.dao.BizExportOrderBaseMapper;
import com.huake.erp.business.dao.BizExportOrderProductMapper;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.model.system.event.SaleOrderCompleteParamChangedEvent;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 销售订单完成条件参数变更后的存量重算服务。
 *
 * <p>组织修改完成条件参数且勾选项被去掉或替换时，对该组织全部执行中的内销、出口订单
 * 按新条件重新判定完成状态；分页逐批处理，判定自带门槛与条件更新，天然幂等可重入。
 * 已完成订单不因参数修改回退（判定门槛仅放行执行中订单）。
 * 判定输入按批预取：每批一次查询订单主数据（仅判定所需列）、一次查询产品数量明细，
 * 完成条件参数整个重算期间读取一次，统一经判定服务重载完成判定。</p>
 *
 * @author 杨海生
 * @since 2026-09-01
 */
@Slf4j
@Service
public class BizSaleOrderCompleteRecalcService {

    /**
     * 分页批次大小。
     */
    private static final int BATCH_SIZE = 500;

    @Resource
    private BizDomesticOrderBaseMapper domesticOrderBaseMapper;
    @Resource
    private BizExportOrderBaseMapper exportOrderBaseMapper;
    @Resource
    private BizDomesticOrderProductMapper domesticOrderProductMapper;
    @Resource
    private BizExportOrderProductMapper exportOrderProductMapper;
    @Resource
    private BizSaleOrderCompleteJudgeService saleOrderCompleteJudgeService;
    @Resource
    private BizSaleOrderCompleteConditionService saleOrderCompleteConditionService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 完成条件参数变更事件：旧值缺失时按默认条件比较；勾选项被去掉或替换时异步重算存量订单。
     *
     * @param event 参数变更事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSaleOrderCompleteParamChanged(SaleOrderCompleteParamChangedEvent event) {
        // 1. 将缺失旧值按默认条件处理，识别是否有完成条件被移除
        Set<Integer> oldConditions = saleOrderCompleteConditionService.parseConditionValues(event.getOldValue());
        if (oldConditions.isEmpty()) {
            oldConditions = saleOrderCompleteConditionService.parseConditionValues(
                    BizSaleOrderCompleteConditionService.DEFAULT_VALUE);
        }
        Set<Integer> newConditions = saleOrderCompleteConditionService.parseConditionValues(event.getNewValue());
        boolean removedCondition = oldConditions.stream().anyMatch(condition -> !newConditions.contains(condition));
        if (!removedCondition) {
            log.info("销售订单完成条件仅增加勾选，不触发存量重算，orgId：{}，oldValue：{}，newValue：{}",
                    event.getOrgId(), event.getOldValue(), event.getNewValue());
            return;
        }
        // 2. 捕获组织上下文并异步重算该组织的执行中订单
        log.info("销售订单完成条件勾选项被去掉或替换，异步重算组织执行中订单，orgId：{}，oldValue：{}，newValue：{}",
                event.getOrgId(), event.getOldValue(), event.getNewValue());
        // 监听器仍在请求线程，先捕获当前用户，异步任务内回填轻量用户上下文：
        // 批量完成的状态轨迹写库依赖该上下文取租户与操作人，缺失会因 tenant_id 非空约束失败并回滚完成更新
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (Objects.isNull(user.getTenantId()) || Objects.isNull(user.getOrgId())) {
            user.setTenantId(event.getTenantId());
            user.setOrgId(event.getOrgId());
        }
        CompletableFuture.runAsync(() -> {
            try {
                SimpleUserContextHolder.setContext(user);
                recalculateOrg(event.getOrgId(), event.getTenantId());
            } finally {
                SimpleUserContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor)
                .exceptionally(e -> {
                    // 异步任务最外层兜底：记录整体失败，避免异常被静默吞掉
                    log.error("销售订单完成条件存量重算异步任务异常，orgId：{}，tenantId：{}",
                            event.getOrgId(), event.getTenantId(), e);
                    return null;
                });
    }

    /**
     * 对指定组织全部执行中订单按当前参数重算完成状态（分批处理，幂等可重入）。
     *
     * <p>单单判定异常仅记录日志并跳过，不中断整批；单表分批查询异常仅中断当前表，另一表继续。</p>
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     */
    public void recalculateOrg(Long orgId, Long tenantId) {
        long startTime = System.currentTimeMillis();
        // 完成条件参数为组织级，整个重算期间读取一次（参数未配置或读取异常时降级默认值的逻辑不变）
        Set<Integer> checkedConditions = saleOrderCompleteConditionService.getCheckedConditions(orgId, tenantId);
        int domesticCount = 0;
        int domesticFailCount = 0;
        int exportCount = 0;
        int exportFailCount = 0;
        // 1. 内销订单逐批判定，单单异常仅记录日志不中断整批
        try {
            Long lastDomesticId = 0L;
            while (true) {
                List<BizDomesticOrderBase> orders = domesticOrderBaseMapper.selectExecuteOrdersByOrgForRecalc(orgId, lastDomesticId, BATCH_SIZE);
                if (orders.isEmpty()) {
                    break;
                }
                List<Long> orderIds = orders.stream().map(BizDomesticOrderBase::getOrderId).toList();
                Map<Long, List<BizDomesticOrderProduct>> productMap = domesticOrderProductMapper
                        .selectCountAndGiftByOrderIds(orderIds).stream()
                        .collect(Collectors.groupingBy(BizDomesticOrderProduct::getOrderId));
                // 批内纯决策收集达标订单，批后一次批量置已完成，避免循环内逐单更新
                List<Long> matchedOrderIds = new ArrayList<>();
                for (BizDomesticOrderBase order : orders) {
                    try {
                        if (saleOrderCompleteJudgeService.matchDomestic(order,
                                productMap.getOrDefault(order.getOrderId(), Collections.emptyList()), checkedConditions)) {
                            matchedOrderIds.add(order.getOrderId());
                        }
                        domesticCount++;
                    } catch (Exception e) {
                        domesticFailCount++;
                        log.error("内销订单完成条件判定异常，跳过该单继续重算，orderId：{}", order.getOrderId(), e);
                    }
                }
                if (!matchedOrderIds.isEmpty()) {
                    try {
                        saleOrderCompleteJudgeService.completeDomesticBatch(matchedOrderIds);
                    } catch (Exception e) {
                        domesticFailCount += matchedOrderIds.size();
                        log.error("内销订单批量置已完成异常，本批达标{}单未完成", matchedOrderIds.size(), e);
                    }
                }
                if (orders.size() < BATCH_SIZE) {
                    break;
                }
                lastDomesticId = orders.get(orders.size() - 1).getOrderId();
            }
        } catch (Exception e) {
            log.error("内销订单存量重算中断，已判定{}单（失败{}单），orgId：{}", domesticCount, domesticFailCount, orgId, e);
        }
        // 2. 出口订单逐批判定，同上
        try {
            Long lastExportId = 0L;
            while (true) {
                List<BizExportOrderBase> orders = exportOrderBaseMapper.selectExecuteOrdersByOrgForRecalc(orgId, lastExportId, BATCH_SIZE);
                if (orders.isEmpty()) {
                    break;
                }
                List<Long> orderIds = orders.stream().map(BizExportOrderBase::getId).toList();
                Map<Long, List<BizExportOrderProduct>> productMap = exportOrderProductMapper
                        .selectQuantityAndGiftByOrderIds(orderIds).stream()
                        .collect(Collectors.groupingBy(BizExportOrderProduct::getExportOdId));
                // 批内纯决策收集达标订单，批后一次批量置已完成，避免循环内逐单更新
                List<Long> matchedOrderIds = new ArrayList<>();
                for (BizExportOrderBase order : orders) {
                    try {
                        if (saleOrderCompleteJudgeService.matchExport(order,
                                productMap.getOrDefault(order.getId(), Collections.emptyList()), checkedConditions)) {
                            matchedOrderIds.add(order.getId());
                        }
                        exportCount++;
                    } catch (Exception e) {
                        exportFailCount++;
                        log.error("出口订单完成条件判定异常，跳过该单继续重算，orderId：{}", order.getId(), e);
                    }
                }
                if (!matchedOrderIds.isEmpty()) {
                    try {
                        saleOrderCompleteJudgeService.completeExportBatch(matchedOrderIds);
                    } catch (Exception e) {
                        exportFailCount += matchedOrderIds.size();
                        log.error("出口订单批量置已完成异常，本批达标{}单未完成", matchedOrderIds.size(), e);
                    }
                }
                if (orders.size() < BATCH_SIZE) {
                    break;
                }
                lastExportId = orders.get(orders.size() - 1).getId();
            }
        } catch (Exception e) {
            log.error("出口订单存量重算中断，已判定{}单（失败{}单），orgId：{}", exportCount, exportFailCount, orgId, e);
        }
        log.info("销售订单完成条件存量重算完成，orgId：{}，tenantId：{}，内销判定{}单（失败{}单），出口判定{}单（失败{}单），耗时{}ms",
                orgId, tenantId, domesticCount, domesticFailCount, exportCount, exportFailCount, System.currentTimeMillis() - startTime);
    }
}
