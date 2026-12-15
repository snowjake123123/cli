package com.huake.erp.system.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.api.dto.WmsTransitDisableCheckReqDto;
import com.huake.erp.system.api.dto.WmsTransitDisableCheckRespDto;
import com.huake.erp.system.api.feign.RemoteWmsQueryService;
import com.huake.erp.system.dao.WmsTransitDisableMapper;
import com.huake.erp.system.internal.model.WmsSagaStepAggregate;
import com.huake.erp.system.vo.resp.WmsTransitDisableCheckRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 系统参数页 WMS 在途关闭聚合检查服务。
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Service
@Slf4j
public class WmsSystemParameterCheckService {

    private final RemoteWmsQueryService remoteWmsQueryService;
    private final WmsTransitDisableMapper sagaMapper;

    /**
     * 创建在途关闭聚合检查服务。
     *
     * @param remoteWmsQueryService WMS 查询 Remote
     * @param sagaMapper ERP Saga 事实 Mapper
     */
    public WmsSystemParameterCheckService(RemoteWmsQueryService remoteWmsQueryService,
                                          WmsTransitDisableMapper sagaMapper) {
        this.remoteWmsQueryService = remoteWmsQueryService;
        this.sagaMapper = sagaMapper;
    }

    /**
     * 聚合 ERP 派发和 WMS 在途事实。
     *
     * @return 在途关闭检查结果
     */
    public WmsTransitDisableCheckRespVo checkTransitDisable() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        WmsTransitDisableCheckRespDto wms = callTransitRemote(simpleUser.getOrgId());
        WmsSagaStepAggregate aggregate = sagaMapper.selectTransitDisableAggregate(simpleUser.getOrgId());
        int pendingSagaCount = aggregate == null || aggregate.getPendingCount() == null
                ? 0 : aggregate.getPendingCount();
        int unfinishedReceiptRelationCount = defaultInt(
                sagaMapper.countUnfinishedReceiptRelations(simpleUser.getOrgId()));
        WmsTransitDisableCheckRespVo response = new WmsTransitDisableCheckRespVo();
        response.setCanDisable(Boolean.TRUE.equals(wms.getCanDisable())
                && pendingSagaCount == 0 && unfinishedReceiptRelationCount == 0);
        response.setPendingDispatchCount(pendingSagaCount);
        response.setActiveInTransitCount(defaultInt(wms.getActiveInTransitCount()));
        response.setRemainingInTransitQty(zero(wms.getRemainingInTransitQty()));
        response.setPurchaseRemainingQty(zero(wms.getPurchaseRemainingQty()));
        response.setProductionRemainingQty(zero(wms.getProductionRemainingQty()));
        response.setOutsourcingRemainingQty(zero(wms.getOutsourcingRemainingQty()));
        response.setTransferRemainingQty(zero(wms.getTransferRemainingQty()));
        response.setPartiallyReceivedCount(defaultInt(wms.getPartiallyReceivedCount()));
        response.setPendingWmsOperationCount(defaultInt(wms.getPendingWmsOperationCount()));
        response.setUnfinishedReceiptRelationCount(unfinishedReceiptRelationCount);
        List<String> blocking = new ArrayList<>();
        if (pendingSagaCount > 0) {
            blocking.add("ERP_DISPATCH");
        }
        if (wms.getBlockingItems() != null) {
            blocking.addAll(wms.getBlockingItems());
        }
        if (unfinishedReceiptRelationCount > 0) {
            blocking.add("ERP_RECEIPT_RELATION");
        }
        response.setMoreBlockingItemFlag(
                blocking.size() > 100 || Boolean.TRUE.equals(wms.getMoreBlockingItemFlag()));
        response.setBlockingItems(blocking.size() > 100 ? blocking.subList(0, 100) : blocking);
        response.setCheckedAt(LocalDateTime.now());
        return response;
    }

    /** 调用 WMS 在途事实接口；任何不完整响应都按不可关闭处理。 */
    private WmsTransitDisableCheckRespDto callTransitRemote(Long orgId) {
        try {
            WmsTransitDisableCheckReqDto request = new WmsTransitDisableCheckReqDto();
            request.setOrgId(orgId);
            BaseResult<WmsTransitDisableCheckRespDto> result =
                    remoteWmsQueryService.checkInTransitDisable(request);
            if (result == null || !result.isSuccess() || !completeTransitRemote(orgId, result.getData())) {
                throw new ServiceException(WmsErrorCode.IN_TRANSIT_DISABLE_BLOCKED);
            }
            return result.getData();
        } catch (RuntimeException exception) {
            log.warn("WMS 在途关闭 Remote 检查失败，orgId={}", orgId, exception);
            throw new ServiceException(WmsErrorCode.IN_TRANSIT_DISABLE_BLOCKED, exception);
        }
    }

    /** 在途 Remote 必须返回完整数量和计数，未知状态不能视为可关闭。 */
    private boolean completeTransitRemote(Long orgId, WmsTransitDisableCheckRespDto response) {
        return response != null && orgId.equals(response.getOrgId())
                && response.getCanDisable() != null
                && response.getActiveInTransitCount() != null
                && response.getRemainingInTransitQty() != null
                && response.getPurchaseRemainingQty() != null
                && response.getProductionRemainingQty() != null
                && response.getOutsourcingRemainingQty() != null
                && response.getTransferRemainingQty() != null
                && response.getPartiallyReceivedCount() != null
                && response.getPendingWmsOperationCount() != null;
    }

    /** 将数量空值归一化为零。 */
    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /** 将计数空值归一化为零。 */
    private int defaultInt(Integer value) {
        return value == null ? 0 : value;
    }
}
