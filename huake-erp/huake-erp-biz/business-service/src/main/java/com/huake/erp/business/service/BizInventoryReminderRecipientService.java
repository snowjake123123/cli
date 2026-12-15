package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizInventoryReminderRecipientMapper;
import com.huake.erp.business.entity.BizInventoryReminderOrder;
import com.huake.erp.business.entity.BizInventoryReminderRecipient;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageReqVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageRespVo;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 处理接收人服务层
 *
 * @author jiangzc
 * @since 2023-04-03
 */
@Service
public class BizInventoryReminderRecipientService extends ServiceImpl<BizInventoryReminderRecipientMapper, BizInventoryReminderRecipient> {
    @Resource
    private SysUserQueryService userQueryService;

    //处理仓库接收人
    public void saveRecipient(BizInventoryReminderOrder base) {
        delRecipient(List.of(base.getNoticeId()));
        List<BizInventoryReminderRecipient> list = constructRecipient(base);
        if (CollectionUtils.isNotEmpty(list)) {
            baseMapper.batchInsertOrUpdate(list);
        }
    }

    public void delRecipient(List<Long> noticeIdList) {
        if (CollectionUtils.isNotEmpty(noticeIdList)) {
            baseMapper.deleteBatchIdsOrNoticeIds(null, noticeIdList);
        }
    }

    // 构建 entity处理接收人 list
    public List<BizInventoryReminderRecipient> constructRecipient(BizInventoryReminderOrder base) {
        List<Long> recipientIdList = StringUtils.isNotBlank(base.getRecipientId()) ?
                Arrays.stream(base.getRecipientId().split(",")).map(Long::parseLong).collect(Collectors.toList()) : List.of();
        Map<Long, String> userIdNameMap = userQueryService.getUserIdNameMapByUserIds(recipientIdList);
        // 构建 BizInventoryReminderRecipient
        List<BizInventoryReminderRecipient> recipientDataList = new ArrayList<>();
        recipientIdList.forEach(i -> {
            if (StringUtils.isBlank(userIdNameMap.get(i))) {
                return;
            }
            BizInventoryReminderRecipient entity = new BizInventoryReminderRecipient();
            BeanUtil.copyProperties(base, entity);
            entity.setId(IdWorker.getId());
            entity.setCreateTime(new Date());
            entity.setUpdateTime(entity.getCreateTime());
            entity.setRecipientId(i);
            entity.setRecipientName(userIdNameMap.get(i));
            recipientDataList.add(entity);
        });
        return recipientDataList;
    }

    //获取仓库接收人
    public Map<Long, BizInventoryReminderOrderPageRespVo> getRecipientMap(List<Long> noticeIds) {
        Map<Long, BizInventoryReminderOrderPageRespVo> listMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(noticeIds)) {
            BizInventoryReminderOrderPageReqVo reqVo = new BizInventoryReminderOrderPageReqVo();
            reqVo.setNoticeIds(noticeIds);
            List<BizInventoryReminderOrderPageRespVo> list = baseMapper.selectGroupByRecipient(reqVo);
            listMap = list.stream().collect(
                    Collectors.toMap(BizInventoryReminderOrderPageRespVo::getNoticeId, Function.identity()));
        }
        return listMap;
    }

}
