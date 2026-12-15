package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.wms.api.dto.ReserveAllocatePickAndOutboundReqDto;
import com.huake.erp.wms.api.dto.StocktakeGuardStatusQueryReqDto;
import com.huake.erp.wms.api.dto.StocktakeGuardStatusRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import com.huake.erp.wms.dao.WmsOtherOutOrderMapper;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import com.huake.erp.wms.service.wms.WmsEntryRemoteService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 其他出库审批通过后的 WMS 出库与成本结转流程。
 *
 * @author kimi0614
 * @since 2026-08-18
 */
@Service
@Slf4j
public class WmsAutoOtherOutOrderService {
    @Resource
    private WmsOtherOutOrderMapper wmsOtherOutOrderMapper;
    @Resource
    private WmsOtherOutProductService wmsOtherOutProductService;
    @Resource
    private WmsOtherOutOperationService wmsOtherOutOperationService;
    @Resource
    private OtherOutboundSagaService otherOutboundSagaService;
    @Resource
    private WmsOtherOutOperationLockService operationLockService;
    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;

    /**
     * 审批通过后登记 WMS 实际出库、双账成本结转和 ERP 单据完成 Saga。
     *
     * @param formId 其他出库单 ID
     * @return 工作流业务执行结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedBusiness(Long formId) {
        WmsOtherOutOrder order = wmsOtherOutOrderMapper.selectOrder(formId);
        if (Objects.isNull(order)) {
            return PcsBizEventResult.fail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        operationLockService.acquire(order.getTenantId(), order.getOrgId(), order.getOtherId());
        order = wmsOtherOutOrderMapper.selectOrder(formId);
        if (Objects.isNull(order)) {
            return PcsBizEventResult.fail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        if (Objects.equals(order.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            log.info("其它出库已完成，重复审批回调幂等跳过，otherId={}", formId);
            return PcsBizEventResult.success();
        }
        List<WmsOtherOutProduct> products = wmsOtherOutProductService.getProductListByOrderId(formId);
        // 审批通过与动作 25 之间隔着审批流时长，期间建立的 WMS 盘点保护会让动作被拒导致单据卡执行中；
        // 登记前按 WMS 权威口径复查保护状态，保护中直接报错阻断，单据保持执行中可走取消提交复位后重提
        checkWmsStocktakeGuard(order);
        String operationId = "ERP-OTHER-OUT-RA-PO-" + order.getOtherId();
        // 单据日期被编辑回传截断为零点时补齐时分秒并回写，库存生效时间不再落在零点
        stampOtherOutEffectiveTime(order);
        WarehouseOperationReqDto<ReserveAllocatePickAndOutboundReqDto> request =
                wmsOtherOutOperationService.buildReserveAllocatePickAndOutboundRequest(
                        order, products, operationId);
        otherOutboundSagaService.registerOutbound(order, products, request);
        log.info("其它出库审批后已登记 Saga，otherId={}，businessType={}，operationId={}",
                formId, order.getBusinessType(), operationId);
        return PcsBizEventResult.success();
    }

    /**
     * 校验出库仓库在 WMS 侧不存在活动盘点保护。
     *
     * <p>实时查询 WMS 盘点保护（权威口径），保护中或查询结果异常时直接抛错阻断登记，
     * 不执行动作 25；此时 ERP 与 WMS 均无库存事实，单据保持执行中可取消提交后重新编辑提交。</p>
     *
     * @param order 其他出库单
     */
    private void checkWmsStocktakeGuard(WmsOtherOutOrder order) {
        StocktakeGuardStatusQueryReqDto query = new StocktakeGuardStatusQueryReqDto();
        query.setOrgId(order.getOrgId());
        query.setWarehouseId(order.getWarehouseId());
        BaseResult<StocktakeGuardStatusRespDto> result = remoteWmsOperateService.stocktakeGuardStatus(query);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(result == null
                    ? WmsErrorCode.E44394 : result.errorCode(), order.getWarehouseName());
        }
        if (Objects.equals(result.getData().getGuardStatus(), 0)) {
            throw new ServiceException(WmsErrorCode.E44394, order.getWarehouseName());
        }
    }

    /**
     * 其它出库单单据日期补齐时分秒并回写：新增时单据日期取当前时刻本已带时分秒，
     * 编辑保存会把前端日期粒度回传值落回零点；零点单据日期按“业务日期当天 +
     * 当前时分秒”回写单据，出库操作号按单据稳定，重复组装报文读取同一落库值。
     *
     * @param order 其它出库单
     */
    private void stampOtherOutEffectiveTime(WmsOtherOutOrder order) {
        Date stamped = WmsEntryRemoteService.ensureTimeOfDay(order.getBillDate());
        if (stamped == order.getBillDate()) {
            return;
        }
        order.setBillDate(stamped);
        wmsOtherOutOrderMapper.update(null, new LambdaUpdateWrapper<WmsOtherOutOrder>()
                .eq(WmsOtherOutOrder::getOtherId, order.getOtherId())
                .set(WmsOtherOutOrder::getBillDate, stamped));
    }
}
