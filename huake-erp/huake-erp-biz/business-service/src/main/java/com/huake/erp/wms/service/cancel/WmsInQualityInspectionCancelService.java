package com.huake.erp.wms.service.cancel;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.dao.WmsInQualityInspectionMapper;
import com.huake.erp.wms.entity.WmsInQualityInspection;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;


/**
 * 入库检验单作废服务实现类 入库检验单上游来源只能是入库单 所以只需要入库单调用冻结和解冻即可
 *
 * @author xiaokang
 * @since 2024-11-13
 */
@Service
@Slf4j
public class WmsInQualityInspectionCancelService extends ServiceImpl<WmsInQualityInspectionMapper, WmsInQualityInspection> {
    @Resource
    private ProcessOperation processOperation;

    /**
     * 入库检验单冻结
     *
     * @param orderIdList 入库单ids
     */
    public void freezeOrder(List<Long> orderIdList) {
        log.info("入库检验单冻结 orderIdList = {}", orderIdList);
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        LambdaUpdateWrapper<WmsInQualityInspection> orderUpdateWrapper = new LambdaUpdateWrapper<WmsInQualityInspection>()
                .set(WmsInQualityInspection::getOrderFreezeStatus, true)
                .in(WmsInQualityInspection::getSourceBillId, orderIdList);
        super.update(orderUpdateWrapper);
    }


    /**
     * 入库检验单解冻
     *
     * @param orderIdList 入库单ids
     */
    public void unFreezeOrder(List<Long> orderIdList) {
        log.info("入库检验单解冻 orderIdList = {}", orderIdList);
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        LambdaUpdateWrapper<WmsInQualityInspection> orderUpdateWrapper = new LambdaUpdateWrapper<WmsInQualityInspection>()
                .set(WmsInQualityInspection::getOrderFreezeStatus, false)
                .in(WmsInQualityInspection::getSourceBillId, orderIdList);
        super.update(orderUpdateWrapper);
    }


    /**
     * 入库检验单作废
     *
     * @param orderIdList 入库单ids
     */
    public void cancelOrder(List<Long> orderIdList) {
        log.info("入库检验单作废 orderIdList = {}", orderIdList);
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        List<WmsInQualityInspection> inQualityInspections = list(new LambdaQueryWrapper<WmsInQualityInspection>()
                .in(WmsInQualityInspection::getSourceBillId, orderIdList));
        // 待审核的 取消审核
        List<Long> pendingIds = inQualityInspections.stream()
                .filter(item -> Objects.equals(item.getApprovalStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsInQualityInspection::getInspectionId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<WmsInQualityInspection>()
                    .set(WmsInQualityInspection::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(WmsInQualityInspection::getInspectionId, pendingIds));
        }
        LambdaUpdateWrapper<WmsInQualityInspection> orderUpdateWrapper = new LambdaUpdateWrapper<WmsInQualityInspection>()
                .set(WmsInQualityInspection::getInspectionStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(WmsInQualityInspection::getSourceBillId, orderIdList);
        super.update(orderUpdateWrapper);
    }


}
