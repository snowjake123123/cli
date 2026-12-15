package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.dao.ArchiveChatRelationMapper;
import com.huake.erp.common.dao.ArchiveCommonMapper;
import com.huake.erp.common.entity.ArchiveChatRelation;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.util.ArchiveChatRelationUtil;
import com.huake.erp.common.util.SourceBillTypeConvertUtil;
import com.huake.erp.common.vo.ArchiveActiveAssociationVo;
import com.huake.erp.common.vo.ArchiveActiveVo;
import com.huake.erp.common.vo.ArchiveContactQueryVo;
import com.huake.erp.common.vo.ArchiveOperateContext;
import com.huake.erp.common.vo.ArchiveUpsertVo;
import com.huake.erp.crm.service.CrmFollowupChatService;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.vo.resp.SysContactWhatsAppVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 主动设置沟通和档案的关联关系服务类
 *
 * @author heyangyang
 * @since 2025-11-28
 */

@Service
@Slf4j
public class ArchiveChatRelationActiveService extends ServiceImpl<ArchiveChatRelationMapper, ArchiveChatRelation> {

    @Resource
    private SysContactService sysContactService;
    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;
    @Resource
    private ArchiveCommonMapper archiveCommonMapper;
    @Resource
    private SysAuxiliaryService auxiliaryService;
    @Resource
    private ArchiveChatRelationService archiveChatRelationService;
    @Resource
    private ArchiveChatRelationCommonService archiveChatRelationCommonService;
    @Resource
    private ArchiveChatRelationActivePromptService archiveChatRelationActivePromptService;
    @Resource
    private CrmFollowupChatService crmFollowupChatService;

    /**
     * 创建关联关系
     *
     * @param archiveActiveAssociationVo 档案主动设置联系关系
     * @return 创建结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> createAssociation(ArchiveActiveAssociationVo archiveActiveAssociationVo) {
        // 校验是否通过，不通过直接返回
        BaseResult<String> verifyResult = archiveChatRelationActivePromptService.verifyPrompt(archiveActiveAssociationVo);
        if (!verifyResult.isSuccess()) {
            return verifyResult;
        }

        SysContact sysContact = validateAndGetContact(archiveActiveAssociationVo.getArchiveContactId());
        if (sysContact == null) {
            return BaseResult.ofFail(CommonErrorCode.CONTACT_NOT_EXISTS);
        }

        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<SysContactWhatsAppVo> archiveContactList = getWhatsAppContacts(sysContact);

        // 处理联系人信息（新增或修改）
        handleContactInformation(archiveActiveAssociationVo, archiveContactList, user);

        // 删除重复的数据
        delContactInformation(archiveContactList, archiveActiveAssociationVo);

        // 查询当前档案下的Whatsapp联系人主whatsapp账号信息
        BizSourceBillTypeEnum bizSourceBillTypeEnum = SourceBillTypeConvertUtil.getBizSourceBillTypeEnumByModuleName(sysContact.getModuleName());
        List<ArchiveChatRelation> primaryArchiveChatRelationList = archiveChatRelationCommonService.listPrimaryArchiveWhatsappList(sysContact.getModuleId(),
                bizSourceBillTypeEnum.getValue(), archiveActiveAssociationVo.getChatNumber(), user.getOrgId());

        // 新增whatsapp和联系人的关联关系
        archiveChatRelationService.updateArchive(new ArchiveUpsertVo(sysContact.getModuleId(),
                bizSourceBillTypeEnum, OperateTypeEnum.EDIT,
                ArchiveOperateContext.of(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName())));

        // 设置主主Whatsapp信息
        handlerPrimaryWhatsapp(archiveActiveAssociationVo, sysContact, primaryArchiveChatRelationList);
        if (bizSourceBillTypeEnum == BizSourceBillTypeEnum.CUSTOMER
                && Boolean.TRUE.equals(archiveActiveAssociationVo.getPrimaryWhatsapp())
                && primaryArchiveChatRelationList.stream().noneMatch(relation -> Objects.equals(
                        relation.getChatContactId(), archiveActiveAssociationVo.getChatContactId())
                        && Objects.equals(relation.getArchiveContactId(), archiveActiveAssociationVo.getArchiveContactId()))) {
            crmFollowupChatService.associated(sysContact.getModuleId(), null, user.getOrgId(), user.getTenantId());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 删除关联关系
     *
     * @param archiveActiveVo 档案主动设置联系关系
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> deleteAssociation(ArchiveActiveVo archiveActiveVo) {
        SysContact sysContact = sysContactService.getById(archiveActiveVo.getArchiveContactId());
        if (sysContact == null) {
            return BaseResult.ofFail(CommonErrorCode.CONTACT_NOT_EXISTS);
        }

        List<SysContactWhatsAppVo> archiveContactList = getArchiveContactList(archiveActiveVo.getArchiveContactId());
        if (CollUtil.isEmpty(archiveContactList)) {
            return BaseResult.ofSuccess();
        }

        // 删除档案联系人whatsapp数据
        List<Long> fieldIdList = archiveContactList.stream().map(SysContactWhatsAppVo::getFieldId).toList();
        contactTypeFiledValueService.removeByIds(fieldIdList);

        // 删除档案联系人关系
        List<Long> contactIdList = archiveContactList.stream().map(SysContactWhatsAppVo::getContactId).toList();
        archiveChatRelationCommonService.removeByArchiveContactIdList(contactIdList, sysContact.getOrgId());
        return BaseResult.ofSuccess();
    }

    /**
     * 获取WhatsApp联系人列表
     *
     * @param sysContact 系统联系人
     * @return WhatsApp联系人列表
     */
    private List<SysContactWhatsAppVo> getWhatsAppContacts(SysContact sysContact) {
        ArchiveContactQueryVo queryVo = new ArchiveContactQueryVo(
                Collections.singletonList(sysContact.getModuleId()),
                sysContact.getModuleName(),
                ContactTypeCodeConstants.WHATSAPP);
        return archiveCommonMapper.getArchiveContactList(queryVo);
    }

    /**
     * 处理联系人信息（新增或修改）
     *
     * @param archiveActiveAssociationVo 档案主动设置联系关系
     * @param archiveContactList         档案联系人列表
     * @param user                       用户信息
     */
    private void handleContactInformation(ArchiveActiveAssociationVo archiveActiveAssociationVo,
                                         List<SysContactWhatsAppVo> archiveContactList,
                                          SimpleUserInfo user) {
        boolean isExistingContact = archiveContactList.stream()
                .anyMatch(contact -> Objects.equals(contact.getContactId(), archiveActiveAssociationVo.getArchiveContactId()));

        if (isExistingContact) {
            // 修改联系人信息
            editContactInformation(archiveActiveAssociationVo, archiveContactList);
            return;
        }
        // 新增联系人信息
        addContactInformation(archiveActiveAssociationVo, user);
    }

    /**
     * 修改联系人信息
     *
     * @param archiveActiveAssociationVo 档案主动设置联系关系
     * @param archiveContactList         档案联系人列表
     */
    private void editContactInformation(ArchiveActiveAssociationVo archiveActiveAssociationVo, List<SysContactWhatsAppVo> archiveContactList) {
        SysContactWhatsAppVo contactWhatsAppVo = archiveContactList.stream()
                .filter(contact -> Objects.equals(contact.getContactId(), archiveActiveAssociationVo.getArchiveContactId()))
                .findFirst()
                .orElse(null);
        if (contactWhatsAppVo != null) {
            ContactTypeFiledValue contactTypeFiledValue = new ContactTypeFiledValue();
            contactTypeFiledValue.setId(contactWhatsAppVo.getFieldId());
            contactTypeFiledValue.setCleanValue(ArchiveChatRelationUtil.preprocessWhatsAppNumber(archiveActiveAssociationVo.getChatNumber()));
            contactTypeFiledValue.setValue(archiveActiveAssociationVo.getChatNumber());
            contactTypeFiledValueService.updateById(contactTypeFiledValue);
        }
    }

    /**
     * 删除联系人信息
     *
     * @param archiveContactList         档案联系人列表
     * @param archiveActiveAssociationVo 档案主动设置联系关系
     */
    private void delContactInformation(List<SysContactWhatsAppVo> archiveContactList, ArchiveActiveAssociationVo archiveActiveAssociationVo) {
        List<Long> delFieldIdList = archiveContactList.stream()
                .filter(contact -> ArchiveChatRelationUtil.isWhatsAppEqual(contact.getFieldValue(), archiveActiveAssociationVo.getChatNumber()))
                .filter(contact -> !Objects.equals(contact.getContactId(), archiveActiveAssociationVo.getArchiveContactId()))
                .map(SysContactWhatsAppVo::getFieldId)
                .toList();

        // 删除多余的数据
        if (CollUtil.isNotEmpty(delFieldIdList)) {
            contactTypeFiledValueService.removeByIds(delFieldIdList);
        }
    }

    /**
     * 新增联系人信息
     *
     * @param archiveActiveAssociationVo 档案主动设置联系关系
     * @param user                       用户信息
     */
    private void addContactInformation(ArchiveActiveAssociationVo archiveActiveAssociationVo, SimpleUserInfo user) {
        Map<String, MAuxiliary> contactAuxMap = auxiliaryService.getContactAuxMap();
        MAuxiliary auxiliary = contactAuxMap.get(ContactTypeCodeConstants.WHATSAPP);
        Long axuId = 0L;
        String auxName = StringUtils.EMPTY;
        if (auxiliary != null) {
            axuId = auxiliary.getId();
            auxName = auxiliary.getCnName();
        }

        ContactTypeFiledValue contactTypeFiledValue = new ContactTypeFiledValue();
        contactTypeFiledValue.setContactId(archiveActiveAssociationVo.getArchiveContactId());
        contactTypeFiledValue.setModuleName(ContactTypeCodeConstants.WHATSAPP);
        contactTypeFiledValue.setAuxId(axuId);
        contactTypeFiledValue.setAuxName(auxName);
        contactTypeFiledValue.setContactTypeCode(ContactTypeCodeConstants.WHATSAPP);
        contactTypeFiledValue.setValue(archiveActiveAssociationVo.getChatNumber());
        contactTypeFiledValue.setCleanValue(ArchiveChatRelationUtil.preprocessWhatsAppNumber(archiveActiveAssociationVo.getChatNumber()));
        contactTypeFiledValue.setOrgId(user.getOrgId());
        contactTypeFiledValue.setTenantId(user.getTenantId());
        contactTypeFiledValueService.save(contactTypeFiledValue);
    }

    /**
     * 获取联系人信息
     *
     * @param archiveContactId 档案联系人id
     * @return 联系人信息
     */
    private List<SysContactWhatsAppVo> getArchiveContactList(Long archiveContactId) {
        ArchiveContactQueryVo queryVo = new ArchiveContactQueryVo(archiveContactId, ContactTypeCodeConstants.WHATSAPP);
        return archiveCommonMapper.getArchiveContactList(queryVo);
    }

    /**
     * 处理主关联Whatsapp
     *
     * @param archiveActiveAssociationVo     档案主动设置联系关系
     * @param sysContact                     联系人信息
     * @param primaryArchiveChatRelationList 已存在档案的主联系人信息
     */
    private void handlerPrimaryWhatsapp(ArchiveActiveAssociationVo archiveActiveAssociationVo, SysContact sysContact, List<ArchiveChatRelation> primaryArchiveChatRelationList) {
        // 非主关联
        if (BooleanUtil.isFalse(archiveActiveAssociationVo.getPrimaryWhatsapp())) {
            return;
        }

        // 需要调整主关联信息的whatsapp联系人信息
        List<Long> chatContactIdList = primaryArchiveChatRelationList.stream()
                .map(ArchiveChatRelation::getChatContactId)
                .collect(Collectors.toList());
        chatContactIdList.add(archiveActiveAssociationVo.getChatContactId());

        BizSourceBillTypeEnum sourceBillTypeEnum = SourceBillTypeConvertUtil.getBizSourceBillTypeEnumByModuleName(sysContact.getModuleName());

        // 将档案联系人对应的whatsapp号设置为普通关联
        LambdaUpdateWrapper<ArchiveChatRelation> updateRelationWrapper = new LambdaUpdateWrapper<ArchiveChatRelation>()
                .set(ArchiveChatRelation::getPrimaryWhatsapp, false)
                .in(ArchiveChatRelation::getChatContactId, chatContactIdList)
                .eq(ArchiveChatRelation::getBillType, sourceBillTypeEnum.getValue())
                .eq(ArchiveChatRelation::getChatNumber, ArchiveChatRelationUtil.preprocessWhatsAppNumber(archiveActiveAssociationVo.getChatNumber()));
        update(updateRelationWrapper);

        // 将档案联系人whatsapp信息设置为主关联
        LambdaUpdateWrapper<ArchiveChatRelation> updatePrimaryRelationWrapper = new LambdaUpdateWrapper<ArchiveChatRelation>()
                .set(ArchiveChatRelation::getPrimaryWhatsapp, true)
                .eq(ArchiveChatRelation::getChatNumber, ArchiveChatRelationUtil.preprocessWhatsAppNumber(archiveActiveAssociationVo.getChatNumber()))
                .in(ArchiveChatRelation::getChatContactId, chatContactIdList)
                .eq(ArchiveChatRelation::getBillType, sourceBillTypeEnum.getValue())
                .eq(ArchiveChatRelation::getArchiveContactId, archiveActiveAssociationVo.getArchiveContactId());
        update(updatePrimaryRelationWrapper);
    }

    /**
     * 验证并获取联系人信息
     *
     * @param contactId 联系人ID
     * @return 联系人信息，如果不存在则返回null
     */
    private SysContact validateAndGetContact(Long contactId) {
        if (contactId == null) {
            return null;
        }
        return sysContactService.getById(contactId);
    }

}
