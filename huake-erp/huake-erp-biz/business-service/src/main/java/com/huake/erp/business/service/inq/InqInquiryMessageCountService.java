package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqInquiryMessageCountMapper;
import com.huake.erp.business.entity.inq.InqInquiryMessageCount;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 询价单未读消息表
 *
 * @author kimi
 * @since 2026-01-15
 **/
@Service
@Slf4j
public class InqInquiryMessageCountService extends ServiceImpl<InqInquiryMessageCountMapper, InqInquiryMessageCount> {
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqSaleInquiryChangeService inqSaleInquiryChangeService;

    @Transactional(rollbackFor = Exception.class)
    public void addUnreadMessage(Long inquiryId, Collection<Long> userIds, SecurityUserInfo userInfo) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        List<InqInquiryMessageCount> counts = list(new LambdaQueryWrapper<InqInquiryMessageCount>()
                .eq(InqInquiryMessageCount::getInquiryId, inquiryId)
                .in(InqInquiryMessageCount::getUserId, userIds));
        Map<String, InqInquiryMessageCount> countMap = counts.stream().collect(Collectors.toMap(InqInquiryMessageCount::inquiryIdUserId, Function.identity()));
        List<InqInquiryMessageCount> addCounts = new ArrayList<>();
        List<InqInquiryMessageCount> updateCounts = new ArrayList<>();
        userIds.stream().distinct().forEach(userId -> {
            String key = inquiryId + "_" + userId;
            InqInquiryMessageCount count = countMap.get(key);
            if (count != null) {
                count.setCount(count.getCount() + 1);
                updateCounts.add(count);
                return;
            }
            InqInquiryMessageCount messageCount = new InqInquiryMessageCount();
            messageCount.setId(IdWorker.getId());
            messageCount.setInquiryId(inquiryId);
            messageCount.setUserId(userId);
            messageCount.setCount(1); // 初始未读消息数为1
            messageCount.setOrgId(userInfo.getOrgId());
            messageCount.setTenantId(userInfo.getTenantId());
            addCounts.add(messageCount);
        });
        if (CollUtil.isNotEmpty(updateCounts)) {
            updateBatchById(updateCounts);
        }
        if (CollUtil.isNotEmpty(addCounts)) {
            saveBatch(addCounts);
        }
        inqPurInquirySheetService.updateNewTime(inquiryId);
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTimeByInquiryId(inquiryId);
    }

    /**
     * 按组织+租户隔离清空未读消息
     *
     * @param inquiryId 询价单ID
     */
    public void clearUnreadMessage(Long inquiryId) {
        remove(new LambdaQueryWrapper<InqInquiryMessageCount>()
                .eq(InqInquiryMessageCount::getInquiryId, inquiryId)
                .eq(InqInquiryMessageCount::getUserId, SecurityUtil.getUser().getOriginalUser().getUserId()));
    }

    public BaseResult<InqPurInquirySheet> unreadMessageClear(Long id) {
        clearUnreadMessage(id);
        return BaseResult.ofSuccess();
    }

    public Map<Long, Integer> unreadCountMap(SecurityUserInfo originalUser, List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return new HashMap<>();
        }
        List<InqInquiryMessageCount> list = list(new LambdaQueryWrapper<InqInquiryMessageCount>()
                .in(InqInquiryMessageCount::getInquiryId, ids)
                .eq(InqInquiryMessageCount::getUserId, originalUser.getUserId())
                .eq(InqInquiryMessageCount::getOrgId, originalUser.getOrgId())
        );
        if (CollUtil.isEmpty(list)) {
            return new HashMap<>();
        }
        return list
                .stream().collect(Collectors.toMap(InqInquiryMessageCount::getInquiryId, InqInquiryMessageCount::getCount));
    }
}
