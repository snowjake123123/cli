package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.api.dto.migration.EcommerceAnchorRepairItemReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.migration.dao.MigrationEcommerceRepairScopeMapper;
import com.huake.erp.wms.migration.model.MigrationEcommerceAnchorRow;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 统一补修任务的电商行锚证据装配，歧义映射保留对象并由WMS明确阻塞。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationEcommerceRepairScopeService {

    private final MigrationEcommerceRepairScopeMapper mapper;

    /**
     * 读取一个数据库分页，完整传递跨服务映射证据，不在内存截取分页。
     *
     * @param request 稳定任务范围与SKU行游标
     * @return 最多100条SKU对象，歧义字段为空并保留对象主键
     */
    public List<EcommerceAnchorRepairItemReqDto> load(InventoryRepairBatchReqDto request) {
        if (request.getTenantId() == null || request.getOrgId() == null || request.getCursorId() == null) {
            throw new IllegalArgumentException("REPAIR_REQUEST_INVALID");
        }
        List<MigrationEcommerceAnchorRow> rows = mapper.selectPageMappings(request);
        Map<Long, List<MigrationEcommerceAnchorRow>> groups = rows.stream().collect(
                Collectors.groupingBy(MigrationEcommerceAnchorRow::getSkuLineId));
        log.info("装配电商补修映射，taskId={}，cursor={}，objects={}", request.getTaskId(), request.getCursorId(), groups.size());
        return groups.values().stream().map(this::resolve)
                .sorted(Comparator.comparing(EcommerceAnchorRepairItemReqDto::getSkuLineId)).toList();
    }

    /**
     * 批量核实原冻结和订单行，保留多值候选供WMS阻塞；不重新发送任何库存动作。
     *
     * @param request 认证范围
     * @param origins 本页完整余额组的原冻结身份
     * @return 未折叠的原库证据
     */
    public List<Map<String, Object>> allocationOrigins(InventoryRepairBatchReqDto request,
                                                       List<Map<String, Object>> origins) {
        if (origins == null || origins.size() > 1000 || origins.stream().anyMatch(row ->
                !Objects.equals(String.valueOf(row.get("tenantId")), String.valueOf(request.getTenantId()))
                        || !Objects.equals(String.valueOf(row.get("orgId")), String.valueOf(request.getOrgId())))) {
            throw new IllegalArgumentException("REPAIR_REQUEST_INVALID");
        }
        log.info("核实原电商冻结，taskId={}，sources={}", request.getTaskId(), origins.size());
        return origins.isEmpty() ? List.of() : mapper.selectAllocationOrigins(request, origins);
    }

    private EcommerceAnchorRepairItemReqDto resolve(List<MigrationEcommerceAnchorRow> rows) {
        MigrationEcommerceAnchorRow first = rows.get(0);
        EcommerceAnchorRepairItemReqDto item = new EcommerceAnchorRepairItemReqDto();
        item.setTenantId(first.getTenantId());
        item.setOrgId(first.getOrgId());
        item.setOrderType(first.getOrderType());
        item.setOrderId(first.getOrderId());
        item.setOrderCode(first.getOrderCode());
        item.setSkuLineId(first.getSkuLineId());
        item.setSkuPdId(first.getSkuPdId());
        List<Long> products = rows.stream().map(MigrationEcommerceAnchorRow::getProductLineId).distinct().toList();
        List<Long> skus = rows.stream().map(MigrationEcommerceAnchorRow::getSkuPdId).distinct().toList();
        if (products.size() == 1 && products.get(0) != null && skus.size() == 1 && skus.get(0) != null) {
            item.setProductLineId(products.get(0));
        }
        List<Long> outbounds = rows.stream().map(MigrationEcommerceAnchorRow::getEckBillId)
                .filter(Objects::nonNull).distinct().toList();
        List<Long> outboundSkus = rows.stream().map(MigrationEcommerceAnchorRow::getEckSkuLineId).distinct().toList();
        if (outbounds.size() <= 1 && outboundSkus.size() == 1 && outboundSkus.get(0) != null) {
            item.setEckSkuLineId(outboundSkus.get(0));
        }
        return item;
    }
}
