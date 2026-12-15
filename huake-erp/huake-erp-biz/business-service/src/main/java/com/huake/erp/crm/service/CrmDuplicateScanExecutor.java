package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.crm.dao.CrmCustomerConflictConfigMapper;
import com.huake.erp.crm.dao.CrmDuplicateGroupItemMapper;
import com.huake.erp.crm.dao.CrmDuplicateGroupMapper;
import com.huake.erp.crm.entity.CrmDuplicateGroup;
import com.huake.erp.crm.entity.CrmDuplicateGroupItem;
import com.huake.erp.crm.enums.CustomerConflictFieldEnum;
import com.huake.erp.crm.vo.resp.CrmDuplicateCustomerScanItemVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.NumberConstants;
import com.ibm.icu.text.Collator;
import com.ibm.icu.util.ULocale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 重复客户扫描执行器
 * 独立类，无默认 Spring 事务代理，避免长时间持有数据库连接
 */
@Slf4j
@Component
public class CrmDuplicateScanExecutor {

    private static final String GROUP_KEY_SEPARATOR = ":";
    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}");

    @Resource
    private CrmDuplicateGroupMapper baseMapper;
    @Resource
    private CrmDuplicateGroupItemMapper groupItemMapper;
    @Resource
    private CrmCustomerConflictConfigMapper customerConflictConfigMapper;
    @Resource
    private TransactionTemplate transactionTemplate;
    @Resource
    private I18nConverter i18nConverter;

    public void scanDuplicateCustomers(Long orgId, Long tenantId) {
        long startTime = System.currentTimeMillis();
        log.info("开始扫描重复客户, orgId={}, tenantId={}", orgId, tenantId);

        List<CrmDuplicateGroup> allGroups = baseMapper.selectGroupsByOrgId(orgId, tenantId);
        Collator collator = Collator.getInstance(ULocale.ROOT);
        collator.setStrength(Collator.PRIMARY);
        Map<String, CrmDuplicateGroup> existingGroupMap = allGroups.stream()
                .collect(Collectors.toMap(
                        g -> buildGroupKey(g.getDuplicateCode(), g.getDuplicateValue()),
                        g -> g,
                        (a, b) -> a,
                        () -> new TreeMap<>(collator)
                ));
        log.info("重复客户扫描预加载旧组完成, orgId={}, tenantId={}, oldGroupCount={}",
                orgId, tenantId, allGroups.size());

        Map<String, List<Long>> conflictCustomerMap = loadConflictCustomerMap(orgId, tenantId);
        Set<Long> matchedExistingGroupIds = conflictCustomerMap.keySet().stream()
                .map(existingGroupMap::get)
                .filter(Objects::nonNull)
                .map(CrmDuplicateGroup::getGroupId)
                .collect(Collectors.toSet());
        Map<Long, List<CrmDuplicateGroupItem>> existingItemsMap = loadExistingItemsMap(matchedExistingGroupIds);

        Set<Long> staleGroupIds = allGroups.stream()
                .map(CrmDuplicateGroup::getGroupId)
                .collect(Collectors.toSet());
        List<CrmDuplicateGroup> groupsToUpdate = new ArrayList<>();
        List<CrmDuplicateGroup> groupsToInsert = new ArrayList<>();
        List<CrmDuplicateGroupItem> itemsToInsert = new ArrayList<>();
        List<Long> wakeUpGroupIds = new ArrayList<>();
        Map<Long, List<Long>> itemsToRemoveMap = new HashMap<>();

        for (Map.Entry<String, List<Long>> entry : conflictCustomerMap.entrySet()) {
            String groupKey = entry.getKey();
            List<Long> currentCustomerIds = entry.getValue();
            CrmDuplicateGroup existingGroup = existingGroupMap.get(groupKey);
            if (CollUtil.isEmpty(currentCustomerIds)) {
                if (Objects.nonNull(existingGroup)) {
                    log.warn("重复客户扫描命中异常冲突值但未反查到客户, groupKey={}, groupId={}, orgId={}, tenantId={}",
                            groupKey, existingGroup.getGroupId(), orgId, tenantId);
                }
                continue;
            }

            if (Objects.nonNull(existingGroup)) {
                processExistingGroup(existingGroup, currentCustomerIds,
                        existingItemsMap.getOrDefault(existingGroup.getGroupId(), Collections.emptyList()),
                        groupsToUpdate, itemsToInsert, wakeUpGroupIds, itemsToRemoveMap);
                staleGroupIds.remove(existingGroup.getGroupId());
                continue;
            }

            CustomerConflictFieldEnum fieldEnum = CustomerConflictFieldEnum.getByFieldCode(parseFieldCode(groupKey));
            if (Objects.isNull(fieldEnum)) {
                log.warn("重复客户扫描未识别的冲突字段, groupKey={}, orgId={}, tenantId={}", groupKey, orgId, tenantId);
                continue;
            }

            CrmDuplicateGroup newGroup = buildNewGroup(fieldEnum, parseConflictValue(groupKey), currentCustomerIds, orgId, tenantId);
            groupsToInsert.add(newGroup);
            for (Long customerId : currentCustomerIds) {
                CrmDuplicateGroupItem item = new CrmDuplicateGroupItem();
                item.setItemId(IdWorker.getId());
                item.setGroupId(newGroup.getGroupId());
                item.setCustomerId(customerId);
                item.setIgnoreTag(0);
                itemsToInsert.add(item);
            }
        }

        log.info("重复客户扫描构建变更集完成, orgId={}, tenantId={}, conflictGroupCount={}, matchedGroupCount={}, "
                        + "staleGroupCount={}, insertGroupCount={}, updateGroupCount={}, insertItemCount={}, removeGroupCount={}",
                orgId, tenantId, conflictCustomerMap.size(), matchedExistingGroupIds.size(), staleGroupIds.size(),
                groupsToInsert.size(), groupsToUpdate.size(), itemsToInsert.size(), itemsToRemoveMap.size());

        applyDuplicateScanChanges(orgId, tenantId, staleGroupIds, groupsToUpdate, groupsToInsert, itemsToInsert, wakeUpGroupIds, itemsToRemoveMap);

        String key = String.format(CrmDuplicateService.LAST_SCAN_TIME_KEY, orgId, tenantId);
        RedisUtil.strSet(key, String.valueOf(System.currentTimeMillis()));

        log.info("重复客户扫描完成, orgId={}, tenantId={}, cleanupGroups={}, costMs={}",
                orgId, tenantId, staleGroupIds.size(), System.currentTimeMillis() - startTime);
    }

    private Map<String, List<Long>> loadConflictCustomerMap(Long orgId, Long tenantId) {
        Map<String, Set<Long>> conflictCustomerSetMap = new HashMap<>();
        loadConflictCustomerItems("base", () -> customerConflictConfigMapper.selectBaseDuplicateScanItems(orgId, tenantId), conflictCustomerSetMap);
        loadConflictCustomerItems("detailTelephone", () -> customerConflictConfigMapper.selectTelephoneDuplicateScanItems(orgId, tenantId), conflictCustomerSetMap);
        loadConflictCustomerItems("detailCertificatesNo", () -> customerConflictConfigMapper.selectCertificatesNoDuplicateScanItems(orgId, tenantId), conflictCustomerSetMap);
        loadConflictCustomerItems("website", () -> customerConflictConfigMapper.selectWebsiteDuplicateScanItems(orgId, tenantId), conflictCustomerSetMap);
        loadConflictCustomerItems("contactCommonMail", () -> customerConflictConfigMapper.selectCommonMailDuplicateScanItems(orgId, tenantId), conflictCustomerSetMap);
        loadConflictCustomerItems("contactAlternativeMail", () -> customerConflictConfigMapper.selectAlternativeMailDuplicateScanItems(orgId, tenantId), conflictCustomerSetMap);
        loadConflictCustomerItems("contactPhoneType", () -> customerConflictConfigMapper.selectContactPhoneTypeDuplicateScanItems(orgId, tenantId), conflictCustomerSetMap);
        loadConflictCustomerItems("contactSocialType", () -> customerConflictConfigMapper.selectContactSocialTypeDuplicateScanItems(orgId, tenantId), conflictCustomerSetMap);
        return conflictCustomerSetMap.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> new ArrayList<>(entry.getValue())));
    }

    private void loadConflictCustomerItems(String category, Supplier<List<CrmDuplicateCustomerScanItemVo>> supplier,
                                           Map<String, Set<Long>> conflictCustomerSetMap) {
        long startTime = System.currentTimeMillis();
        try {
            mergeConflictCustomerItems(category, supplier.get(), conflictCustomerSetMap, startTime);
        } catch (Exception e) {
            log.error("重复客户扫描阶段异常, category={}", category, e);
        }
    }

    private void mergeConflictCustomerItems(String category, List<CrmDuplicateCustomerScanItemVo> scanItems,
                                            Map<String, Set<Long>> conflictCustomerSetMap, long startTime) {
        if (CollUtil.isEmpty(scanItems)) {
            log.info("重复客户扫描阶段完成, category={}, rowCount=0, groupCount=0, costMs={}",
                    category, System.currentTimeMillis() - startTime);
            return;
        }
        Set<String> groupKeys = new HashSet<>();
        for (CrmDuplicateCustomerScanItemVo scanItem : scanItems) {
            String groupKey = buildGroupKey(scanItem.getFieldCode(), scanItem.getConflictValue());
            groupKeys.add(groupKey);
            conflictCustomerSetMap.computeIfAbsent(groupKey, key -> new LinkedHashSet<>()).add(scanItem.getCustomerId());
        }
        log.info("重复客户扫描阶段完成, category={}, rowCount={}, groupCount={}, costMs={}",
                category, scanItems.size(), groupKeys.size(), System.currentTimeMillis() - startTime);
    }

    private Map<Long, List<CrmDuplicateGroupItem>> loadExistingItemsMap(Set<Long> matchedExistingGroupIds) {
        if (CollUtil.isEmpty(matchedExistingGroupIds)) {
            return Collections.emptyMap();
        }
        List<CrmDuplicateGroupItem> allItems = new ArrayList<>();
        List<List<Long>> groupIdPartitions = Lists.partition(new ArrayList<>(matchedExistingGroupIds), NumberConstants.ONE_THOUSAND);
        for (List<Long> groupIds : groupIdPartitions) {
            allItems.addAll(groupItemMapper.selectItemsByGroupIds(groupIds));
        }
        Map<Long, List<CrmDuplicateGroupItem>> existingItemsMap = allItems.stream()
                .collect(Collectors.groupingBy(CrmDuplicateGroupItem::getGroupId));
        log.info("重复客户扫描加载命中旧明细完成, matchedGroupCount={}, itemCount={}", matchedExistingGroupIds.size(), allItems.size());
        return existingItemsMap;
    }

    private void applyDuplicateScanChanges(Long orgId, Long tenantId, Set<Long> staleGroupIds,
                                           List<CrmDuplicateGroup> groupsToUpdate,
                                           List<CrmDuplicateGroup> groupsToInsert,
                                           List<CrmDuplicateGroupItem> itemsToInsert,
                                           List<Long> wakeUpGroupIds,
                                           Map<Long, List<Long>> itemsToRemoveMap) {
        // 每个写操作独立事务，避免单一大事务长时间持有连接触发 HikariCP leak detection
        transactionTemplate.executeWithoutResult(status -> batchWakeUpIgnoreTag(wakeUpGroupIds));
        transactionTemplate.executeWithoutResult(status -> batchDeleteItems(itemsToRemoveMap));
        // 先删明细再删组头，保持在同一事务内避免孤儿数据
        transactionTemplate.executeWithoutResult(status -> {
            deleteStaleGroupItems(staleGroupIds);
            deleteStaleGroups(staleGroupIds, orgId, tenantId);
        });
        transactionTemplate.executeWithoutResult(status -> batchInsertGroups(groupsToInsert));
        transactionTemplate.executeWithoutResult(status -> batchInsertItems(itemsToInsert));
        transactionTemplate.executeWithoutResult(status -> batchUpdateGroups(groupsToUpdate));
    }

    private void batchWakeUpIgnoreTag(List<Long> wakeUpGroupIds) {
        if (CollUtil.isEmpty(wakeUpGroupIds)) {
            return;
        }
        List<List<Long>> groupIdPartitions = Lists.partition(wakeUpGroupIds, NumberConstants.ONE_THOUSAND);
        for (List<Long> groupIds : groupIdPartitions) {
            groupItemMapper.wakeUpIgnoreTag(groupIds);
        }
    }

    private void batchDeleteItems(Map<Long, List<Long>> itemsToRemoveMap) {
        if (itemsToRemoveMap.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, List<Long>> entry : itemsToRemoveMap.entrySet()) {
            if (CollUtil.isEmpty(entry.getValue())) {
                continue;
            }
            List<List<Long>> customerIdPartitions = Lists.partition(entry.getValue(), NumberConstants.ONE_THOUSAND);
            for (List<Long> customerIds : customerIdPartitions) {
                groupItemMapper.deleteByGroupIdAndCustomerIds(entry.getKey(), customerIds);
            }
        }
    }

    private void batchInsertGroups(List<CrmDuplicateGroup> groupsToInsert) {
        if (CollUtil.isEmpty(groupsToInsert)) {
            return;
        }
        List<List<CrmDuplicateGroup>> partitions = Lists.partition(groupsToInsert, NumberConstants.FIVE_HUNDRED);
        for (List<CrmDuplicateGroup> groups : partitions) {
            baseMapper.batchInsertGroups(groups);
        }
    }

    private void batchInsertItems(List<CrmDuplicateGroupItem> itemsToInsert) {
        if (CollUtil.isEmpty(itemsToInsert)) {
            return;
        }
        List<List<CrmDuplicateGroupItem>> partitions = Lists.partition(itemsToInsert, NumberConstants.ONE_THOUSAND);
        for (List<CrmDuplicateGroupItem> items : partitions) {
            groupItemMapper.batchInsertItems(items);
        }
    }

    private void batchUpdateGroups(List<CrmDuplicateGroup> groupsToUpdate) {
        if (CollUtil.isEmpty(groupsToUpdate)) {
            return;
        }
        List<List<CrmDuplicateGroup>> partitions = Lists.partition(groupsToUpdate, NumberConstants.FIVE_HUNDRED);
        for (List<CrmDuplicateGroup> groups : partitions) {
            baseMapper.batchUpdateGroups(groups);
        }
    }

    private void deleteStaleGroupItems(Set<Long> staleGroupIds) {
        if (CollUtil.isEmpty(staleGroupIds)) {
            return;
        }
        List<List<Long>> groupIdPartitions = Lists.partition(new ArrayList<>(staleGroupIds), NumberConstants.ONE_THOUSAND);
        for (List<Long> groupIds : groupIdPartitions) {
            groupItemMapper.deleteByGroupIds(groupIds);
        }
    }

    private void deleteStaleGroups(Set<Long> staleGroupIds, Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(staleGroupIds)) {
            return;
        }
        List<List<Long>> groupIdPartitions = Lists.partition(new ArrayList<>(staleGroupIds), NumberConstants.ONE_THOUSAND);
        for (List<Long> groupIds : groupIdPartitions) {
            baseMapper.deleteGroupsByIds(groupIds, orgId, tenantId);
        }
    }

    private String buildGroupKey(String fieldCode, String conflictValue) {
        if (fieldCode.equals("TELEPHONE")) {
            String cleanConflictValue = NON_DIGIT.matcher(conflictValue).replaceAll("");
            return fieldCode + GROUP_KEY_SEPARATOR + cleanConflictValue;
        }
        return fieldCode + GROUP_KEY_SEPARATOR + conflictValue;
    }

    private String parseFieldCode(String groupKey) {
        int separatorIndex = groupKey.indexOf(GROUP_KEY_SEPARATOR);
        if (separatorIndex < 0) {
            return groupKey;
        }
        return groupKey.substring(0, separatorIndex);
    }

    private String parseConflictValue(String groupKey) {
        int separatorIndex = groupKey.indexOf(GROUP_KEY_SEPARATOR);
        if (separatorIndex < 0 || separatorIndex == groupKey.length() - 1) {
            return "";
        }
        return groupKey.substring(separatorIndex + GROUP_KEY_SEPARATOR.length());
    }

    private void processExistingGroup(CrmDuplicateGroup group, List<Long> currentCustomerIds,
                                      List<CrmDuplicateGroupItem> existingItems,
                                      List<CrmDuplicateGroup> groupsToUpdate,
                                      List<CrmDuplicateGroupItem> itemsToInsert,
                                      List<Long> wakeUpGroupIds,
                                      Map<Long, List<Long>> itemsToRemoveMap) {

        List<Long> existingCustomerIds = existingItems.stream()
                .map(CrmDuplicateGroupItem::getCustomerId).collect(Collectors.toList());
        Set<Long> existingSet = new HashSet<>(existingCustomerIds);
        Set<Long> currentSet = new HashSet<>(currentCustomerIds);

        // 找出新增、移除的客户
        List<Long> newCustomerIds = currentCustomerIds.stream()
                .filter(id -> !existingSet.contains(id))
                .collect(Collectors.toList());
        List<Long> removedCustomerIds = existingCustomerIds.stream()
                .filter(id -> !currentSet.contains(id))
                .collect(Collectors.toList());

        // 更新客户数和风险等级
        group.setCustomerCount(currentCustomerIds.size());
        group.setRiskLevel(CrmDuplicateGroup.calcRiskLevel(currentCustomerIds.size()));

        // 有新客户加入
        if (CollUtil.isNotEmpty(newCustomerIds)) {
            group.setFoundTime(new Date());
            // 若组处于已忽略状态，唤醒
            if (Objects.equals(group.getProcessStatus(), 1)) {
                group.setProcessStatus(0);
                wakeUpGroupIds.add(group.getGroupId());
            }
            // 收集新增 item
            for (Long customerId : newCustomerIds) {
                CrmDuplicateGroupItem item = new CrmDuplicateGroupItem();
                item.setItemId(IdWorker.getId());
                item.setGroupId(group.getGroupId());
                item.setCustomerId(customerId);
                item.setIgnoreTag(0);
                itemsToInsert.add(item);
            }
        }

        // 收集需要移除的 item
        if (CollUtil.isNotEmpty(removedCustomerIds)) {
            itemsToRemoveMap.put(group.getGroupId(), removedCustomerIds);
            // 无新客户且有老客户移出，检查剩余老客户是否全为已忽略状态
            if (CollUtil.isEmpty(newCustomerIds) && Objects.equals(group.getProcessStatus(), 0)) {
                boolean allIgnored = true;
                for (CrmDuplicateGroupItem item : existingItems) {
                    if (currentSet.contains(item.getCustomerId())) {
                        if (!Objects.equals(item.getIgnoreTag(), 1) && !Objects.equals(item.getIgnoreTag(), 2)) {
                            allIgnored = false;
                            break;
                        }
                    }
                }
                if (allIgnored) {
                    group.setProcessStatus(1);
                }
            }
        }

        groupsToUpdate.add(group);
    }

    private CrmDuplicateGroup buildNewGroup(CustomerConflictFieldEnum fieldEnum, String conflictValue,
                                            List<Long> currentCustomerIds, Long orgId, Long tenantId) {
        CrmDuplicateGroup group = new CrmDuplicateGroup();
        group.setGroupId(IdWorker.getId());
        group.setDuplicateFieldZn(fieldEnum.getFieldName());
        group.setDuplicateFieldEn(i18nConverter.convertConstant(fieldEnum.getI18nKey(), Locale.ENGLISH));
        group.setDuplicateCode(fieldEnum.getFieldCode());
        group.setDuplicateValue(conflictValue);
        group.setCustomerCount(currentCustomerIds.size());
        group.setRiskLevel(CrmDuplicateGroup.calcRiskLevel(currentCustomerIds.size()));
        group.setFoundTime(new Date());
        group.setProcessStatus(0);
        group.setOrgId(orgId);
        group.setTenantId(tenantId);
        return group;
    }
}
