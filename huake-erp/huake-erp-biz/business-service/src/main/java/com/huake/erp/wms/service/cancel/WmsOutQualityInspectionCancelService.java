package com.huake.erp.wms.service.cancel;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.resp.MessageBillResp;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.dao.WmsOutQualityInspectionMapper;
import com.huake.erp.wms.dao.WmsOutQualityInspectionProductMapper;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.service.WmsOutQualityInspectionService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


/**
 * 出库检验单作废服务实现类 出库检验单上游来源只能是出库单 所以只需要出库单调用冻结和解冻即可
 *
 * @author kimi
 * @since 2024-11-18
 */
@Service
@Slf4j
public class WmsOutQualityInspectionCancelService extends ServiceImpl<WmsOutQualityInspectionMapper, WmsOutQualityInspection> {
    @Resource
    private WmsOutQualityInspectionProductMapper productMapper;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsOutQualityInspectionService wmsOutQualityInspectionService;

    /**
     * 出库检验单冻结
     *
     * @param packingIds 拣配包装单ids
     */
    public void freezeOrder(List<Long> packingIds) {
        log.info("出库检验单冻结 packingIds = {}", packingIds);
        if (CollUtil.isEmpty(packingIds)) {
            return;
        }
        List<WmsOutQualityInspectionProduct> inspectionProducts = productMapper.selectList(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getSourceBillId, packingIds));
        if (CollUtil.isEmpty(inspectionProducts)) {
            return;
        }
        LambdaUpdateWrapper<WmsOutQualityInspection> orderUpdateWrapper = new LambdaUpdateWrapper<WmsOutQualityInspection>()
                .set(WmsOutQualityInspection::getOrderFreezeStatus, true)
                .in(WmsOutQualityInspection::getInspectionId, inspectionProducts.stream().map(WmsOutQualityInspectionProduct::getInspectionId).toList());
        super.update(orderUpdateWrapper);
    }


    /**
     * 出库检验单解冻
     *
     * @param packingIds 拣配包装单ids
     */
    public void unFreezeOrder(List<Long> packingIds) {
        log.info("出库检验单解冻 packingIds = {}", packingIds);
        if (CollUtil.isEmpty(packingIds)) {
            return;
        }
        List<WmsOutQualityInspectionProduct> inspectionProducts = productMapper.selectList(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getSourceBillId, packingIds));
        if (CollUtil.isEmpty(inspectionProducts)) {
            return;
        }
        LambdaUpdateWrapper<WmsOutQualityInspection> orderUpdateWrapper = new LambdaUpdateWrapper<WmsOutQualityInspection>()
                .set(WmsOutQualityInspection::getOrderFreezeStatus, false)
                .in(WmsOutQualityInspection::getInspectionId, inspectionProducts.stream().map(WmsOutQualityInspectionProduct::getInspectionId).toList());

        super.update(orderUpdateWrapper);
    }


    /**
     * 出库检验单作废
     *
     * @param wmsPackingBases 拣配包装单
     * @param operateTypeEnum 操作类型
     */
    public void cancelOrder(List<WmsPackingBase> wmsPackingBases, BizOrderOperateTypeEnum operateTypeEnum) {
        List<Long> packingIds = wmsPackingBases.stream().map(WmsPackingBase::getPackingId).collect(Collectors.toList());
        log.info("出库检验单作废 packingIds = {} operateTypeEnum = {}", packingIds, operateTypeEnum);
        if (CollUtil.isEmpty(packingIds)) {
            return;
        }
        List<WmsOutQualityInspectionProduct> inspectionProducts = productMapper.selectList(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getSourceBillId, packingIds));
        if (CollUtil.isEmpty(inspectionProducts)) {
            return;
        }
        List<WmsOutQualityInspection> outQualityInspections = list(new LambdaQueryWrapper<WmsOutQualityInspection>()
                .in(WmsOutQualityInspection::getInspectionId, inspectionProducts.stream().map(WmsOutQualityInspectionProduct::getInspectionId).toList()));
        // 待审核的 取消审核
        List<Long> pendingIds = outQualityInspections.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsOutQualityInspection::getInspectionId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<WmsOutQualityInspection>()
                    .set(WmsOutQualityInspection::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(WmsOutQualityInspection::getInspectionId, pendingIds));
        }
        LambdaUpdateWrapper<WmsOutQualityInspection> orderUpdateWrapper = new LambdaUpdateWrapper<WmsOutQualityInspection>()
                .set(WmsOutQualityInspection::getInspectionStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(WmsOutQualityInspection::getInspectionId, inspectionProducts.stream().map(WmsOutQualityInspectionProduct::getInspectionId).toList());
        super.update(orderUpdateWrapper);
    }

    /**
     * 批量作废 (委外订单发起的流程处理)
     *
     * @param sourceOrderIds  源单ids
     * @param operateTypeEnum 操作类型
     */
    public void doCancelOrder(List<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum) {
        log.info("PmOutsourcingOutboundCancelService::updateEntryCancel: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<WmsOutQualityInspectionProduct> inspectionProducts = productMapper.selectList(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(inspectionProducts)) {
            return;
        }
        LambdaQueryWrapper<WmsOutQualityInspection> queryWrapper = new LambdaQueryWrapper<WmsOutQualityInspection>()
                .in(WmsOutQualityInspection::getInspectionId, inspectionProducts.stream().map(WmsOutQualityInspectionProduct::getInspectionId).toList());
        if (operateTypeEnum.isClose()) {
            queryWrapper.ne(WmsOutQualityInspection::getInspectionStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }

        List<WmsOutQualityInspection> outQualityInspections = list(queryWrapper);
        if (CollUtil.isEmpty(outQualityInspections)) {
            return;
        }
        // 待审核的 取消审核
        List<Long> pendingIds = outQualityInspections.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsOutQualityInspection::getInspectionId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<WmsOutQualityInspection>()
                    .set(WmsOutQualityInspection::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(WmsOutQualityInspection::getInspectionId, pendingIds));
        }

        List<Long> inspectionIdList = outQualityInspections.stream().map(item -> item.getInspectionId()).toList();
        LambdaUpdateWrapper<WmsOutQualityInspection> orderUpdateWrapper = new LambdaUpdateWrapper<WmsOutQualityInspection>()
                .set(WmsOutQualityInspection::getInspectionStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(WmsOutQualityInspection::getInspectionId, inspectionIdList);
        super.update(orderUpdateWrapper);
    }

    /**
     * 根据拣配包装单ID删除出库检验单
     *
     * @param packingIds          拣配包装单ID列表
     * @param messageBillRespList 消息单列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void doRevokeByPackingIds(List<Long> packingIds, List<MessageBillResp> messageBillRespList) {
        log.info("根据拣配包装单ID删除出库检验单 packingIds = {}", packingIds);
        if (CollUtil.isEmpty(packingIds)) {
            return;
        }

        // 查询关联的出库检验单产品记录
        List<WmsOutQualityInspectionProduct> inspectionProducts = productMapper.selectList(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getSourceBillId, packingIds));
        if (CollUtil.isEmpty(inspectionProducts)) {
            return;
        }

        // 获取出库检验单ID集合
        List<Long> inspectionIds = inspectionProducts.stream()
                .map(WmsOutQualityInspectionProduct::getInspectionId)
                .distinct()
                .collect(Collectors.toList());

        // 获取出库检验单id信息
        List<WmsOutQualityInspection> wmsOutQualityInspections = listByIds(inspectionIds);

        // 出库检验单删除
        wmsOutQualityInspectionService.removeByOutQualityInspectionIdList(inspectionIds);

        wmsOutQualityInspections.forEach(inspection -> messageBillRespList.add(
                new MessageBillResp(BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET.getValue(), inspection.getInspectorId(), inspection.getInspectionCode())));
    }

    public void deleteOutQualityInspectionBySourceInfo(Long sourceOrderId) {
        doRevokeByPackingIds(Collections.singletonList(sourceOrderId), new ArrayList<>());
    }
}
