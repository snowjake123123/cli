package com.huake.erp.fms.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.fms.dao.FmsInvoicingApplicationMapper;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.fms.entity.FmsInvoicingApplicationRelationOrderCard;
import com.huake.erp.fms.service.FmsInvoicingApplicationRelationOrderCardService;
import com.huake.erp.fms.service.FmsInvoicingApplicationService;
import com.huake.erp.fms.service.cancel.FmsInvoicingApplicationCancelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 订单变更-开票申请单数据处理
 *
 * @author heyangyang
 * @since 2026-03-13
 */

@Service
@Slf4j
public class FmsInvoicingApplicationChangeService extends ServiceImpl<FmsInvoicingApplicationMapper, FmsInvoicingApplication> {

    @Resource
    private FmsInvoicingApplicationCancelService fmsInvoicingApplicationCancelService;
    @Resource
    private FmsInvoicingApplicationService fmsInvoicingApplicationService;
    @Resource
    private FmsOutputInvoiceChangeService outputInvoiceChangeService;
    @Resource
    private FmsInvoicingApplicationRelationOrderCardService invoicingApplicationRelationOrderCardService;

    /**
     * 订单变更-冻结下游单据
     *
     * @param saleIds 订单id集合
     */
    public void freezeDownstream(Set<Long> saleIds, Integer sourceOrderType) {
        if (CollUtil.isEmpty(saleIds)) {
            return;
        }
        // 从card里面查询关联的开票申请单
        List<FmsInvoicingApplicationRelationOrderCard> sourceBillCards = invoicingApplicationRelationOrderCardService.getCardInfosBySourceBillIds(saleIds, sourceOrderType);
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
                invoicingApplicationRelationOrderCardService.updateBatchById(sourceBillCards);
            }
        }

        // 销项发票冻结
        outputInvoiceChangeService.freezeOrderForSaleChange(saleIds, sourceOrderType);
    }

    /**
     * 订单变更-解冻下游单据
     *
     * @param saleIds 订单id集合
     */
    public void unfreezeDownstream(Set<Long> saleIds, Integer sourceOrderType) {
        if (CollUtil.isEmpty(saleIds)) {
            return;
        }
        // 从card里面查询关联的开票申请单
        List<FmsInvoicingApplicationRelationOrderCard> sourceBillCards = invoicingApplicationRelationOrderCardService.getCardInfosBySourceBillIds(saleIds, sourceOrderType);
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
            invoicingApplicationRelationOrderCardService.updateBatchById(sourceBillCards);

            // 获取到所有关联的cardId
            List<Long> applicationIds = sourceBillCards.stream().map(FmsInvoicingApplicationRelationOrderCard::getApplicationId).toList();

            List<FmsInvoicingApplication> fmsInvoicingApplications = baseMapper.selectByIds(applicationIds);
            if (CollUtil.isNotEmpty(fmsInvoicingApplications)) {
                List<Long> normalApplicationIds = fmsInvoicingApplications.stream().map(FmsInvoicingApplication::getApplicationId).toList();
                // 查询出当前整成申请单的所有卡片
                List<FmsInvoicingApplicationRelationOrderCard> orderCards = invoicingApplicationRelationOrderCardService.getFmsInvoicingOrderCardByApplication(normalApplicationIds);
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

        outputInvoiceChangeService.unFreezeOrderForSaleChange(saleIds, sourceOrderType);
    }


    /**
     * 订单变更-开票申请单数据处理
     *
     * @param bizSaleChangeReqVo 订单变更参数
     */
    public void changeInvoicingApplication(BizSaleChangeReqVo bizSaleChangeReqVo, BizOrderChangeParamVo param) {
        // 关联的卡片信息打 变更标识
        Long saleOrderId = bizSaleChangeReqVo.getSaleOrderId();
        Integer saleOrderType = bizSaleChangeReqVo.getSaleOrderType();
        List<FmsInvoicingApplicationRelationOrderCard> sourceBillCards = invoicingApplicationRelationOrderCardService.getCardInfosBySourceBillId(saleOrderId, saleOrderType);
        if (CollUtil.isNotEmpty(sourceBillCards)) {
            invoicingApplicationRelationOrderCardService.changeRelationOrderCard(saleOrderId, saleOrderType);
        }

        // 销项发票处理
        outputInvoiceChangeService.changeOrderForSaleChange(bizSaleChangeReqVo, param);
    }

}
