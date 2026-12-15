package com.huake.erp.fms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoicingApplicationMapper;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.fms.entity.FmsInvoicingApplicationRelationOrderCard;
import com.huake.erp.fms.service.FmsInvoicingApplicationRelationOrderCardService;
import com.huake.erp.fms.service.FmsInvoicingApplicationService;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 开票申请单作废服务类
 *
 * @author heyangyang
 * @since 2024-11-13
 */
@Service
@Slf4j
public class FmsInvoicingApplicationCancelService extends ServiceImpl<FmsInvoicingApplicationMapper, FmsInvoicingApplication> {

    @Resource
    private ProcessOperation processOperation;
    @Resource
    private FmsOutputInvoiceCancelService outputInvoiceCancelService;
    @Resource
    private FmsInvoicingApplicationService invoicingApplicationService;
    @Resource
    private FmsInvoicingApplicationRelationOrderCardService invoicingOrderCancelService;

    /**
     * 冻结开票申请单信息
     *
     * @param saleId 内销订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Long saleId, Integer sourceOrderType) {
        // 从card里面查询关联的开票申请单
        List<FmsInvoicingApplicationRelationOrderCard> sourceBillCards = invoicingOrderCancelService.getCardInfosBySourceBillId(saleId, sourceOrderType);
        if (CollUtil.isNotEmpty(sourceBillCards)) {
            List<Long> applicationIds = sourceBillCards.stream().map(FmsInvoicingApplicationRelationOrderCard::getApplicationId).toList();
            List<FmsInvoicingApplication> fmsInvoicingApplications = baseMapper.selectList(new LambdaQueryWrapper<>(FmsInvoicingApplication.class)
                    .in(FmsInvoicingApplication::getApplicationId, applicationIds));
            if (CollUtil.isNotEmpty(fmsInvoicingApplications)) {
                List<Long> normalApplicationIds = fmsInvoicingApplications.stream().map(FmsInvoicingApplication::getApplicationId).toList();
                // 更改开票申请单的冻结状态
                LambdaUpdateWrapper<FmsInvoicingApplication> updateWrapper = new LambdaUpdateWrapper<FmsInvoicingApplication>()
                        .set(FmsInvoicingApplication::getOrderFreezeStatus, true)
                        .set(FmsInvoicingApplication::getUpdateTime, new Date())
                        .in(FmsInvoicingApplication::getApplicationId, normalApplicationIds);
                update(updateWrapper);

                // 更新 发票内容card内订单的冻结状态信息
                for (FmsInvoicingApplicationRelationOrderCard sourceBillCard : sourceBillCards) {
                    // 过滤已删除申请对应的card
                    if (!normalApplicationIds.contains(sourceBillCard.getApplicationId())) {
                        continue;
                    }
                    // 每次触发冻结，次数直接+1，不判断原有冻结状态
                    Integer freezeFrequency = Optional.ofNullable(sourceBillCard.getFreezeFrequency()).orElse(0);
                    freezeFrequency++;
                    sourceBillCard.setFreezeFrequency(freezeFrequency);
                    // 冻结次数大于0，isFreeze固定为1
                    sourceBillCard.setIsFreeze(freezeFrequency > 0 ? 1 : 0);
                }
                invoicingOrderCancelService.updateBatchById(sourceBillCards);
            }
        }

        // 处理销项发票作废相关逻辑
        outputInvoiceCancelService.freezeOrder(saleId, sourceOrderType);

    }

    /**
     * 解冻开票申请单信息
     *
     * @param saleId 内销订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Long saleId, Integer sourceOrderType) {
        // 从card里面查询关联的开票申请单
        List<FmsInvoicingApplicationRelationOrderCard> sourceBillCards = invoicingOrderCancelService.getCardInfosBySourceBillId(saleId, sourceOrderType);
        if (CollUtil.isNotEmpty(sourceBillCards)) {
            // 更新 发票内容card内订单的冻结状态信息
            for (FmsInvoicingApplicationRelationOrderCard sourceBillCard : sourceBillCards) {
                // 每次触发冻结，次数直接-1，不判断原有冻结状态
                Integer freezeFrequency = Optional.ofNullable(sourceBillCard.getFreezeFrequency()).orElse(0);
                if (freezeFrequency > 0) {
                    freezeFrequency--;
                }
                sourceBillCard.setFreezeFrequency(freezeFrequency);
                // 冻结次数
                sourceBillCard.setIsFreeze(freezeFrequency > 0 ? 1 : 0);
            }
            invoicingOrderCancelService.updateBatchById(sourceBillCards);

            // 获取到所有关联的cardId
            List<Long> applicationIds = sourceBillCards.stream().map(FmsInvoicingApplicationRelationOrderCard::getApplicationId).toList();

            List<FmsInvoicingApplication> fmsInvoicingApplications = baseMapper.selectByIds(applicationIds);
            if (CollUtil.isNotEmpty(fmsInvoicingApplications)) {
                List<Long> normalApplicationIds = fmsInvoicingApplications.stream().map(FmsInvoicingApplication::getApplicationId).toList();
                // 查询出当前整成申请单的所有卡片
                List<FmsInvoicingApplicationRelationOrderCard> orderCards = invoicingOrderCancelService.getFmsInvoicingOrderCardByApplication(normalApplicationIds);
                // 过滤内部卡片仍然冻结的开票申请单
                List<Long> stillFreezeAppIdList = orderCards.stream()
                        .filter(card -> Objects.equals(card.getIsFreeze(), 1))
                        .map(FmsInvoicingApplicationRelationOrderCard::getApplicationId)
                        .distinct()
                        .toList();

                // 需要解除主表冻结：normalApplicationIds 排除掉还有冻结卡片的申请
                List<Long> needUnFreezeAppIds = normalApplicationIds.stream()
                        .filter(appId -> !stillFreezeAppIdList.contains(appId))
                        .toList();
                if (CollUtil.isNotEmpty(needUnFreezeAppIds)) {
                    // 更改开票申请单的冻结状态
                    LambdaUpdateWrapper<FmsInvoicingApplication> updateWrapper = new LambdaUpdateWrapper<FmsInvoicingApplication>()
                            .set(FmsInvoicingApplication::getOrderFreezeStatus, false)
                            .set(FmsInvoicingApplication::getUpdateTime, new Date())
                            .in(FmsInvoicingApplication::getApplicationId, needUnFreezeAppIds);
                    update(updateWrapper);
                }
            }
        }

        // 销项发票处理
        outputInvoiceCancelService.unFreezeOrder(saleId, sourceOrderType);
    }

    /**
     * 作废开票申请单
     *
     * @param saleId      内销订单id
     * @param operateType 操作类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(Long saleId, Integer saleOrderType, BizOrderOperateTypeEnum operateType, String operateName) {
        // 作废：逻辑
        // 1. 源单打标【作废】标志
        // 2. 如果本单所有卡片关联源单都有作废标志，则本单物理删除，
        // 2.1如果生成了下游销项发票，则同步删除对应的未开票的销项发票
        // 2.2 若生成了下游销项发票，且销项发票部分开票/全部开票，则再销项发票基础类打【异常标】，关联卡片同步打【作废】

        // 撤回逻辑：
        // 1. 源单打标【撤回】标志

        // 查询出本次需要作废的单据
        // 从card里面查询关联的开票申请单
        List<FmsInvoicingApplicationRelationOrderCard> sourceBillCards = invoicingOrderCancelService.getCardInfosBySourceBillId(saleId, saleOrderType);
        if (CollUtil.isNotEmpty(sourceBillCards)) {
            // 更新 发票内容card内订单的冻结状态信息
            if (operateType.equals(BizOrderOperateTypeEnum.CANCEL)) {
                invoicingOrderCancelService.cancelRelationOrderCard(saleId, saleOrderType, BizOrderIsCancelEnum.CANCEL.getValue());

                // 获取到所有关联的cardId
                List<Long> applicationIds = sourceBillCards.stream().map(FmsInvoicingApplicationRelationOrderCard::getApplicationId).toList();
                if (CollUtil.isNotEmpty(applicationIds)) {
                    // 根据申请单id获取到所有的申请单信息
                    List<FmsInvoicingApplicationRelationOrderCard> orderCards = invoicingOrderCancelService.getFmsInvoicingOrderCardByApplication(applicationIds);
                    Map<Long, List<FmsInvoicingApplicationRelationOrderCard>> applicationOrderCardsMap = orderCards.stream()
                            .collect(Collectors.groupingBy(FmsInvoicingApplicationRelationOrderCard::getApplicationId));
                    List<Object> needDeletedApplicationIds = new ArrayList<>();
                    for (Map.Entry<Long, List<FmsInvoicingApplicationRelationOrderCard>> longListEntry : applicationOrderCardsMap.entrySet()) {
                        List<FmsInvoicingApplicationRelationOrderCard> value = longListEntry.getValue();
                        long count = value.stream().filter(item -> Objects.equals(item.getIsCancel(), BizOrderIsCancelEnum.CANCEL.getValue())).count();
                        if (count == value.size()) {
                            needDeletedApplicationIds.add(longListEntry.getKey());
                        }
                    }
                    // 删除申请单
                    if (CollUtil.isNotEmpty(needDeletedApplicationIds)) {
                        baseMapper.deleteByIds(needDeletedApplicationIds);
                    }
                }
            } else if (operateType.equals(BizOrderOperateTypeEnum.REVOKE)) {
                invoicingOrderCancelService.revokeRelationOrderCard(saleId, saleOrderType);
            }
        }

        // 销项发票作废相关逻辑
        outputInvoiceCancelService.cancelOrder(saleId, saleOrderType, operateType, operateName);
    }


    /**
     * 源销售单据关闭后的开票申请单业务处理
     *
     * @param saleId 销售订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCloseOrder(Long saleId, Integer saleOrderType, String createName) {
        // 1. 关联单据打上【关闭】标志即可
        List<FmsInvoicingApplicationRelationOrderCard> sourceBillCards = invoicingOrderCancelService.getCardInfosBySourceBillId(saleId, saleOrderType);
        for (FmsInvoicingApplicationRelationOrderCard sourceBillCard : sourceBillCards) {
            sourceBillCard.setIsCancel(BizOrderIsCancelEnum.CLOSE.getValue());
        }
        invoicingOrderCancelService.updateBatchById(sourceBillCards);

        // 销项发票处理：
        outputInvoiceCancelService.doCloseOrder(saleId, saleOrderType, createName);
    }

}
