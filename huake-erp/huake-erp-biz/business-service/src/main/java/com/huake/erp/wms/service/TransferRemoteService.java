package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.wms.api.dto.AllocationCancelReqDto;
import com.huake.erp.wms.api.dto.AllocationCancelRespDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmRespDto;
import com.huake.erp.wms.api.dto.AllocationCandidatePageReqDto;
import com.huake.erp.wms.api.dto.AllocationCandidatePageRespDto;
import com.huake.erp.wms.api.dto.InTransitInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryRespDto;
import com.huake.erp.wms.api.dto.OperationResultReqDto;
import com.huake.erp.wms.api.dto.OperationResultRespDto;
import com.huake.erp.wms.api.dto.ReservationReleaseReqDto;
import com.huake.erp.wms.api.dto.ReservationReleaseRespDto;
import com.huake.erp.wms.api.dto.ReserveAndDetailAllocateReqDto;
import com.huake.erp.wms.api.dto.ReserveAndDetailAllocateRespDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmReqDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.function.Supplier;

/**
 * 调拨出库、调拨入库的 WMS 同步远程调用。
 *
 * <p>同步写调用异常时复用原 operationId 查询首次处理结果，避免 WMS 已成功但 ERP 因超时重复写库存。</p>
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Service
public class TransferRemoteService {

    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;

    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;

    /**
     * 批量查询调拨在途
     *
     * @param request 在途批量查询条件
     * @return 在途列表
     */
    public List<InTransitInventoryRespDto> queryInTransit(InTransitInventoryBatchQueryReqDto request) {
        return assertSuccess(remoteWmsQueryService.inTransitInventoryBatchQuery(request));
    }

    /**
     * 调拨入库确认实收并冲减调拨在途
     *
     * @param request 收货请求
     * @return 收货结果
     */
    public InboundReceiptConfirmRespDto confirmReceipt(WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request) {
        return executeWrite(request, InboundReceiptConfirmRespDto.class,
                () -> remoteWmsOperateService.confirmReceipt(request));
    }

    /**
     * 调拨出库提交时占用并按指定仓库、仓位和批次分配
     *
     * @param request 占用分配请求
     * @return 占用分配结果
     */
    public ReserveAndDetailAllocateRespDto reserveAndAllocateDetail(
            WarehouseOperationReqDto<ReserveAndDetailAllocateReqDto> request) {
        return executeWrite(request, ReserveAndDetailAllocateRespDto.class,
                () -> remoteWmsOperateService.reserveAndAllocateDetail(request));
    }

    /**
     * 调拨出库审核通过时确认出库（扣减来源仓库存）
     *
     * @param request 出库请求
     * @return 出库结果
     */
    public ShipmentConfirmRespDto confirmShipment(WarehouseOperationReqDto<ShipmentConfirmReqDto> request) {
        return executeWrite(request, ShipmentConfirmRespDto.class,
                () -> remoteWmsOperateService.confirmShipment(request));
    }

    /**
     * 调拨出库审核通过时按货源行形成调拨在途
     *
     * @param request 在途形成请求
     * @return 在途形成结果
     */
    public InTransitInventoryCreateRespDto formInTransit(WarehouseOperationReqDto<InTransitInventoryCreateReqDto> request) {
        return executeWrite(request, InTransitInventoryCreateRespDto.class,
                () -> remoteWmsOperateService.formInTransit(request));
    }

    /**
     * 调拨出库驳回或取消提交时取消未拣货分配
     *
     * @param request 取消分配请求
     * @return 取消分配结果
     */
    public AllocationCancelRespDto cancelAllocation(WarehouseOperationReqDto<AllocationCancelReqDto> request) {
        return executeWrite(request, AllocationCancelRespDto.class,
                () -> remoteWmsOperateService.cancelAllocation(request));
    }

    /**
     * 调拨出库驳回或取消提交时释放占用
     *
     * @param request 释放占用请求
     * @return 释放占用结果
     */
    public ReservationReleaseRespDto releaseReservation(WarehouseOperationReqDto<ReservationReleaseReqDto> request) {
        return executeWrite(request, ReservationReleaseRespDto.class,
                () -> remoteWmsOperateService.releaseReservation(request));
    }

    /**
     * 调拨出库来源仓可调拨 SKU、仓位、批次候选分页
     *
     * @param request 候选查询条件
     * @return 候选分页
     */
    public Page<AllocationCandidatePageRespDto> allocationCandidatePage(
            AllocationCandidatePageReqDto request) {
        return assertSuccess(remoteWmsQueryService.allocationCandidatePage(request));
    }

    /**
     * 执行带幂等操作号的 WMS 写调用；调用异常时查询首次结果。
     *
     * @param request      写请求
     * @param responseType 动作响应类型
     * @param remoteCall   远程调用
     * @return 首次成功结果
     */
    private <T> T executeWrite(WarehouseOperationReqDto<?> request, Class<T> responseType,
                               Supplier<BaseResult<T>> remoteCall) {
        try {
            return assertSuccess(remoteCall.get());
        } catch (RuntimeException originalException) {
            T recovered = querySucceededResult(request.getOrgId(), request.getOperationId(), responseType);
            if (recovered != null) {
                return recovered;
            }
            throw originalException;
        }
    }

    /**
     * 查询已成功的 WMS 首次结果，未处理、失败或查询异常时交回原调用异常。
     */
    private <T> T querySucceededResult(Long orgId, String operationId, Class<T> responseType) {
        try {
            OperationResultReqDto request = new OperationResultReqDto();
            request.setOrgId(orgId);
            request.setOperationId(operationId);
            OperationResultRespDto result = assertSuccess(remoteWmsQueryService.getOperationResult(request));
            if (result == null || !Integer.valueOf(2).equals(result.getOperationStatus())
                    || result.getActionResult() == null) {
                return null;
            }
            return JSON.parseObject(JSON.toJSONString(result.getActionResult()), responseType);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    /**
     * 断言 WMS 调用成功，失败抛出稳定业务错误
     *
     * @param result WMS 返回结果
     * @return 成功结果数据
     */
    private <T> T assertSuccess(BaseResult<T> result) {
        if (result == null) {
            throw new ServiceException(new ErrorCodeModel(500, "WMS返回结果为空"));
        }
        if (!result.isSuccess()) {
            throw new ServiceException(new ErrorCodeModel(result.getCode(), result.getMsg()));
        }
        return result.getData();
    }

}
