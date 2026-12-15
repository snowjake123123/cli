package com.huake.erp.wms.service.change;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.dao.WmsInQualityInspectionMapper;
import com.huake.erp.wms.entity.WmsInQualityInspection;
import com.huake.erp.wms.entity.WmsInQualityInspectionProduct;
import com.huake.erp.wms.service.WmsInQualityInspectionProductService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 入库检验单作废服务实现类 入库检验单上游来源只能是入库单 所以只需要入库单调用冻结和解冻即可
 *
 * @author xiaokang
 * @since 2024-11-13
 */
@Service
@Slf4j
public class WmsInQualityInspectionChangeService extends ServiceImpl<WmsInQualityInspectionMapper, WmsInQualityInspection> {
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsInQualityInspectionProductService wmsInQualityInspectionProductService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 入库检验单冻结
     *
     * @param orderIdList 入库单ids
     */
    @Transactional(rollbackFor = Exception.class)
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
    @Transactional(rollbackFor = Exception.class)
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
    @Transactional(rollbackFor = Exception.class)
    public void changeOrder(Set<Long> orderIdList, List<MessagePushParamVo> pushList, BizOrderChangeParamVo param, String changeSourceBillType) {
        log.info("入库检验单变更处理 orderIdList = {}", orderIdList);
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        List<WmsInQualityInspection> inQualityInspections = list(new LambdaQueryWrapper<WmsInQualityInspection>()
                .in(WmsInQualityInspection::getSourceBillId, orderIdList));
        if (CollUtil.isEmpty(inQualityInspections)) {
            return;
        }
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
        List<Long> idList = inQualityInspections.stream().map(WmsInQualityInspection::getInspectionId).toList();
        removeByIds(idList);
        wmsInQualityInspectionProductService.remove(new LambdaQueryWrapper<WmsInQualityInspectionProduct>()
                .in(WmsInQualityInspectionProduct::getInspectionId, idList));
        wmsOrderTraceService.delete(idList);
        wmsOrderRemarkService.delete(idList);
        Locale locale = UserLocaleContextHolder.getLocale();
        Integer billTypeValue = BizSourceBillTypeEnum.IN_QUALITY_INSPECTION.getValue();
        String billType = i18nConverter.convertConstant(billTypeValue, locale);
        buildMsgList(pushList, inQualityInspections, MessageKeyEnum.ORDER_DELETE_MSG, billTypeValue, billType, param, changeSourceBillType);

    }

    private void buildMsgList(List<MessagePushParamVo> pushList,
                              List<WmsInQualityInspection> inQualityInspections,
                              MessageKeyEnum messageKeyEnum,
                              Integer billTypeValue,
                              String billType, BizOrderChangeParamVo param, String changeSourceBillType) {
        Map<Long, List<WmsInQualityInspection>> userOrderMap = inQualityInspections.stream()
                .collect(Collectors.groupingBy(WmsInQualityInspection::getInspectorId));
        userOrderMap.forEach((userId, orders) -> {
            String joined = CollUtil.join(orders.stream()
                    .map(WmsInQualityInspection::getInspectionCode).toList(), StrPool.COMMA);
            Object[] contentParams = {param.getPreparedName(), changeSourceBillType, param.getSourceOrderCode(),
                    billType, joined};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(CollUtil.toList(userId));
            pushParam.setBodyParam(bodyParam);
            List<MessageJumpParamVo> messageJumpParamVos = new ArrayList<>();
            messageJumpParamVos.add(new MessageJumpParamVo(param.getSourceOrderId(),
                    param.getSourceOrderType(), param.getSourceOrderCode(), param.getPreparedBy()));
            if (messageKeyEnum.getMsgKey().equals(MessageKeyEnum.ORDER_CHANGE_MSG.getMsgKey())) {
                orders.forEach(o -> messageJumpParamVos.add(new MessageJumpParamVo(o.getInspectionId(),
                        billTypeValue, o.getInspectionCode(), o.getInspectorId())));
            }
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            pushList.add(new MessagePushParamVo(messageKeyEnum, pushParam));
        });
    }
}
