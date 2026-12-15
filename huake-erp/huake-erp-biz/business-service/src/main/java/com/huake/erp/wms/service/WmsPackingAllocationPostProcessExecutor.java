package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.dao.WmsPackingAllocationPostProcessMapper;
import com.huake.erp.wms.entity.WmsPackingAllocationPostProcess;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.enums.WmsCheckStatusEnum;
import com.huake.erp.wms.enums.WmsPackingStatusEnum;
import com.huake.erp.wms.service.cancel.WmsOutQualityInspectionCancelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;

/**
 * 拣配包装分配后处理事务执行器。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Slf4j
@Service
public class WmsPackingAllocationPostProcessExecutor {

    private static final int STATUS_COMPLETED = 1;

    @Resource
    private WmsPackingAllocationPostProcessMapper postProcessMapper;
    @Resource
    private WmsPackingProductService packingProductService;
    @Resource
    private WmsPackingParcelGroupService packingParcelGroupService;
    @Resource
    private WmsOutQualityInspectionCancelService inspectionCancelService;
    @Resource
    private WmsPackingBaseService packingBaseService;
    @Resource
    private WmsPackingOperationLockService packingOperationLockService;
    @Resource
    private PackingPickSagaService packingPickSagaService;

    /**
     * 在一个本地事务内删除旧包裹、重置产品行打包状态、作废出库检验单并完成任务。
     *
     * <p>换配成功后包裹与检验单基于旧分配事实作废；产品行打包状态与包装数量同步归零，
     * 与"必须全打包且打包数量等于发货数量"的提交校验保持数据自洽。</p>
     *
     * @param taskId 后处理记录 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void execute(Long taskId) {
        log.info("开始执行拣配换配后处理，taskId={}", taskId);
        // 1. 先读取任务身份并获取拣配单锁，再获取任务行锁，统一动作 5/7 的加锁顺序。
        WmsPackingAllocationPostProcess task = postProcessMapper.selectById(taskId);
        if (task == null || STATUS_COMPLETED == task.getStatus()) {
            return;
        }
        WmsPackingBase packingBase = packingBaseService.getById(task.getPackingId());
        if (packingBase == null) {
            throw new ServiceException(WmsErrorCode.PACKING_NOT_EXIST);
        }
        packingOperationLockService.acquire(packingBase.getTenantId(), packingBase.getOrgId(), task.getPackingId());
        task = postProcessMapper.selectByIdForUpdate(taskId);
        if (task == null || STATUS_COMPLETED == task.getStatus()) {
            return;
        }
        if (packingPickSagaService.isPickActive(task.getPackingId())
                || !BizOrderStatusEnum.UN_COMPLETED.getValue()
                .equals(packingBaseService.getById(task.getPackingId()).getBillStatus())) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        // 2. 在同一事务内重置包裹、检验和打包状态，并完成后处理记录。
        List<WmsPackingProduct> products = packingProductService.list(
                new LambdaQueryWrapper<WmsPackingProduct>()
                        .eq(WmsPackingProduct::getPackingId, task.getPackingId()));
        packingParcelGroupService.deleteParcelsByGroups(products);
        products.forEach(product -> {
            product.setPackingStatus(WmsPackingStatusEnum.UN_PACKING.getValue());
            product.setPackingNum(BigDecimal.ZERO);
        });
        packingProductService.updateBatchById(products);
        inspectionCancelService.deleteOutQualityInspectionBySourceInfo(task.getPackingId());
        packingBaseService.update(new LambdaUpdateWrapper<WmsPackingBase>()
                .set(WmsPackingBase::getCheckStatus, WmsCheckStatusEnum.UN_INSPECTION.getValue())
                .eq(WmsPackingBase::getPackingId, task.getPackingId())
                .in(WmsPackingBase::getCheckStatus, WmsCheckStatusEnum.SUBMITTED_INSPECTION.getValue(),
                        WmsCheckStatusEnum.VERIFIED.getValue()));
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (postProcessMapper.markCompleted(task.getId(), user.getUserId(), System.currentTimeMillis()) != 1) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, task.getOperationId());
        }
        log.info("拣配包装换配后处理完成，operationId={}，packingId={}",
                task.getOperationId(), task.getPackingId());
    }
}
