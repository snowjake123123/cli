package com.huake.erp.wms.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.MessageChangeUtil;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.dao.WmsOutQualityInspectionMapper;
import com.huake.erp.wms.dao.WmsOutQualityInspectionProductMapper;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.service.WmsOutQualityInspectionProductService;
import com.huake.erp.wms.service.WmsOutQualityInspectionService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 出库检验单变更服务类
 *
 * @author heyangyang
 * @since 2026-03-13
 */

@Service
@Slf4j
public class WmsOutQualityInspectionChangeService extends ServiceImpl<WmsOutQualityInspectionMapper, WmsOutQualityInspection> {

    @Resource
    private WmsOutQualityInspectionProductService wmsOutQualityInspectionProductService;
    @Resource
    private WmsOutQualityInspectionService wmsOutQualityInspectionService;
    @Resource
    private WmsOutQualityInspectionProductMapper productMapper;
    @Resource
    private ProcessOperation processOperation;

    /**
     * 出库检验单冻结
     *
     * @param packingIds 拣配包装单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(List<Long> packingIds) {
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
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(List<Long> packingIds) {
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
     * 根据拣配包装单id集合删除出库检验单
     *
     * @param packageIdList 出库检验单id
     * @param pushList      需要发送的消息
     * @param param         变更参数信息
     */
    public void removeByPackageId(List<Long> packageIdList, List<MessagePushParamVo> pushList, BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(packageIdList)) {
            return;
        }

        LambdaQueryWrapper<WmsOutQualityInspectionProduct> wrapper = new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getSourceBillId, packageIdList);
        List<WmsOutQualityInspectionProduct> list = wmsOutQualityInspectionProductService.list(wrapper);

        if (CollUtil.isEmpty(list)) {
            return;
        }
        List<Long> removeInspectionIdList = list.stream().map(WmsOutQualityInspectionProduct::getInspectionId).distinct().toList();
        // 流程数据处理
        LambdaQueryWrapper<WmsOutQualityInspection> inspectionWrapper = new LambdaQueryWrapper<WmsOutQualityInspection>()
                .in(WmsOutQualityInspection::getInspectionId, removeInspectionIdList);
        List<WmsOutQualityInspection> inspectionList = list(inspectionWrapper);
        handlerProcess(inspectionList);
        // 删除单据数据
        wmsOutQualityInspectionService.removeByOutQualityInspectionIdList(removeInspectionIdList);
        // 组装删除信息
        pushList.addAll(handlerDelPushMsg(inspectionList, param));
    }

    /**
     * 流程数据处理：执行中的撤回流程、已完成的作废流程
     *
     * @param inspectionList 要删除的数据
     */
    private void handlerProcess(List<WmsOutQualityInspection> inspectionList) {
        if (CollUtil.isEmpty(inspectionList)) {
            return;
        }

        // 已完成的弃用流程
        List<Long> completedIdList = inspectionList.stream().filter(inspection -> Objects.equals(inspection.getInspectionStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(WmsOutQualityInspection::getInspectionId).toList();
        for (Long inspectionId : completedIdList) {
            processOperation.disable(inspectionId);
        }

        // 执行中的撤回流程
        List<Long> processExecuteIdList = inspectionList.stream().filter(inspection -> Objects.equals(inspection.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsOutQualityInspection::getInspectionId).toList();
        processOperation.batchCancel(processExecuteIdList);
    }

    /**
     * 组装需要发送的删除消息
     *
     * @param inspectionList 出库检验单集合
     * @param param          销售订单变更信息
     * @return 需要发送的消息
     */
    private List<MessagePushParamVo> handlerDelPushMsg(List<WmsOutQualityInspection> inspectionList, BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(inspectionList)) {
            return Lists.newArrayList();
        }
        Map<Long, List<WmsOutQualityInspection>> applicationCancelMap =
                inspectionList.stream().collect(Collectors.groupingBy(WmsOutQualityInspection::getInspectorId));
        return MessageChangeUtil.getMessageDelPush(param, applicationCancelMap,
                WmsOutQualityInspection::getInspectionCode, BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET);
    }

}
