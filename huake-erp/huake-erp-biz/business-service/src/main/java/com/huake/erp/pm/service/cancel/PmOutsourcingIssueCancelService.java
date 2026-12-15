package com.huake.erp.pm.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmOutsourcingIssueMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssue;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 委外发料单逆向流程服务类
 *
 * @author heyangyang
 * @since 2025-08-21
 */

@Service
@Slf4j
public class PmOutsourcingIssueCancelService extends ServiceImpl<PmOutsourcingIssueMapper, PmOutsourcingIssue> {

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private PmOutsourcingPackingCancelService pmOutsourcingPackingCancelService;

    /**
     * 关闭前获取源单创建人
     *
     * @param sourceOrderIdList
     * @return
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> sourceOrderIdList, boolean excludeCompleted) {
        if (CollUtil.isEmpty(sourceOrderIdList)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<PmOutsourcingIssue> wrapper = new LambdaQueryWrapper<PmOutsourcingIssue>()
                .in(PmOutsourcingIssue::getSourceOrderId, sourceOrderIdList)
                .ne(PmOutsourcingIssue::getPreparedBy, CommonConstants.SYSTEM_BY)
                .ne(excludeCompleted, PmOutsourcingIssue::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());

        List<PmOutsourcingIssue> outsourcingOrderBases = list(wrapper);
        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> orderCreatorVos = outsourcingOrderBases.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getIssueId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.OUTSOURCING_ISSUE.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
        Set<Long> issueIdSet = outsourcingOrderBases.stream().map(PmOutsourcingIssue::getIssueId).collect(Collectors.toSet());
        // 2.委外拣配单
        orderCreatorVos.addAll(pmOutsourcingPackingCancelService.getOrderCreatorList(issueIdSet, excludeCompleted));

        return orderCreatorVos;
    }

    /**
     * 根据原订单id冻结委外发料单
     *
     * @param sourceOrderIdList 源单id集合
     * @return 冻结的委外发料单id集合
     */
    public void freezeOrderWithBackward(Set<Long> sourceOrderIdList) {
        log.info("PmProductionRequisitionCancelService::updateEntryFreeze: {}", sourceOrderIdList);
        if (CollUtil.isEmpty(sourceOrderIdList)) {
            return;
        }
        List<PmOutsourcingIssue> entryBases = list(new LambdaQueryWrapper<PmOutsourcingIssue>()
                .in(PmOutsourcingIssue::getSourceOrderId, sourceOrderIdList));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //委外发料单冻结
        update(new LambdaUpdateWrapper<PmOutsourcingIssue>()
                .set(PmOutsourcingIssue::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmOutsourcingIssue::getSourceOrderId, sourceOrderIdList));

        List<Long> issueIds = entryBases.stream().map(PmOutsourcingIssue::getIssueId).toList();
        // 委外拣配单
        pmOutsourcingPackingCancelService.freezeOrderWithBackward(issueIds);
    }

    /**
     * 根据源单id解冻委外发料单
     *
     * @param sourceOrderIdList 源单id集合
     * @return 解冻的委外发料单id集合
     */
    public void unFreezeOrderWithBackward(Set<Long> sourceOrderIdList) {
        log.info("PmOutsourcingIssueCancelService::unFreezeOrderWithBackward: {}", sourceOrderIdList);
        if (CollUtil.isEmpty(sourceOrderIdList)) {
            return;
        }
        List<PmOutsourcingIssue> entryBases = list(new LambdaQueryWrapper<PmOutsourcingIssue>()
                .in(PmOutsourcingIssue::getSourceOrderId, sourceOrderIdList));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //委外发料单解除冻结
        update(new LambdaUpdateWrapper<PmOutsourcingIssue>()
                .set(PmOutsourcingIssue::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmOutsourcingIssue::getSourceOrderId, sourceOrderIdList));

        // 委外拣配单
        List<Long> issueIds = entryBases.stream().map(PmOutsourcingIssue::getIssueId).toList();
        pmOutsourcingPackingCancelService.unFreezeOrderWithIssueIds(issueIds);
    }

    /**
     * 根据源单id关闭委外发料单
     *
     * @param sourceOrderIdList 源单id集合
     */
    public void sourceCloseOrderCancel(Set<Long> sourceOrderIdList, String operateName) {
        log.info("源单据关闭后的委外发料单业务处理 sourceOrderIds = {} operateTypeEnum = {}", sourceOrderIdList);
        if (CollUtil.isEmpty(sourceOrderIdList)) {
            return;
        }
        List<PmOutsourcingIssue> issueList = list(new LambdaQueryWrapper<PmOutsourcingIssue>()
                .in(PmOutsourcingIssue::getSourceOrderId, sourceOrderIdList));

        // 委外拣配单关闭作废逻辑处理
        List<Long> allIssueIdList = issueList.stream().map(item -> item.getIssueId()).toList();
        pmOutsourcingPackingCancelService.sourceCloseOrderCancel(allIssueIdList, operateName);

        // 过滤已完成的
        issueList = issueList.stream()
                .filter(item -> !Objects.equals(item.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .toList();
        if (CollUtil.isEmpty(issueList)) {
            return;
        }
        // 待审核的 取消审核
        List<Long> pendingIds = issueList.stream()
                .filter(item -> Objects.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmOutsourcingIssue::getIssueId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<PmOutsourcingIssue>()
                    .set(PmOutsourcingIssue::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(PmOutsourcingIssue::getIssueId, pendingIds));
        }
        // 委外发料单作废
        update(new LambdaUpdateWrapper<PmOutsourcingIssue>()
                .set(PmOutsourcingIssue::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .ne(PmOutsourcingIssue::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .in(PmOutsourcingIssue::getSourceOrderId, sourceOrderIdList));

    }

    /**
     * 根据源单作废委外发料单
     *
     * @param sourceOrderIdList
     * @param operateName 作废操作名称
     */
    public void doCancelOrder(Set<Long> sourceOrderIdList, String operateName) {
        cancelOrders(sourceOrderIdList, operateName, false);
    }

    /**
     * 整链编排已等待全部出库及成本冲回后，才作废发料、拣配并登记撤拣。
     *
     * @param sourceOrderIdList 委外订单 ID
     * @param operateName       操作名称
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelAfterOutbound(Set<Long> sourceOrderIdList, String operateName) {
        cancelOrders(sourceOrderIdList, operateName, true);
    }

    private void cancelOrders(Set<Long> sourceOrderIdList, String operateName, boolean outboundReversed) {
        log.info("PmOutsourcingIssueCancelService::updateEntryCancel: {}", sourceOrderIdList);
        if (CollUtil.isEmpty(sourceOrderIdList)) {
            return;
        }
        List<PmOutsourcingIssue> entryBases = list(new LambdaQueryWrapper<PmOutsourcingIssue>()
                .in(PmOutsourcingIssue::getSourceOrderId, sourceOrderIdList));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        // 待审核的 取消审核
        List<Long> pendingIds = entryBases.stream()
                .filter(item -> Objects.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmOutsourcingIssue::getIssueId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<PmOutsourcingIssue>()
                    .set(PmOutsourcingIssue::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(PmOutsourcingIssue::getIssueId, pendingIds));
        }

        List<Long> entryIds = entryBases.stream().map(PmOutsourcingIssue::getIssueId).toList();
        // 委外拣配单作废
        if (outboundReversed) {
            pmOutsourcingPackingCancelService.cancelAfterOutbound(entryIds, operateName);
        } else {
            pmOutsourcingPackingCancelService.doCancelOrder(entryIds, operateName);
        }

        //入库单作废
        update(new LambdaUpdateWrapper<PmOutsourcingIssue>()
                .set(PmOutsourcingIssue::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(PmOutsourcingIssue::getSourceOrderId, sourceOrderIdList));
    }
}
