package com.huake.erp.pm.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingPackingBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.wms.service.change.WmsOutQualityInspectionChangeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 委外拣配单变更服务类
 *
 * @author heyangyang
 * @since 2026-03-17
 */

@Service
@Slf4j
public class PmOutsourcingPackingChangeService extends ServiceImpl<PmOutsourcingPackingBaseMapper, PmOutsourcingPackingBase> {

    @Resource
    private PmOutsourcingOutboundChangeService pmOutsourcingOutboundChangeService;
    @Resource
    private WmsOutQualityInspectionChangeService wmsOutQualityInspectionChangeService;


    /**
     * 冻结委外拣配单
     *
     * @param issueIds 委外发料单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(List<Long> issueIds) {
        log.info("PmOutsourcingPackingCancelService::freezeOrderWithIssueIds: {}", issueIds);
        if (CollUtil.isEmpty(issueIds)) {
            return;
        }
        List<PmOutsourcingPackingBase> packingBases = list(new LambdaQueryWrapper<PmOutsourcingPackingBase>()
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));
        if (CollUtil.isEmpty(packingBases)) {
            return;
        }
        // 单据冻结
        update(new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));

        List<Long> packingIdList = packingBases.stream().map(packingBase -> packingBase.getOrderId()).collect(Collectors.toList());

        // 委外出库单冻结
        pmOutsourcingOutboundChangeService.freezeDownstream(packingIdList);

        // 出库检验单冻结
        wmsOutQualityInspectionChangeService.freezeDownstream(packingIdList);
    }

    /**
     * 解冻委外拣配单
     *
     * @param issueIds 委外发料单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithIssueIds(List<Long> issueIds) {
        log.info("PmOutsourcingPackingCancelService::unFreezeOrderWithIssueIds: {}", issueIds);
        if (CollUtil.isEmpty(issueIds)) {
            return;
        }
        List<PmOutsourcingPackingBase> packingBases = list(new LambdaQueryWrapper<PmOutsourcingPackingBase>()
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));
        if (CollUtil.isEmpty(packingBases)) {
            return;
        }
        //委外拣配单单解除冻结
        update(new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));

        // 委外出库单解冻
        pmOutsourcingOutboundChangeService.unFreezeOrder(packingBases.stream().map(PmOutsourcingPackingBase::getOrderId).collect(Collectors.toList()));

        // 出库检验单解冻
        wmsOutQualityInspectionChangeService.unfreezeDownstream(packingBases.stream().map(PmOutsourcingPackingBase::getOrderId).collect(Collectors.toList()));
    }

}
