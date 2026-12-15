package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.crm.dao.CrmCustomerWebsiteCleanMapper;
import com.huake.erp.crm.entity.CrmCustomerWebsiteClean;
import com.huake.erp.crm.vo.resp.CrmCustomerWebsiteSourceVo;
import com.huake.erp.model.base.constants.NumberConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 客户网站归一化辅助表服务
 *
 * @author lwk
 * @since 2026-05-14
 */
@Slf4j
@Service
public class CrmCustomerWebsiteCleanService extends ServiceImpl<CrmCustomerWebsiteCleanMapper, CrmCustomerWebsiteClean> {

    @Resource
    private CrmCustomerWebsiteCleanMapper crmCustomerWebsiteCleanMapper;

    @Transactional(rollbackFor = Exception.class)
    public void rebuildByOrgIds(List<Long> orgIds) {
        List<Long> targetOrgIds = normalizeOrgIds(orgIds);
        if (CollUtil.isEmpty(targetOrgIds)) {
            log.warn("没有需要处理的组织");
            return;
        }
        for (Long targetOrgId : targetOrgIds) {
            log.info("开始处理组织，组织id:{}", targetOrgId);
            List<CrmCustomerWebsiteSourceVo> sourceList = crmCustomerWebsiteCleanMapper.selectSourceByOrgIds(targetOrgId);
            List<CrmCustomerWebsiteClean> cleanList = buildCleanList(sourceList);
            for (List<CrmCustomerWebsiteClean> crmCustomerWebsiteCleans : Lists.partition(cleanList, NumberConstants.FIVE_HUNDRED)) {
                insertBatch(crmCustomerWebsiteCleans);
            }
            log.info("处理完成，组织id:{}", targetOrgId);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void replaceByCustomerIds(List<Long> customerIds) {
        List<Long> targetCustomerIds = normalizeIds(customerIds);
        if (CollUtil.isEmpty(targetCustomerIds)) {
            return;
        }
        for (List<Long> partition : Lists.partition(targetCustomerIds, NumberConstants.FIVE_HUNDRED)) {
            crmCustomerWebsiteCleanMapper.deleteByCustomerIds(partition);
            List<CrmCustomerWebsiteSourceVo> sourceList = crmCustomerWebsiteCleanMapper.selectSourceByCustomerIds(partition);
            insertBatch(buildCleanList(sourceList));
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteByCustomerIds(List<Long> customerIds) {
        List<Long> targetCustomerIds = normalizeIds(customerIds);
        if (CollUtil.isEmpty(targetCustomerIds)) {
            return;
        }
        for (List<Long> partition : Lists.partition(targetCustomerIds, NumberConstants.FIVE_HUNDRED)) {
            crmCustomerWebsiteCleanMapper.deleteByCustomerIds(partition);
        }
    }

    private List<Long> normalizeOrgIds(List<Long> orgIds) {
        if (CollUtil.isEmpty(orgIds)) {
            return crmCustomerWebsiteCleanMapper.selectAllOrgIds();
        }
        return normalizeIds(orgIds);
    }

    private List<Long> normalizeIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Lists.newArrayList();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    private List<CrmCustomerWebsiteClean> buildCleanList(List<CrmCustomerWebsiteSourceVo> sourceList) {
        if (CollUtil.isEmpty(sourceList)) {
            return Lists.newArrayList();
        }
        List<CrmCustomerWebsiteClean> result = new ArrayList<>();
        for (CrmCustomerWebsiteSourceVo source : sourceList) {
            if (Objects.isNull(source.getCustomerId()) || StringUtils.isBlank(source.getWebsite())) {
                continue;
            }
            Set<String> websiteSet = new LinkedHashSet<>(CrmCustomerDetailService.getSplitWebsites(source.getWebsite()));
            for (String websiteNorm : websiteSet) {
                if (StringUtils.isBlank(websiteNorm)) {
                    continue;
                }
                CrmCustomerWebsiteClean clean = new CrmCustomerWebsiteClean();
                clean.setId(IdWorker.getId());
                clean.setCustomerId(source.getCustomerId());
                clean.setOrgId(source.getOrgId());
                clean.setTenantId(source.getTenantId());
                clean.setWebsiteNorm(websiteNorm);
                result.add(clean);
            }
        }
        return result;
    }

    private void insertBatch(List<CrmCustomerWebsiteClean> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        for (List<CrmCustomerWebsiteClean> partition : Lists.partition(records, NumberConstants.FIVE_HUNDRED)) {
            crmCustomerWebsiteCleanMapper.insertBatch(partition);
        }
    }
}
