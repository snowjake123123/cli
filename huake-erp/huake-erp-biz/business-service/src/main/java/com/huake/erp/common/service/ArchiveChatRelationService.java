package com.huake.erp.common.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.api.dto.ArchiveChatRelationBatchDto;
import com.huake.erp.business.api.dto.ChatDataDto;
import com.huake.erp.chat.api.dto.ContactReqDto;
import com.huake.erp.chat.api.dto.ContactResDto;
import com.huake.erp.chat.api.feign.RemoteContactService;
import com.huake.erp.common.dao.ArchiveChatRelationMapper;
import com.huake.erp.common.dao.ArchiveCommonMapper;
import com.huake.erp.common.entity.ArchiveChatRelation;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmFollowupChatService;
import com.huake.erp.common.util.ArchiveChatRelationUtil;
import com.huake.erp.common.util.SourceBillTypeConvertUtil;
import com.huake.erp.common.vo.ArchiveBatchRecoverUpsertVo;
import com.huake.erp.common.vo.ArchiveCommonQueryVo;
import com.huake.erp.common.vo.ArchiveContactDelVo;
import com.huake.erp.common.vo.ArchiveContactQueryVo;
import com.huake.erp.common.vo.ArchiveContactUpsertVo;
import com.huake.erp.common.vo.ArchiveDelVo;
import com.huake.erp.common.vo.ArchiveOperateContext;
import com.huake.erp.common.vo.ArchiveUpsertVo;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.SysContactWhatsAppVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 沟通与档案关联关系表 服务实现类
 *
 * @author heyangyang
 * @since 2025-11-24
 */
@Service
@Slf4j
public class ArchiveChatRelationService extends ServiceImpl<ArchiveChatRelationMapper, ArchiveChatRelation> {

    @Resource
    private ApplicationEventPublisher applicationEventPublisher;
    @Resource
    private ArchiveCommonMapper archiveCommonMapper;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private ArchiveChatRelationCommonService archiveChatRelationCommonService;
    @Resource
    private RemoteContactService remoteContactService;
    @Resource
    private CrmFollowupChatService crmFollowupChatService;

    public static final String LOG_PREFIX = "whatsapp和档案建立关联关系开始";

    /**
     * 聊天平台联系人和档案建立关联关系信息
     *
     * @param relationBatchDto 批量同步联系人信息
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> batchAssociateArchiveRelation(ArchiveChatRelationBatchDto relationBatchDto) {
        applicationEventPublisher.publishEvent(relationBatchDto);
        return BaseResult.ofSuccess();
    }

    /**
     * whatsapp新增、删除时，调整与档案的关联关系
     *
     * @param relationBatchDto 批量同步联系人信息
     */
    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void handlerBatchArchiveRelation(ArchiveChatRelationBatchDto relationBatchDto) {
        log.info("{}, 批量同步联系人信息开始：{}", LOG_PREFIX, JSON.toJSONString(relationBatchDto));
        if (CollUtil.isEmpty(relationBatchDto.getAddChatDataList()) || CollUtil.isEmpty(relationBatchDto.getOrgIdList())) {
            log.info("{}, 无新增联系人信息, 批量同步联系人信息结束", LOG_PREFIX);
            return;
        }
        // 删除旧的联系关系数据
        if (CollUtil.isNotEmpty(relationBatchDto.getDelContactIdList())) {
            log.info("{}, 删除关联关系", LOG_PREFIX);
            archiveChatRelationCommonService.removeByChatContactIdList(relationBatchDto.getDelContactIdList(), relationBatchDto.getOrgIdList());
        }

        // 新增联系关系数据
        List<ChatDataDto> addChatDataList = relationBatchDto.getAddChatDataList();
        if (CollUtil.isEmpty(addChatDataList)) {
            log.info("{}, 无新增联系人信息, 批量同步联系人信息结束", LOG_PREFIX);
            return;
        }

        // 处理号码信息
        Set<String> chatNumberSet = addChatDataList.stream().map(ChatDataDto::getChatNumber)
                .filter(StringUtils::isNotBlank)
                .map(ArchiveChatRelationUtil::preprocessWhatsAppNumber)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(chatNumberSet)) {
            log.info("{}, 无新增联系人信息, 批量同步联系人信息结束", LOG_PREFIX);
            return;
        }
        for (Long orgId : relationBatchDto.getOrgIdList()) {
            // 获取当前组织匹配上的whatsapp联系人
            List<ChatDataDto> newChatDataList = getNotExistsChatData(orgId, addChatDataList);
            if (CollUtil.isEmpty(newChatDataList)) {
                log.info("{}, 无新增联系人信息, 不进行批量同步联系人", LOG_PREFIX);
                continue;
            }

            Set<String> newChatNumberSet = newChatDataList.stream().map(ChatDataDto::getChatNumber).collect(Collectors.toSet());
            ArchiveCommonQueryVo queryVo = new ArchiveCommonQueryVo(orgId, ContactTypeCodeConstants.WHATSAPP, newChatNumberSet);
            // 定义一个处理函数
            BiConsumer<List<SysContactWhatsAppVo>, BizSourceBillTypeEnum> processFunction = (contactList, billType) -> {
                handlerArchiveCommonChat(contactList, newChatDataList, billType, false);
            };

            // 使用Map存储不同类型的处理方法
            Map<BizSourceBillTypeEnum, Supplier<List<SysContactWhatsAppVo>>> contactArchiveList = Map.of(
                    BizSourceBillTypeEnum.CUSTOMER, () -> archiveCommonMapper.getCustomerContactList(queryVo),
                    BizSourceBillTypeEnum.SUPPLIER, () -> archiveCommonMapper.getSupplierContactList(queryVo),
                    BizSourceBillTypeEnum.CARRIER, () -> archiveCommonMapper.getCarrierContactList(queryVo),
                    BizSourceBillTypeEnum.CORRESPONDENT, () -> archiveCommonMapper.getDealingsCompanyContactList(queryVo)
            );

            // 循环处理不同类型
            contactArchiveList.forEach((billType, archive) -> processFunction.accept(archive.get(), billType));
            log.info("{}, 批量同步联系人信息结束", LOG_PREFIX);
        }

    }

    /**
     * 删除档案信息
     *
     * @param archiveChatDelVo 删除档案信息
     */
    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void handlerArchiveDel(ArchiveDelVo archiveChatDelVo) {
        log.info("{}, 删除档案信息开始：{}", LOG_PREFIX, JSON.toJSONString(archiveChatDelVo));
        if (CollUtil.isEmpty(archiveChatDelVo.getBillIdList())) {
            log.info("{}, 无删除档案信息, 批量同步联系人信息结束", LOG_PREFIX);
            return;
        }
        Long orgId = resolveCurrentOrgId();
        if (Objects.isNull(orgId)) {
            log.error("{}, 删除档案信息缺少组织上下文：{}", LOG_PREFIX, JSON.toJSONString(archiveChatDelVo));
            return;
        }
        archiveChatRelationCommonService.removeByBillIdList(archiveChatDelVo.getBillIdList(),
                archiveChatDelVo.getBillTypeEnum().getValue(), orgId);
        log.info("{}, 删除档案信息结束", LOG_PREFIX);
    }

    /**
     * 新增、修改档案时触发档案与whatsapp关联关系
     *
     * @param archiveContactUpsertVo 档案新增、修改 档案信息
     */
    @Async("threadPoolTaskExecutor")
    @TransactionalEventListener(condition = "#archiveContactUpsertVo.isUpdateContact()")
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void handlerUpdateArchiveContactBatch(ArchiveUpsertVo archiveContactUpsertVo) {
        SecurityUserInfo previousUser = HuakeSecurityContextHolder.getContext();
        applyArchiveOperateContext(archiveContactUpsertVo);
        try {
            updateArchive(archiveContactUpsertVo);
        } finally {
            restoreSecurityContext(previousUser);
        }
    }

    /**
     * 修改档案信息触发关系的重新调整
     *
     * @param archiveUpsertVo 档案修改 档案信息
     */
    public void updateArchive(ArchiveUpsertVo archiveUpsertVo) {
        log.info("{}, 修改档案信息开始：{}", LOG_PREFIX, JSON.toJSONString(archiveUpsertVo));
        if (ObjectUtil.hasNull(archiveUpsertVo.getBillId(), archiveUpsertVo.getSourceBillTypeEnum())) {
            log.error("{}, 批量修改档案参数错误：{}", LOG_PREFIX, JSON.toJSONString(archiveUpsertVo));
            return;
        }
        Long orgId = resolveArchiveOrgId(archiveUpsertVo);
        if (Objects.isNull(orgId)) {
            log.error("{}, 批量修改档案缺少组织上下文：{}", LOG_PREFIX, JSON.toJSONString(archiveUpsertVo));
            return;
        }

        // 获取有效的whatsapp联系人信息
        List<SysContactWhatsAppVo> archiveContactList = filterValidWhatsappContact(archiveUpsertVo);
        if (CollUtil.isEmpty(archiveContactList)) {
            archiveChatRelationCommonService.removeByBillIdList(Collections.singletonList(archiveUpsertVo.getBillId()),
                    archiveUpsertVo.getSourceBillTypeEnum().getValue(), orgId);
            log.info("{}, 批量修改档案无联系人信息：无有效联系人whatsapp信息", LOG_PREFIX);
            return;
        }

        // 获取已有的关联关系
        List<ArchiveChatRelation> archiveChatRelationList = archiveChatRelationCommonService
                .listByArchiveIdAndArchiveType(Collections.singletonList(archiveUpsertVo.getBillId()),
                        archiveUpsertVo.getSourceBillTypeEnum().getValue(), orgId);
        Date associatedAfter = new Date(System.currentTimeMillis() / 1000 * 1000);
        // 数据处理
        dealWithArchiveAddDelModifyData(archiveUpsertVo, archiveContactList, archiveChatRelationList);
        if (archiveUpsertVo.getSourceBillTypeEnum() == BizSourceBillTypeEnum.CUSTOMER) {
            Long tenantId = archiveUpsertVo.getOperateContext() == null ? SecurityUtil.getSimpleUser().getTenantId()
                    : archiveUpsertVo.getOperateContext().getTenantId();
            crmFollowupChatService.associated(archiveUpsertVo.getBillId(), associatedAfter, orgId, tenantId);
        }
    }

    /**
     * 恢复档案重建与whatsapp关联关系
     *
     * @param archiveBatchContactUpsertVo 批量恢复档案信息
     */
    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void handlerUpdateBatchArchiveContactBatch(ArchiveBatchRecoverUpsertVo archiveBatchContactUpsertVo) {
        log.info("{}, 回收站恢复档案信息开始：{}", LOG_PREFIX, JSON.toJSONString(archiveBatchContactUpsertVo));
        if (ObjectUtil.isNull(archiveBatchContactUpsertVo.getSourceBillTypeEnum()) || CollUtil.isEmpty(archiveBatchContactUpsertVo.getBillIdList())) {
            log.error("{}, 回收站恢复档案参数错误", LOG_PREFIX);
            return;
        }

        // 获取有效的whatsapp联系人信息
        List<SysContactWhatsAppVo> archiveContactList = filterBatchValidWhatsappContact(archiveBatchContactUpsertVo);
        if (CollUtil.isEmpty(archiveContactList)) {
            log.info("{}, 回收站恢复档案无联系人信息：无有效联系人whatsapp信息", LOG_PREFIX);
            return;
        }
        Map<Long, List<SysContactWhatsAppVo>> moudleIdMap = archiveContactList.stream().collect(Collectors.groupingBy(SysContactWhatsAppVo::getModuleId));
        // 单个循环处理whatsapp和档案的关联关系
        for (Long archiveBillId : archiveBatchContactUpsertVo.getBillIdList()) {
            List<SysContactWhatsAppVo> sysContactWhatsAppVoList = moudleIdMap.get(archiveBillId);
            if (CollUtil.isEmpty(sysContactWhatsAppVoList)) {
                log.info("{}, 批量恢复档案无联系人信息：无有效联系人whatsapp信息, 档案id {}", LOG_PREFIX, archiveBillId);
                continue;
            }
            SimpleUserInfo user = SecurityUtil.getSimpleUser();
            ArchiveUpsertVo archiveContactUpsertVo = new ArchiveUpsertVo(archiveBillId, archiveBatchContactUpsertVo.getSourceBillTypeEnum(),
                    OperateTypeEnum.EDIT, ArchiveOperateContext.of(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName()));
            // 数据处理
            dealWithArchiveAddDelModifyData(archiveContactUpsertVo, sysContactWhatsAppVoList, Lists.newArrayList());
        }
    }

    /**
     * 客户详情页删除联系人信息
     *
     * @param archiveContactDelVo 删除联系人信息
     */
    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void handlerArchiveContactDel(ArchiveContactDelVo archiveContactDelVo) {
        log.info("{}, 删除联系人信息开始：{}", LOG_PREFIX, JSON.toJSONString(archiveContactDelVo));
        if (CollUtil.isEmpty(archiveContactDelVo.getArchiveContactIdList())) {
            log.info("{}, 无删除联系人信息, 批量同步联系人信息结束", LOG_PREFIX);
            return;
        }
        Long orgId = resolveCurrentOrgId();
        if (Objects.isNull(orgId)) {
            log.error("{}, 删除联系人信息缺少组织上下文：{}", LOG_PREFIX, JSON.toJSONString(archiveContactDelVo));
            return;
        }
        archiveChatRelationCommonService.removeByArchiveContactIdList(archiveContactDelVo.getArchiveContactIdList(), orgId);
        log.info("{}, 删除联系人信息结束", LOG_PREFIX);
    }

    /**
     * 客户详情页新增联系人信息
     * <p>
     * 1、判断是否新增了whatsapp号码
     * 2、如果新增了whatsapp号码，则判断当前的档案中是否存在相同的whatsapp号码，存在则移除掉相同号码的档案关系数据
     * 3、没有重复的whatsapp号码，需要和联系人数据进行比对，看看是否存在一样的
     * 3.1 存在一样的情况下， 判断联系人是否已经有关联关系
     * 3.1.1 有关联关系，新增的时候，是普通关联
     * 3.1.2 没有关联关系，新增的时候，是主关联关系
     */
    @Async
    @TransactionalEventListener(condition = "#archiveCrmContactUpsertVo.isAddContact()")
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void handlerAddArchiveContact(ArchiveContactUpsertVo archiveCrmContactUpsertVo) {
        log.info("{}, 新增联系人信息开始：{}", LOG_PREFIX, JSON.toJSONString(archiveCrmContactUpsertVo));
        SysContactVo sysContactVo = sysContactService.getContactDateByContactId(archiveCrmContactUpsertVo.getArchiveContactId());
        if (Objects.isNull(sysContactVo)) {
            log.info("{}, 新增联系人信息, 无联系人whatsapp信息, 批量同步联系人信息结束", LOG_PREFIX);
            return;
        }
        List<ContactTypeFiledValue> contactTypeFieldValueList = sysContactVo.getContactTypeList();
        ContactTypeFiledValue contactTypeFiledValue = getWhatsappContactTypeFiledValue(contactTypeFieldValueList);
        if (Objects.isNull(contactTypeFiledValue)) {
            return;
        }

        // 是否存在重复的whatsapp号
        String chatNumber = ArchiveChatRelationUtil.preprocessWhatsAppNumber(contactTypeFiledValue.getValue());
        List<Long> repeateWhatsappContactIdList = getRepeatWhatsappContactId(chatNumber, sysContactVo);
        // 存在相同的whatsapp号
        if (CollUtil.isNotEmpty(repeateWhatsappContactIdList)) {
            archiveChatRelationCommonService.removeByArchiveContactIdList(repeateWhatsappContactIdList, sysContactVo.getOrgId());
            return;
        }

        // 判断是否存在重复的whatsapp号码
        List<Long> contactIdList = archiveWhatsappNumberDuplicate(sysContactVo.getModuleId(), sysContactVo.getModuleName(), chatNumber);
        if (CollUtil.isNotEmpty(contactIdList) && contactIdList.size() > 1) {
            archiveChatRelationCommonService.removeByArchiveContactIdList(contactIdList, sysContactVo.getOrgId());
            return;
        }

        // 获取whatsapp联系人信息且判断符合保存的关联关系，保存数据
        matchWhatsappAndPreserveData(chatNumber, sysContactVo, archiveCrmContactUpsertVo.getSourceBillTypeEnum());
    }

    /**
     * 客户详情修改联系人信息
     * <p>
     * 1、判断是否新增了whatsapp号码  没有号码删除原来的关联关系
     * 2、判断是否存在关联关系，如果存在，判断whatsapp号是否一致，
     * 2.1 一致则不处理
     * 2.2 不一致则删除原来的关联关系
     * 2.3 新增关联关系
     */
    @Async
    @TransactionalEventListener(condition = "#archiveCrmContactUpsertVo.isUpdateContact()")
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void handlerUpdateArchiveContact(ArchiveContactUpsertVo archiveCrmContactUpsertVo) {
        updateArchiveContact(archiveCrmContactUpsertVo);
    }

    /**
     * 客户详情页修改联系人信息
     *
     * @param archiveCrmContactUpsertVo 修改联系人信息
     */
    public void updateArchiveContact(ArchiveContactUpsertVo archiveCrmContactUpsertVo) {
        log.info("{}, 修改联系人信息开始：{}", LOG_PREFIX, JSON.toJSONString(archiveCrmContactUpsertVo));
        SysContactVo sysContactVo = sysContactService.getContactDateByContactId(archiveCrmContactUpsertVo.getArchiveContactId());
        if (Objects.isNull(sysContactVo)) {
            log.info("{}, 修改联系人信息, 无联系人whatsapp信息, 批量同步联系人信息结束", LOG_PREFIX);
            return;
        }
        List<ContactTypeFiledValue> contactTypeFieldValueList = sysContactVo.getContactTypeList();
        ContactTypeFiledValue contactTypeFiledValue = getWhatsappContactTypeFiledValue(contactTypeFieldValueList);
        if (Objects.isNull(contactTypeFiledValue)) {
            // 删除原有关联关系
            archiveChatRelationCommonService.removeByArchiveContactIdList(Collections.singletonList(sysContactVo.getContactId()), sysContactVo.getOrgId());
            return;
        }

        // 判断是否已经存在关联关系
        List<ArchiveChatRelation> archiveChatRelationList = archiveChatRelationCommonService
                .listByArchiveContactIdAndArchiveType(Collections.singletonList(archiveCrmContactUpsertVo.getArchiveContactId()),
                        archiveCrmContactUpsertVo.getSourceBillTypeEnum().getValue(), sysContactVo.getOrgId());

        String chatNumber = ArchiveChatRelationUtil.preprocessWhatsAppNumber(contactTypeFiledValue.getValue());
        // 存在关联关系
        if (archiveChatRelationList.stream().anyMatch(archiveChatRelation -> archiveChatRelation.getChatNumber().equals(chatNumber))) {
            log.info("{}, 联系人信息已存在关联关系，不处理", LOG_PREFIX);
            return;
        }

        // whatsapp号调整了, 删除原来的关联关系
        // 判断是否存在重复的whatsapp号码
        List<Long> contactIdList = archiveWhatsappNumberDuplicate(sysContactVo.getModuleId(), sysContactVo.getModuleName(), chatNumber);
        if (CollUtil.isNotEmpty(contactIdList) && contactIdList.size() > 1) {
            archiveChatRelationCommonService.removeByArchiveContactIdList(contactIdList, sysContactVo.getOrgId());
            return;
        }

        // 删除数据后新增数据
        archiveChatRelationCommonService.removeByArchiveContactIdList(Collections.singletonList(sysContactVo.getContactId()), sysContactVo.getOrgId());
        matchWhatsappAndPreserveData(chatNumber, sysContactVo, archiveCrmContactUpsertVo.getSourceBillTypeEnum());
    }

    /**
     * 处理通用的whatsapp联系人信息
     *
     * @param archiveContactList    档案联系人信息
     * @param addChatDataList       新增的whatsapp数据
     * @param bizSourceBillTypeEnum 业务单据类型
     * @param archiveTrigger        是否档案触发的新增操作 如果是档案触发的 是否主关联需要增加校验信息
     */
    private void handlerArchiveCommonChat(List<SysContactWhatsAppVo> archiveContactList,
                                          List<ChatDataDto> addChatDataList,
                                          BizSourceBillTypeEnum bizSourceBillTypeEnum,
                                          boolean archiveTrigger) {
        // 判断档案是否存在
        if (CollUtil.isEmpty(archiveContactList) || CollUtil.isEmpty(addChatDataList)) {
            return;
        }

        Long orgId = archiveContactList.stream().map(SysContactWhatsAppVo::getOrgId).findFirst().orElse(null);
        // whatsapp分组信息
        Map<String, List<SysContactWhatsAppVo>> chatWhatsappMap = archiveContactList.stream().collect(Collectors.groupingBy(SysContactWhatsAppVo::getFieldValue));
        List<ArchiveChatRelation> insertBatchList = new ArrayList<>();

        // 档案触发的操作，判断whatsapp联系人账号是否已存在关联关系
        Map<Long, List<ArchiveChatRelation>> archiveContactMap = Maps.newHashMap();
        if (archiveTrigger && CollUtil.isNotEmpty(addChatDataList)) {
            List<Long> chatContactIdList = addChatDataList.stream().map(ChatDataDto::getChatContactId).toList();
            List<ArchiveChatRelation> archiveChatRelationList = archiveChatRelationCommonService.listByChatIdContactIdAndArchiveType(chatContactIdList, bizSourceBillTypeEnum.getValue(), orgId);
            archiveContactMap = archiveChatRelationList.stream().collect(Collectors.groupingBy(ArchiveChatRelation::getChatContactId));
        }

        for (ChatDataDto chatDataVo : addChatDataList) {
            String chatNumber = ArchiveChatRelationUtil.preprocessWhatsAppNumber(chatDataVo.getChatNumber());
            List<SysContactWhatsAppVo> whatsappList = getEffectiveArchiveContact(chatNumber, chatWhatsappMap);
            if (CollUtil.isEmpty(whatsappList)) {
                log.info("{}, chat:{}, 无匹配的{}, 忽略", LOG_PREFIX, chatDataVo.getChatNumber(), bizSourceBillTypeEnum.getDesc());
            }

            // 判断是否主关联
            boolean primaryWhatsapp = CollUtil.size(whatsappList) == 1;
            if (archiveTrigger) {
                primaryWhatsapp = !archiveContactMap.containsKey(chatDataVo.getChatContactId());
            }
            for (SysContactWhatsAppVo sysContactWhatsAppVo : whatsappList) {
                ArchiveChatRelation archiveChatRelation = buildArchiveChatRelation(chatDataVo, sysContactWhatsAppVo, bizSourceBillTypeEnum, primaryWhatsapp);
                insertBatchList.add(archiveChatRelation);
            }
        }

        if (CollUtil.isNotEmpty(insertBatchList)) {
            baseMapper.insertBatchSomeColumn(insertBatchList);
        }
    }

    /**
     * 获取有效的档案信息
     *
     * @param chatNumber      唯一沟通号
     * @param chatWhatsappMap 根据whatsapp获取到的档案信息
     * @return 有效的档案信息
     */
    private List<SysContactWhatsAppVo> getEffectiveArchiveContact(String chatNumber, Map<String, List<SysContactWhatsAppVo>> chatWhatsappMap) {
        List<SysContactWhatsAppVo> whatsappList = chatWhatsappMap.getOrDefault(chatNumber, Collections.emptyList());
        if (CollUtil.isEmpty(whatsappList)) {
            return Lists.newArrayList();
        }
        // 按 moduleId 分组，过滤掉一个 moduleId 对应多个联系人的情况
        Map<Long, List<SysContactWhatsAppVo>> moduleIdMap = whatsappList.stream().collect(Collectors.groupingBy(SysContactWhatsAppVo::getModuleId));
        // 只保留 moduleId 唯一的联系人
        return moduleIdMap.values().stream()
                .filter(list -> list.size() == 1)
                .flatMap(List::stream)
                .toList();
    }

    /**
     * 获取whatsapp信息
     *
     * @param contactTypeFieldValueList 联系人类型字段信息
     * @return whatsapp信息
     */
    private ContactTypeFiledValue getWhatsappContactTypeFiledValue(List<ContactTypeFiledValue> contactTypeFieldValueList) {
        if (CollUtil.isEmpty(contactTypeFieldValueList)) {
            log.info("{}, 无新增whatsapp联系人信息, 批量同步联系人信息结束：{}", LOG_PREFIX, JSON.toJSONString(contactTypeFieldValueList));
            return null;
        }

        ContactTypeFiledValue contactTypeFiledValue = contactTypeFieldValueList.stream()
                .filter(value -> ContactTypeCodeConstants.WHATSAPP.equals(value.getContactTypeCode()) && StringUtils.isNotBlank(value.getContactTypeCode()))
                .findFirst()
                .orElse(null);
        if (Objects.isNull(contactTypeFiledValue)) {
            log.info("{}, 无新增whatsapp联系人信息, 批量同步联系人信息结束", LOG_PREFIX);
            return null;
        }
        return contactTypeFiledValue;
    }

    /**
     * 获取重复的whatsapp号
     *
     * @param chatNumber   whatsapp信息
     * @param sysContactVo 联系人信息
     * @return 重复的whatsapp号
     */
    private List<Long> getRepeatWhatsappContactId(String chatNumber, SysContactVo sysContactVo) {
        // 判断是否存在重复的whatsapp号
        List<Long> repeateWhatsappContactIdList = Lists.newArrayList();
        List<SysContactVo> contactList =
                sysContactService.getContactAndFieldValueByModuleIds(Collections.singletonList(sysContactVo.getModuleId()));
        for (SysContactVo contactVo : contactList) {
            if (Objects.equals(contactVo.getContactId(), sysContactVo.getContactId())) {
                continue;
            }
            ContactTypeFiledValue whatsappValue = contactVo.getContactTypeList().stream()
                    .filter(value -> ContactTypeCodeConstants.WHATSAPP.equals(value.getContactTypeCode()))
                    .filter(value -> chatNumber.equals(ArchiveChatRelationUtil.preprocessWhatsAppNumber(value.getValue())))
                    .findFirst()
                    .orElse(null);
            if (Objects.nonNull(whatsappValue)) {
                repeateWhatsappContactIdList.add(whatsappValue.getContactId());
            }
        }
        return repeateWhatsappContactIdList;
    }

    /**
     * 匹配whatsapp号且保存数据
     *
     * @param chatNumber         whatsapp号
     * @param sysContactVo       联系人信息
     * @param sourceBillTypeEnum 源单据类型枚举
     */
    private void matchWhatsappAndPreserveData(String chatNumber, SysContactVo sysContactVo, BizSourceBillTypeEnum sourceBillTypeEnum) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<ChatDataDto> addChatDataList = getOrgContactWhatsappList(Collections.singletonList(chatNumber), user.getOrgId());
        if (CollUtil.isEmpty(addChatDataList)) {
            log.info("{}, 新增联系人获取whatsapp联系人没有匹配到对应的数据, 组织：{} whatsapp信息{}, 返回数据：{}",
                    LOG_PREFIX, sysContactVo.getOrgId(), chatNumber, JSON.toJSONString(addChatDataList));
            return;
        }

        // 查询数据库的数据
        List<Long> chatContactIdList = addChatDataList.stream().map(ChatDataDto::getChatContactId).toList();
        List<ArchiveChatRelation> list = archiveChatRelationCommonService.listByChatIdContactIdAndArchiveType(chatContactIdList,
                sourceBillTypeEnum.getValue(), user.getOrgId());
        Map<Long, List<ArchiveChatRelation>> chatContactIdMap = list.stream().collect(Collectors.groupingBy(ArchiveChatRelation::getChatContactId));

        List<ArchiveChatRelation> insertBatchList = Lists.newArrayList();
        for (ChatDataDto chatDataDto : addChatDataList) {
            SysContactWhatsAppVo sysContactWhatsAppVo = new SysContactWhatsAppVo();
            BeanUtils.copyProperties(sysContactVo, sysContactWhatsAppVo);
            ArchiveChatRelation archiveChatRelation = buildArchiveChatRelation(chatDataDto, sysContactWhatsAppVo,
                    sourceBillTypeEnum, !chatContactIdMap.containsKey(chatDataDto.getChatContactId()));
            insertBatchList.add(archiveChatRelation);
        }

        if (CollUtil.isNotEmpty(insertBatchList)) {
            baseMapper.insertBatchSomeColumn(insertBatchList);
        }
    }

    private Long resolveArchiveOrgId(ArchiveUpsertVo archiveUpsertVo) {
        if (Objects.nonNull(archiveUpsertVo) && Objects.nonNull(archiveUpsertVo.getOperateContext())
                && Objects.nonNull(archiveUpsertVo.getOperateContext().getOrgId())) {
            return archiveUpsertVo.getOperateContext().getOrgId();
        }
        return resolveCurrentOrgId();
    }

    private Long resolveCurrentOrgId() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (Objects.nonNull(simpleUser) && Objects.nonNull(simpleUser.getOrgId())) {
            return simpleUser.getOrgId();
        }
        return null;
    }

    private void applyArchiveOperateContext(ArchiveUpsertVo archiveUpsertVo) {
        if (Objects.isNull(archiveUpsertVo) || Objects.isNull(archiveUpsertVo.getOperateContext())) {
            return;
        }
        ArchiveOperateContext operateContext = archiveUpsertVo.getOperateContext();
        if (Objects.isNull(operateContext.getTenantId()) || Objects.isNull(operateContext.getOrgId())) {
            return;
        }
        SecurityUserInfo userInfo = SecurityUserInfo.build(operateContext.getTenantId(), operateContext.getOrgId(),
                operateContext.getOperatorId());
        userInfo.setRealName(operateContext.getOperatorName());
        HuakeSecurityContextHolder.setContext(userInfo);
    }

    private void restoreSecurityContext(SecurityUserInfo previousUser) {
        if (Objects.isNull(previousUser)) {
            HuakeSecurityContextHolder.clearContext();
            return;
        }
        HuakeSecurityContextHolder.setContext(previousUser);
    }

    /**
     * 根据组织id和whatsapp号获取组织下所有whatsapp联系人信息
     *
     * @param chatNumberList whatsapp号
     * @param orgId          当前组织id
     * @return whatsapp联系人信息
     */
    private List<ChatDataDto> getOrgContactWhatsappList(List<String> chatNumberList, Long orgId) {
        if (CollUtil.isEmpty(chatNumberList)) {
            return Lists.newArrayList();
        }
        ContactReqDto contactReqDto = new ContactReqDto();
        contactReqDto.setOrgId(orgId);
        contactReqDto.setNumbers(chatNumberList);
        List<ChatDataDto> result = null;
        try {
            BaseResult<List<ContactResDto>> listBaseResult = remoteContactService.listByNumber(contactReqDto);
            if (listBaseResult.isSuccess()) {
                List<ContactResDto> resultList = listBaseResult.getData();
                if (CollUtil.isNotEmpty(resultList)) {
                    result = BeanUtil.copyToList(resultList, ChatDataDto.class);
                }
            }
            log.info("{}, 获取组织下所有whatsapp联系人信息, 组织：{} whatsapp信息{}, 获取数据：{}", LOG_PREFIX, orgId, chatNumberList, JSON.toJSONString(result));
        } catch (Exception e) {
            log.error("{}, 获取组织下所有whatsapp联系人信息异常, 组织：{} whatsapp信息{}, 异常信息：{}", LOG_PREFIX, orgId, chatNumberList, e);
        }
        return result;
    }

    /**
     * 获取档案有效的whatsapp联系人信息
     *
     * @param archiveContactUpsertVo 当个修改档案参数
     * @return 档案有效的whatsapp联系人信息
     */
    private List<SysContactWhatsAppVo> filterValidWhatsappContact(ArchiveUpsertVo archiveContactUpsertVo) {
        // 数据库存储的联系人信息
        ArchiveContactQueryVo archiveContactQueryVo = new ArchiveContactQueryVo(Collections.singletonList(archiveContactUpsertVo.getBillId()),
                SourceBillTypeConvertUtil.getModuleNameByBizSourceBillTypeEnum(archiveContactUpsertVo.getSourceBillTypeEnum()), ContactTypeCodeConstants.WHATSAPP);
        List<SysContactWhatsAppVo> archiveContactList = archiveCommonMapper.getArchiveContactList(archiveContactQueryVo);
        return filterValidWhatsappContact(archiveContactList);
    }

    /**
     * 批量处理档案有效whatsapp联系人信息
     *
     * @param archiveBatchContactUpsertVo 批量修改档案参数
     * @return 批量处理档案有效whatsapp联系人信息
     */
    private List<SysContactWhatsAppVo> filterBatchValidWhatsappContact(ArchiveBatchRecoverUpsertVo archiveBatchContactUpsertVo) {
        // 数据库存储的联系人信息
        ArchiveContactQueryVo archiveContactQueryVo = new ArchiveContactQueryVo(archiveBatchContactUpsertVo.getBillIdList(),
                SourceBillTypeConvertUtil.getModuleNameByBizSourceBillTypeEnum(archiveBatchContactUpsertVo.getSourceBillTypeEnum()), ContactTypeCodeConstants.WHATSAPP);
        List<SysContactWhatsAppVo> archiveContactList = archiveCommonMapper.getArchiveContactList(archiveContactQueryVo);
        return filterValidWhatsappContact(archiveContactList);
    }

    /**
     * 通用批量处理档案有效whatsapp联系人信息
     *
     * @param archiveContactList 档案whatsapp联系人信息
     * @return 处理后的whatsapp联系人信息
     */
    private List<SysContactWhatsAppVo> filterValidWhatsappContact(List<SysContactWhatsAppVo> archiveContactList) {
        // 根据模块分组
        Map<Long, List<SysContactWhatsAppVo>> moduleIdMap = archiveContactList.stream().collect(Collectors.groupingBy(SysContactWhatsAppVo::getModuleId));
        List<SysContactWhatsAppVo> result = Lists.newArrayList();
        for (Map.Entry<Long, List<SysContactWhatsAppVo>> entry : moduleIdMap.entrySet()) {
            // 判断是否存在重复的whatsapp号码
            Map<String, List<SysContactWhatsAppVo>> whatsappMap = entry.getValue().stream().collect(Collectors.groupingBy(SysContactWhatsAppVo::getFieldValue));
            whatsappMap.entrySet().removeIf(entryTmp -> CollUtil.size(entryTmp.getValue()) > 1);
            result.addAll(entry.getValue().stream().filter(archive -> whatsappMap.containsKey(archive.getFieldValue())).toList());
        }
        return result;
    }

    /**
     * 处理增删该数据
     *
     * @param archiveContactUpsertVo  批量修改档案参数
     * @param archiveContactList      档案有效的whatsapp联系人信息
     * @param archiveChatRelationList 档案联系人关系信息
     */
    private void dealWithArchiveAddDelModifyData(ArchiveUpsertVo archiveContactUpsertVo, List<SysContactWhatsAppVo> archiveContactList,
                                                 List<ArchiveChatRelation> archiveChatRelationList) {
        List<SysContactWhatsAppVo> addWhatsappContact = Lists.newArrayList();
        List<SysContactWhatsAppVo> updateWhatsappContact = Lists.newArrayList();
        Map<Long, ArchiveChatRelation> contactIdMap = archiveChatRelationList.stream()
                .collect(Collectors.toMap(ArchiveChatRelation::getArchiveContactId, archiveChatRelation -> archiveChatRelation, (v1, v2) -> v1));

        // 调整数据
        for (SysContactWhatsAppVo contactWhatsAppVo : archiveContactList) {
            ArchiveChatRelation archiveChatRelation = contactIdMap.get(contactWhatsAppVo.getContactId());
            if (Objects.isNull(archiveChatRelation)) {
                addWhatsappContact.add(contactWhatsAppVo);
                continue;
            }
            if (!ArchiveChatRelationUtil.isWhatsAppEqual(archiveChatRelation.getChatNumber(), contactWhatsAppVo.getFieldValue())) {
                updateWhatsappContact.add(contactWhatsAppVo);
            }
        }

        // 获取删除的联系人
        List<Long> dbContactIdList = archiveContactList.stream().map(SysContactWhatsAppVo::getContactId).toList();
        List<Long> deleteWhatsappContactId = archiveChatRelationList.stream()
                .map(ArchiveChatRelation::getArchiveContactId).filter(archiveContactId -> !dbContactIdList.contains(archiveContactId))
                .collect(Collectors.toList());

        // 先删除后新增关联关系
        for (SysContactWhatsAppVo contactWhatsAppVo : updateWhatsappContact) {
            deleteWhatsappContactId.add(contactWhatsAppVo.getContactId());
            addWhatsappContact.add(contactWhatsAppVo);
        }

        Long orgId = archiveContactList.stream().map(SysContactWhatsAppVo::getOrgId).findFirst().orElse(0L);
        // 删除无用的关联关系
        archiveChatRelationCommonService.removeByArchiveContactIdList(deleteWhatsappContactId, orgId);
        // 获取新增的数据
        if (CollUtil.isNotEmpty(addWhatsappContact)) {
            List<String> whatsappList = addWhatsappContact.stream().map(contactWhatsAppVo -> ArchiveChatRelationUtil.preprocessWhatsAppNumber(contactWhatsAppVo.getFieldValue())).toList();
            List<ChatDataDto> addChatDataList = getOrgContactWhatsappList(whatsappList, orgId);
            handlerArchiveCommonChat(addWhatsappContact, addChatDataList, archiveContactUpsertVo.getSourceBillTypeEnum(), true);
        }
    }

    /**
     * 判断当前档案是否存在whatsapp号码重复
     *
     * @param moduleId   档案id
     * @param moduleName 档案类型
     * @param chatNumber whatsapp号码
     * @return 是否存在whatsapp号码重复
     */
    private List<Long> archiveWhatsappNumberDuplicate(Long moduleId, String moduleName, String chatNumber) {
        ArchiveContactQueryVo archiveContactQueryVo = new ArchiveContactQueryVo(Collections.singletonList(moduleId), moduleName, ContactTypeCodeConstants.WHATSAPP);
        List<SysContactWhatsAppVo> archiveContactList = archiveCommonMapper.getArchiveContactList(archiveContactQueryVo);
        // 判断是否存在重复的whatsapp号码
        List<SysContactWhatsAppVo> list = archiveContactList.stream()
                .filter(archive -> ArchiveChatRelationUtil.isWhatsAppEqual(archive.getFieldValue(), chatNumber))
                .toList();
        return list.stream().map(SysContact::getContactId).toList();
    }

    /**
     * 获取未关联的whatsapp号码
     *
     * @param orgId           组织id
     * @param addChatDataList 新增的whatsapp信息
     * @return 未关联的whatsapp号码
     */
    private List<ChatDataDto> getNotExistsChatData(Long orgId, List<ChatDataDto> addChatDataList) {
        List<Long> chatContactIdList = addChatDataList.stream().map(ChatDataDto::getChatContactId).collect(Collectors.toSet()).stream().toList();
        if (CollUtil.isEmpty(chatContactIdList)) {
            return Lists.newArrayList();
        }
        List<ArchiveChatRelation> archiveChatRelationList = archiveChatRelationCommonService.listByChatIdContactIdAndArchiveType(chatContactIdList, null, orgId);
        List<Long> dbChatContactIdList = archiveChatRelationList.stream().map(ArchiveChatRelation::getChatContactId).toList();
        return addChatDataList.stream().filter(addChatData -> !dbChatContactIdList.contains(addChatData.getChatContactId()))
                .toList();
    }

    /**
     * 构建档案whatsapp关系
     *
     * @param chatDataDto       whatsapp信息
     * @param contactWhatsAppVo 档案whatsapp信息
     * @param billTypeEnum      单据类型
     * @param isPrimary         是否主whatsapp
     * @return 档案whatsapp关系
     */
    private ArchiveChatRelation buildArchiveChatRelation(ChatDataDto chatDataDto,
                                                         SysContactWhatsAppVo contactWhatsAppVo,
                                                         BizSourceBillTypeEnum billTypeEnum,
                                                         boolean isPrimary) {
        return ArchiveChatRelation.builder()
                .chatContactId(chatDataDto.getChatContactId())
                .chatNumber(ArchiveChatRelationUtil.preprocessWhatsAppNumber(chatDataDto.getChatNumber()))
                .billType(billTypeEnum.getValue())
                .billId(contactWhatsAppVo.getModuleId())
                .archiveContactId(contactWhatsAppVo.getContactId())
                .primaryWhatsapp(isPrimary)
                .createTime(new Date())
                .orgId(contactWhatsAppVo.getOrgId())
                .tenantId(contactWhatsAppVo.getTenantId())
                .build();
    }
}
