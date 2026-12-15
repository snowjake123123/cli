package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.api.dto.DeleteArchiveMainChatDto;
import com.huake.erp.common.dao.ArchiveChatMessageDetailMapper;
import com.huake.erp.common.dao.ArchiveChatRelationCrossMapper;
import com.huake.erp.common.dao.ArchiveMainChatRelationMapper;
import com.huake.erp.common.entity.ArchiveChatMessageDetail;
import com.huake.erp.common.entity.ArchiveMainChatListVo;
import com.huake.erp.common.entity.ArchiveMainChatRelation;
import com.huake.erp.common.entity.ArchiveMainChatSearchVo;
import com.huake.erp.common.entity.DailyMessageStatDTO;
import com.huake.erp.common.entity.DateRange;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmFollowupChatService;
import com.huake.erp.model.base.model.SysTenant;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysTenantService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ArchiveMainChatRelationServiceImpl extends ServiceImpl<ArchiveMainChatRelationMapper, ArchiveMainChatRelation> implements ArchiveMainChatRelationService {

    @Resource
    private ArchiveMainChatRelationMapper mainChatRelationMapper;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private SysTenantService sysTenantService;
    @Resource
    private ArchiveChatRelationCrossMapper archiveChatRelationCrossMapper;
    @Resource
    private ArchiveChatMessageDetailMapper messageDetailMapper;
    @Resource
    private CrmFollowupChatService crmFollowupChatService;

    // 配置文件中可通过 erp.chat.sync.detail.enable=true 开启
    @Value("${erp.chat.sync.detail.enable:false}")
    private boolean syncDetailEnable;

    @Override
    public BaseResult<Page<ArchiveMainChatListVo>> getPage(ArchiveMainChatSearchVo searchVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        searchVo.setTenantId(user.getTenantId());
        searchVo.setOrgId(user.getOrgId());

        //查询当前租户和组织下分管的所有账号的number，设置到searchVo.numberList里
        // 1. 查询当前租户和组织下当前用户分管的所有账号ID
        List<Long> accountIdList = mainChatRelationMapper.selectAccountIdByUser(
                user.getUserId(),
                searchVo.getTenantId(),
                searchVo.getOrgId()
        );

        // 2. 根据账号ID查询对应的number列表
        if (!accountIdList.isEmpty()) {
            List<String> numberList = mainChatRelationMapper.selectNumberByAccountIds(accountIdList);
            searchVo.setNumberList(numberList);
        }

        int pageNum = searchVo.getPageNum();
        int pageSize = searchVo.getPageSize();
        Page<ArchiveMainChatListVo> page = new Page<>(pageNum, pageSize);
        Page<ArchiveMainChatListVo> list = mainChatRelationMapper.selectPageList(page, searchVo);

        // ========== 1. 构建统计参数并查询最新消息统计 ==========
        List<Map<String, Object>> paramList = list.getRecords().stream()
                .map(item -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("serialized", item.getSerialized());
                    map.put("accountId", item.getAccountId());
                    map.put("mainId", item.getId()); // 关键：关联主表ID
                    return map;
                })
                .collect(Collectors.toList());

        List<DailyMessageStatDTO> statList = CollUtil.isEmpty(paramList)
                ? List.of()
                : mainChatRelationMapper.statDailyMessageBySerializedAndAccountId(
                paramList, user.getTenantId(), user.getOrgId()
        );

        // ========== 2. 转换为Map（mainId → 统计DTO），提升匹配效率 ==========
        Map<Long, DailyMessageStatDTO> statMap = statList.stream()
                .collect(Collectors.toMap(
                        DailyMessageStatDTO::getMainId,  // key：主表ID
                        dto -> dto,                      // value：统计DTO
                        (existing, replacement) -> existing  // 重复ID取第一个（防重复）
                ));

        // ========== 3. 遍历list，更新最新消息数/最后消息/最后消息时间 ==========
        list.getRecords().forEach(item -> {
            // 根据主表ID获取对应的统计DTO
            DailyMessageStatDTO statDTO = statMap.get(item.getId());

            // 空值处理：无统计数据时设默认值
            if (statDTO != null) {
                item.setMessageCount(statDTO.getDailyMessageCount()); // 最新消息数
                item.setLastMessage(statDTO.getLastMessage());             // 最后一条消息内容
                item.setLastMessageTime(statDTO.getLastMessageTime());     // 最后消息时间
            }
        });
        return BaseResult.ofSuccess(page);
    }

    @Override
    public BaseResult<List<ArchiveMainChatListVo>> getList(ArchiveMainChatSearchVo searchVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        searchVo.setTenantId(user.getTenantId());
        searchVo.setOrgId(user.getOrgId());
        //查询当前租户和组织下分管的所有账号的number，设置到searchVo.numberList里
        // 1. 查询当前租户和组织下当前用户分管的所有账号ID
        List<Long> accountIdList = mainChatRelationMapper.selectAccountIdByUser(
                user.getUserId(),
                searchVo.getTenantId(),
                searchVo.getOrgId()
        );

        // 2. 根据账号ID查询对应的number列表
        if (!accountIdList.isEmpty()) {
            List<String> numberList = mainChatRelationMapper.selectNumberByAccountIds(accountIdList);
            searchVo.setNumberList(numberList);
        }
        List<ArchiveMainChatListVo> list = mainChatRelationMapper.selectListNoPage(searchVo);
        return BaseResult.ofSuccess(list);
    }

    @Override
    public BaseResult<Void> deleteByAccountIds(DeleteArchiveMainChatDto dto) {
        // 1. 参数校验
        if (dto == null || CollectionUtils.isEmpty(dto.getAccountIds())) {
            log.warn("删除档案主聊天关联关系失败：账号ID列表为空");
            return BaseResult.ofFail(EdmErrorCode.E69835);
        }

        // 2. 构造删除条件
        LambdaQueryWrapper<ArchiveMainChatRelation> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ArchiveMainChatRelation::getAccountId, dto.getAccountIds());
        wrapper.in(ArchiveMainChatRelation::getOrgId, dto.getOrgId());

        // 3. 执行删除
        boolean isSuccess = this.remove(wrapper);
        if (isSuccess) {
            log.info("删除档案主聊天关联关系成功,此账号关联沟通记录已清空,删除的AccountIds:{}", dto.getAccountIds());
            return BaseResult.ofSuccess();
        } else {
            log.warn("删除档案主聊天关联关系失败,此账号无关联沟通记录,AccountIds:{}", dto.getAccountIds());
            return BaseResult.ofFail(CommonErrorCode.DELETION_FAILED);
        }
    }

    /**
     * 无参版本：默认同步当天的前一天数据（原逻辑）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncMainChatRelation() {
        syncMainChatRelation(LocalDate.now()); // 默认使用当天
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncMainChatRelation(LocalDate targetDate) {
        List<SysTenant> allTenant = sysTenantService.getAllNormalTenant();
        if (CollUtil.isEmpty(allTenant)) {
            log.info("没有正常启用的租户，无需执行同步");
            return;
        }

        allTenant.forEach(tenant -> {
            Long tenantId = tenant.getTenantId();
            // 1.按租户查询组织
            List<SysOrganization> allOrganization = sysOrganizationService.getAllOrganizationByTenantId(tenantId);
            allOrganization.forEach(organization -> {
                Long orgId = organization.getOrgId();
                Date generatedAfter = new Date(System.currentTimeMillis() / 1000 * 1000);
                // ===================== 第一步：处理历史数据，数量为空则删除记录(针对删除账号、删除会话、删除所有聊天记录以及当天聊天记录全部被删除情况) =====================
                clearNoRecordData(tenantId, orgId);
                log.info("开始同步租户{}组织{}的档案聊天数据（目标日期：{}）", tenantId, orgId, targetDate);

                //a.遍历所有chat_contact_id
                List<Long> chatContactIds = archiveChatRelationCrossMapper.selectPrimaryChatContactIds(tenantId, orgId);
                if (CollUtil.isEmpty(chatContactIds)) {
                    log.info("租户{}组织{}无主关联的chat_contact_id，跳过同步", tenantId, orgId);
                    return;
                }
                log.info("租户{}组织{}查询到{}个主关联的chat_contact_id", tenantId, orgId, chatContactIds.size());


                //b.查询所有chat_contact_id的上次归档时间，如果没有则查询账号最早聊天时间
                Map<Long, DateRange> chatContactTimeRangeMap = new HashMap<>();
                for (Long chatContactId : chatContactIds) {
                    // b.1 查询该chat_contact_id的上次归档时间（从archive_main_chat_relation取最新的create_time）
                    LocalDate lastArchiveDate = mainChatRelationMapper.selectLastArchiveDateByChatContactId(tenantId, orgId, chatContactId);

                    // b.2 若无上次归档时间，查询该账号最早的消息时间（从message表取min(timestamp)转LocalDate）
                    LocalDate earliestMessageDate = null;
                    if (lastArchiveDate == null) {
                        earliestMessageDate = archiveChatRelationCrossMapper.selectEarliestMessageDateByChatContactId(tenantId, orgId, chatContactId);
                        if (earliestMessageDate == null) {
                            log.warn("租户{}组织{}chat_contact_id{}无归档时间且无最早消息时间，跳过该联系人", tenantId, orgId, chatContactId);
                            continue;
                        }
                        log.info("租户{}组织{}chat_contact_id{}无归档时间，使用最早消息时间：{}", tenantId, orgId, chatContactId, earliestMessageDate);
                    }

                    // 确定起始时间：有归档时间则从归档次日开始，无则从最早消息日期开始
                    LocalDate startDate = lastArchiveDate != null ? lastArchiveDate.plusDays(1) : earliestMessageDate;
                    // 结束时间：不超过目标日期（避免超出范围）
                    LocalDate endDate = targetDate.isAfter(startDate) ? targetDate : startDate;

                    // 存入时间区间映射
                    chatContactTimeRangeMap.put(chatContactId, new DateRange(startDate, endDate));
                }
                //c.根据上次上次归档时间或者最早聊天时间,到今天的时间，循环调用下面的方法，一天一天的统计数据入库
                if (CollUtil.isEmpty(chatContactTimeRangeMap)) {
                    log.info("租户{}组织{}无有效时间区间的chat_contact_id，跳过同步", tenantId, orgId);
                    return;
                }
                // 遍历每个chat_contact_id的时间区间，逐天同步
                chatContactTimeRangeMap.forEach((chatContactId, dateRange) -> {
                    LocalDate currentDate = dateRange.getStartDate();
                    // 循环：从起始日期到结束日期，逐天执行同步
                    while (!currentDate.isAfter(dateRange.getEndDate())) {
                        log.info("开始同步租户{}组织{}chat_contact_id{}的{}日期数据", tenantId, orgId, chatContactId, currentDate);
                        // 调用单天同步方法（封装原有核心逻辑）
                        // ===================== 第二步：跨库查询新增主表数据 =====================
                        List<ArchiveMainChatRelation> syncData = archiveChatRelationCrossMapper.selectMainChatData(tenantId, orgId, chatContactId, currentDate);
                        // 2. 批量插入新的主表数据
                        if (!syncData.isEmpty()) {
                            mainChatRelationMapper.batchInsert(syncData);
                            log.info("租户{}组织{}批量插入{}条新的主表数据", tenantId, orgId, syncData.size());
                        }

                        if (recordMessage(syncData, tenantId, orgId)) {
                            return;
                        }
                        // 日期+1，继续下一天
                        currentDate = currentDate.plusDays(1);
                    }
                });


                crmFollowupChatService.associated(null, generatedAfter, orgId, tenantId);
                log.info("完成租户{}组织{}的档案聊天数据同步（目标日期：{}）", tenantId, orgId, targetDate);
            });
        });
    }

    private boolean recordMessage(List<ArchiveMainChatRelation> syncData, Long tenantId, Long orgId) {
        if (syncDetailEnable) {
            // ===================== 第三步：统计并更新主表当日消息数据 =====================
            // 3.1 统计主表所有历史数据对应的当日消息数/最后消息
            List<Map<String, Object>> paramList = syncData.stream()
                    .map(item -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("serialized", item.getSerialized());
                        map.put("accountId", item.getAccountId());
                        map.put("mainId", item.getId());
                        map.put("createTime", item.getCreateTime());
                        return map;
                    })
                    .collect(Collectors.toList());
            if (CollUtil.isEmpty(paramList)) {
                log.info("租户{}组织{}无统计参数，跳过消息统计", tenantId, orgId);
                return true;
            }

            // 3.2. 批量统计会话+账号的当日消息（避免临时表）
            List<DailyMessageStatDTO> statList = mainChatRelationMapper.statDailyMessageBySerializedAndAccountId(
                    paramList, tenantId, orgId
            );
            if (CollUtil.isEmpty(statList)) {
                log.info("租户{}组织{}无需要统计的当日消息数据", tenantId, orgId);
                return true;
            }

            // 3.3 批量更新主表的messageCount/lastMessage/lastMessageTime
            mainChatRelationMapper.batchUpdateDailyMessageStat(statList);
            log.info("租户{}组织{}更新了{}条主表的当日消息统计", tenantId, orgId, statList.size());
            // ===================== 第四步：同步消息明细到新表 =====================
            // 4.1 查询当前租户+组织下的所有主表数据（含新增）
            ArchiveMainChatSearchVo archiveMainChatSearchVo = new ArchiveMainChatSearchVo();
            archiveMainChatSearchVo.setTenantId(tenantId);
            archiveMainChatSearchVo.setOrgId(orgId);
            List<ArchiveMainChatRelation> mainList = mainChatRelationMapper.selectListNoPageNoTenant(archiveMainChatSearchVo);
            // 4.2 遍历主表数据，同步对应消息明细
            for (ArchiveMainChatRelation main : mainList) {
                Long mainId = main.getId();
                String serialized = main.getSerialized();
                Long accountId = main.getAccountId();

                // 4.3 查询该主表数据关联的未同步消息明细
                List<ArchiveChatMessageDetail> detailList = messageDetailMapper.selectUnSyncMessageDetail(
                        mainId, serialized, accountId, tenantId, orgId
                );
                if (CollUtil.isEmpty(detailList)) {
                    continue;
                }

                // 4.4 批量插入明细（忽略重复）
                messageDetailMapper.batchInsertIgnore(detailList);
                log.info("租户{}组织{}会话{}账号{}同步{}条消息明细", tenantId, orgId, serialized, accountId, detailList.size());
            }
        }
        return false;
    }

    private void clearNoRecordData(Long tenantId, Long orgId) {
        // 1.1 查询当前租户+组织下的所有主表数据（含新增）
        ArchiveMainChatSearchVo deleteCheckVo = new ArchiveMainChatSearchVo();
        deleteCheckVo.setTenantId(tenantId);
        deleteCheckVo.setOrgId(orgId);
        List<ArchiveMainChatRelation> mainChatRelations = mainChatRelationMapper.selectListNoPageNoTenant(deleteCheckVo);
        // 1.2 遍历所有的会话数据，联查每个会话lastMessageTime当天全天的聊天记录数量，如果数量为空则删除该记录
        // 批量收集待删除的主表ID（避免循环内单次删除，提升性能）
        List<Long> deleteMainIds = new ArrayList<>();
        for (ArchiveMainChatRelation main : mainChatRelations) {
            Long mainId = main.getId();
            String serialized = main.getSerialized();
            Long accountId = main.getAccountId();
            // 核心修改：lastMessageTime为Date类型
            Date lastMessageTime = main.getLastMessageTime();

            // 场景1：最后消息时间为空 → 无任何消息，标记删除
            if (lastMessageTime == null) {
                deleteMainIds.add(mainId);
                log.warn("租户{}组织{}会话{}账号{}无最后消息时间，标记删除", tenantId, orgId, serialized, accountId);
                continue;
            }

            // 构造当天00:00:00
            Date startTime = DateUtil.beginOfDay(lastMessageTime);
            // 构造当天23:59:59
            Date endTime = DateUtil.endOfDay(lastMessageTime);

            // 联查该会话+账号在当天的消息总数
            Integer messageCount = mainChatRelationMapper.countMessageBySerializedAndAccountId(
                    serialized, accountId, startTime, endTime, tenantId, orgId
            );

            // 场景2：当天消息数为0 → 标记删除
            if (messageCount == null || messageCount == 0) {
                deleteMainIds.add(mainId);
                log.info("租户{}组织{}会话{}账号{}在{}无聊天记录，标记删除",
                        tenantId, orgId, serialized, accountId, endTime);
            }
        }

        // 1.3 批量删除无消息的主表记录
        if (CollUtil.isNotEmpty(deleteMainIds)) {
            // 去重（避免重复删除）
            List<Long> distinctDeleteIds = deleteMainIds.stream().distinct().collect(Collectors.toList());
            mainChatRelationMapper.batchDeleteByIds(distinctDeleteIds);
            log.info("租户{}组织{}批量删除{}条无聊天记录的主表数据", tenantId, orgId, distinctDeleteIds.size());
        } else {
            log.info("租户{}组织{}无需要删除的空消息主表记录", tenantId, orgId);
        }
    }
}
