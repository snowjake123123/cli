package com.huake.erp.pm.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingIssueMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssue;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * 委外发料单变更服务类
 *
 * @author heyangyang
 * @since 2026-03-17
 */

@Service
@Slf4j
public class PmOutsourcingIssueChangeService extends ServiceImpl<PmOutsourcingIssueMapper, PmOutsourcingIssue> {

    @Resource
    private PmOutsourcingPackingChangeService pmOutsourcingPackingChangeService;

    /**
     * 根据原订单id冻结委外发料单
     *
     * @param sourceOrderIdList 源单id集合
     * @return 冻结的委外发料单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(Set<Long> sourceOrderIdList) {
        log.info("PmOutsourcingIssueChangeService::freezeDownstream: {}", sourceOrderIdList);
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
        pmOutsourcingPackingChangeService.freezeDownstream(issueIds);
    }

    /**
     * 根据源单id解冻委外发料单
     *
     * @param sourceOrderIdList 源单id集合
     * @return 解冻的委外发料单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(Set<Long> sourceOrderIdList) {
        log.info("PmOutsourcingIssueChangeService::unfreezeDownstream: {}", sourceOrderIdList);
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
        pmOutsourcingPackingChangeService.unFreezeOrderWithIssueIds(issueIds);
    }

}
