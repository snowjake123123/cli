package com.huake.erp.business.service.wms.common;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.product.service.wms.InventorySkuSnapshotAssembler;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateItemDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateReqDto;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * WMS 在途操作请求公共工厂。
 *
 * <p>各业务仅组装其单据和产品行差异，本类统一处理 SKU 快照、操作号和请求公共字段。</p>
 */
@Service
public class InTransitRequestFactory {

    @Resource
    private InventorySkuSnapshotAssembler inventorySkuSnapshotAssembler;

    public WarehouseOperationReqDto<InTransitInventoryCreateReqDto> createForm(Long orgId,
                                                                                 TransitBillInfoDto transitBill,
                                                                                 List<InTransitInventoryCreateItemDto> items) {
        InTransitInventoryCreateReqDto data = new InTransitInventoryCreateReqDto();
        data.setTransitBill(transitBill);
        data.setInTransitItems(items);
        data.setSkuSnapshotItems(inventorySkuSnapshotAssembler.assemble(orgId,
                items.stream().map(InTransitInventoryCreateItemDto::getSkuPdId).collect(Collectors.toList())));
        return createRequest("ERP-TRANSIT-FORM-", orgId, data);
    }

    /**
     * 组装携带稳定操作号与冻结生效时间的在途形成请求，供可靠派发底座登记后原样重放。
     *
     * @param operationId 调用方按业务事件生成的稳定幂等操作号
     * @param effectiveAt 事件首次创建时冻结的库存生效时间
     * @param orgId 组织 ID
     * @param transitBill 在途来源单据信息
     * @param items 在途明细
     * @return 完整 WMS 请求
     */
    public WarehouseOperationReqDto<InTransitInventoryCreateReqDto> createForm(String operationId,
                                                                               LocalDateTime effectiveAt,
                                                                               Long orgId,
                                                                               TransitBillInfoDto transitBill,
                                                                               List<InTransitInventoryCreateItemDto> items) {
        InTransitInventoryCreateReqDto data = new InTransitInventoryCreateReqDto();
        data.setTransitBill(transitBill);
        data.setInTransitItems(items);
        data.setSkuSnapshotItems(inventorySkuSnapshotAssembler.assemble(orgId,
                items.stream().map(InTransitInventoryCreateItemDto::getSkuPdId).collect(Collectors.toList())));
        return createRequest(operationId, effectiveAt, orgId, data);
    }

    /**
     * 为形成、调整、冲销等在途动作填充统一远程请求字段。
     */
    public <T> WarehouseOperationReqDto<T> createRequest(String operationPrefix, Long orgId, T data) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationPrefix + IdWorker.getId());
        request.setOrgId(orgId);
        request.setEffectiveAt(LocalDateTime.now());
        request.setData(data);
        return request;
    }

    /**
     * 按稳定操作号与冻结生效时间填充统一远程请求字段，重试必须复用同一请求。
     */
    public <T> WarehouseOperationReqDto<T> createRequest(String operationId, LocalDateTime effectiveAt,
                                                         Long orgId, T data) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(orgId);
        request.setEffectiveAt(effectiveAt);
        request.setData(data);
        return request;
    }
}
