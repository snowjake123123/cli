package com.huake.erp.fms.service.customs;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.wms.api.dto.SalesOrderEntryBillRespDto;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 电子报关单匹配的库存采购来源解析。
 *
 * <p>库存服务拆分后，退税匹配不再直查库存流水表，改由库存微服务按出口销售订单
 * 回溯采购入库单，再在 ERP 侧关联采购订单。本组件统一处理两种入口：
 * 自动匹配使用合同协议号（出口订单编码）、人工匹配使用销售订单 ID。</p>
 */
@Slf4j
@Component
public class CustomsStockEntrySourceResolver {

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;

    /**
     * 解析出口销售订单经库存实际出库回溯的采购入库单映射。
     *
     * @param orgId         业务组织 ID
     * @param contractNos   出口订单编码集合；salesOrderIds 为空时使用
     * @param salesOrderIds 出口销售订单 ID 集合；非空时优先使用
     * @return 销售订单与采购入库单映射，无可回溯来源时返回空列表
     */
    public List<SalesOrderEntryBillRespDto> resolve(Long orgId, List<String> contractNos,
                                                    List<Long> salesOrderIds) {
        List<Long> orderIds = distinctIds(salesOrderIds);
        if (orderIds.isEmpty() && CollUtil.isNotEmpty(contractNos)) {
            orderIds = resolveOrderIdsByContractNos(orgId, contractNos);
        }
        if (orderIds.isEmpty()) {
            log.info("退税匹配库存回溯：无可解析的出口销售订单，orgId={}，contractNoCount={}，salesOrderCount={}，返回空列表",
                    orgId, CollUtil.isEmpty(contractNos) ? 0 : contractNos.size(),
                    CollUtil.isEmpty(salesOrderIds) ? 0 : salesOrderIds.size());
            return Collections.emptyList();
        }
        long start = System.currentTimeMillis();
        try {
            List<SalesOrderEntryBillRespDto> result =
                    wmsInvRemoteQueryService.salesOrderEntryBillBatchQuery(orgId, orderIds);
            log.info("退税匹配库存回溯：调用库存微服务成功，orgId={}，salesOrderCount={}，命中映射数={}，耗时={}ms",
                    orgId, orderIds.size(), result.size(), System.currentTimeMillis() - start);
            return result;
        } catch (Exception e) {
            // 库存回溯仅为匹配候选的两个来源之一。库存微服务不可用（宕机/超时/发布）时，
            // 降级为只走采购订单直连链路，避免退税匹配整体不可用；异常需显式记录便于事后补配。
            log.error("库存微服务回溯采购入库单失败，退税匹配降级为采购订单直连，orgId={}，salesOrderCount={}，reason={}",
                    orgId, orderIds.size(), e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    private List<Long> resolveOrderIdsByContractNos(Long orgId, List<String> contractNos) {
        List<String> codes = contractNos.stream().filter(Objects::nonNull).map(String::trim)
                .filter(value -> !value.isEmpty()).distinct().toList();
        if (codes.isEmpty()) {
            log.info("退税匹配库存回溯：合同号集合为空，orgId={}，返回空列表", orgId);
            return Collections.emptyList();
        }
        List<BizExportOrderBase> orders = exportOrderBaseService.list(new LambdaQueryWrapper<BizExportOrderBase>()
                        .select(BizExportOrderBase::getId)
                        .eq(BizExportOrderBase::getOrgId, orgId)
                        .eq(BizExportOrderBase::getDeleteFlag, 0)
                        .in(BizExportOrderBase::getCode, codes));
        List<Long> ids = orders.stream().map(BizExportOrderBase::getId).filter(Objects::nonNull).distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            log.info("退税匹配库存回溯：按合同号未命中出口销售订单，orgId={}，contractNoCount={}，contractNos={}，请核对合同号与出口订单编码（biz_export_order_base.code）是否一致",
                    orgId, codes.size(), codes);
        } else {
            log.info("退税匹配库存回溯：按合同号命中出口销售订单，orgId={}，contractNoCount={}，matchedOrderCount={}",
                    orgId, codes.size(), ids.size());
        }
        return ids;
    }

    private List<Long> distinctIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }
}
