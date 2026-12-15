package com.huake.erp.wms.service.inv;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.SkuBatchSyncItemDto;
import com.huake.erp.wms.api.dto.SkuBatchSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsSkuService;
import com.huake.erp.wms.dao.WmsInvBaseMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 临时同步存量产品 SKU 快照服务，上线后删除。
 *
 * @author kimi0614
 * @since 2026-08-07
 */
@Service
public class WmsTemporaryInventorySkuSnapshotSyncService {

    private static final int BATCH_SIZE = 500;

    private final WmsInvBaseMapper wmsInvBaseMapper;
    private final RemoteWmsSkuService remoteWmsSkuService;

    public WmsTemporaryInventorySkuSnapshotSyncService(WmsInvBaseMapper wmsInvBaseMapper,
                                                        RemoteWmsSkuService remoteWmsSkuService) {
        this.wmsInvBaseMapper = wmsInvBaseMapper;
        this.remoteWmsSkuService = remoteWmsSkuService;
    }

    /**
     * 将当前组织全部未删除、未回收产品的 SKU 快照同步到 WMS。
     *
     * @return 成功处理的 SKU 数量
     */
    public int syncCurrentOrganizationProductSkus() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser.getOrgId();
        long lastSkuPdId = 0L;
        int syncedCount = 0;
        while (true) {
            List<SkuBatchSyncItemDto> items = wmsInvBaseMapper.temporarySelectProductSkuBatchItems(orgId,
                    lastSkuPdId, BATCH_SIZE);
            if (items.isEmpty()) {
                return syncedCount;
            }
            WarehouseOperationReqDto<SkuBatchSyncReqDto> request = buildRequest(orgId, items);
            assertSuccess(remoteWmsSkuService.temporaryInventoryBatchSync(request));
            syncedCount += items.size();
            lastSkuPdId = items.get(items.size() - 1).getSkuPdId();
        }
    }

    private WarehouseOperationReqDto<SkuBatchSyncReqDto> buildRequest(Long orgId, List<SkuBatchSyncItemDto> items) {
        SkuBatchSyncReqDto data = new SkuBatchSyncReqDto();
        data.setSkuItems(items);
        WarehouseOperationReqDto<SkuBatchSyncReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId("ERP-TEMP-INVENTORY-SKU-" + IdWorker.getId());
        request.setOrgId(orgId);
        request.setEffectiveAt(LocalDateTime.now());
        request.setData(data);
        return request;
    }

    private void assertSuccess(BaseResult<?> result) {
        if (result == null) {
            throw new ServiceException(new ErrorCodeModel(500, "临时同步 WMS 存量产品 SKU 失败，WMS 返回为空"));
        }
        if (!result.isSuccess()) {
            throw new ServiceException(new ErrorCodeModel(result.getCode(), result.getMsg()));
        }
    }
}
