package com.huake.erp.wms.service;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import com.huake.erp.wms.enums.WmsBillHandleStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 库存盘点单自动触发任务业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-24
 */
@Slf4j
@Service
public class WmsTakeStockBillAutoService {

    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private WmsInventoryProfitLossTransferService profitLossTransferService;

    /**
     * 盘点单审核驳回触发器
     *
     * @param formId 盘点单id
     * @return 是否成功
     */
    public PcsBizEventResult approveReject(Long formId) {
        takeStockBillService
                .update(new LambdaUpdateWrapper<WmsInventoryCheckBillBase>()
                .set(WmsInventoryCheckBillBase::getCheckState, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(WmsInventoryCheckBillBase::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(WmsInventoryCheckBillBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(WmsInventoryCheckBillBase::getUpdateTime, new Date())
                .eq(WmsInventoryCheckBillBase::getCheckId, formId));
        return PcsBizEventResult.success();
    }

    /**
     * 盈亏处理(审核通过自动生成其他出入单)
     *
     * @param formId 盘点单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult profitAndLossHandle(Long formId) {
        WmsInventoryCheckBillBase checkBillBase = takeStockBillService.getById(formId);
        if (WmsBillHandleStatusEnum.UNDISPOSED.getVal().equals(checkBillBase.getIsGenerate())) {
            BaseResult<Object> result = profitLossTransferService.transfer(formId);
            if (result.isSuccess()) {
                takeStockBillService
                        .update(new LambdaUpdateWrapper<WmsInventoryCheckBillBase>()
                        .eq(WmsInventoryCheckBillBase::getCheckId, formId)
                        .set(WmsInventoryCheckBillBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                        .set(WmsInventoryCheckBillBase::getUpdateTime, new Date())
                        .set(WmsInventoryCheckBillBase::getIsGenerate, WmsBillHandleStatusEnum.PROCESSED.getVal()));
                return PcsBizEventResult.success();
            }
            return PcsBizEventResult.fail(result.errorCode());
        }
        return PcsBizEventResult.success();
    }

    /**
     * 盘点单审核通过后按固定顺序结束保护并处理盈亏
     *
     * @param formId 盘点单id
     * @return PcsBizEventResult
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approve(Long formId) {
        WmsInventoryCheckBillBase checkBillBase = takeStockBillService.getById(formId);
        if (ObjectUtil.isNull(checkBillBase)) {
            log.error("盘点单{}审核触发业务异常:原单不存在！", formId);
            return PcsBizEventResult.fail(WmsErrorCode.E44465, String.valueOf(formId));
        }
        // 审核回调的顺序必须固定：先完成单据状态，再结束 WMS 保护，最后生成盈亏单据。
        takeStockBillService
                .update(new LambdaUpdateWrapper<WmsInventoryCheckBillBase>()
                        .set(WmsInventoryCheckBillBase::getCheckState, BizOrderStatusEnum.COMPLETED.getValue())
                        .set(WmsInventoryCheckBillBase::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                        .set(WmsInventoryCheckBillBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                        .set(WmsInventoryCheckBillBase::getUpdateTime, new Date())
                        .eq(WmsInventoryCheckBillBase::getCheckId, formId));
        try {
            takeStockBillService.endStocktakeGuard(checkBillBase, NumberConstants.INTEGER_ONE);
        } catch (Exception e) {
            log.error("盘点单{}审核通过结束盘点保护失败", formId, e);
            throw e;
        }
        // 释放锁
        String key = RedisLockKeyEnum.TAKE_STOCK_BILL.getRealKey(checkBillBase.getOrgId(), formId);
        if (RedisUtil.hasKey(key) && (!RedisUtil.delete(key))) {
            return PcsBizEventResult.fail(WmsErrorCode.E44466, checkBillBase.getPlanName());
        }
        // 盈亏处理必须放在结束盘点保护之后，避免盘点单仍处于活动保护时写入盈亏库存。
        return profitAndLossHandle(formId);
    }

}
