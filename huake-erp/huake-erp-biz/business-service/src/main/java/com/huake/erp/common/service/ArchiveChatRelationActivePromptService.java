package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.util.BooleanUtils;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.business.util.ServiceTemplateContext;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.dao.ArchiveChatRelationMapper;
import com.huake.erp.common.dao.ArchiveCommonMapper;
import com.huake.erp.common.entity.ArchiveChatRelation;
import com.huake.erp.common.util.ArchiveChatRelationUtil;
import com.huake.erp.common.util.SourceBillTypeConvertUtil;
import com.huake.erp.common.vo.ArchiveActiveAssociationVo;
import com.huake.erp.common.vo.ArchiveActiveVo;
import com.huake.erp.common.vo.ArchiveContactQueryVo;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.resp.SysContactWhatsAppVo;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 主动设置沟通和档案的关联关系服务类
 *
 * @author heyangyang
 * @since 2025-11-28
 */

@Service
@Slf4j
public class ArchiveChatRelationActivePromptService extends ServiceImpl<ArchiveChatRelationMapper, ArchiveChatRelation> {

    @Resource
    private SysContactService sysContactService;
    @Resource
    private ArchiveCommonMapper archiveCommonMapper;
    @Resource
    private ArchiveChatRelationCommonService archiveChatRelationCommonService;
    @Resource
    private ServiceTemplateContext serviceTemplateContext;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private MessageSource messageSource;

    /**
     * 修改档案WhatsApp的提示语
     *
     * @param archiveActiveAssociationVo 修改的数据
     * @return 返回提示数据
     */
    public BaseResult<String> verifyPrompt(ArchiveActiveAssociationVo archiveActiveAssociationVo) {
        SysContact sysContact = sysContactService.getById(archiveActiveAssociationVo.getArchiveContactId());
        if (Objects.isNull(sysContact)) {
            return BaseResult.ofFail(CommonErrorCode.CONTACT_NOT_EXISTS);
        }

        ArchiveContactQueryVo queryVo = new ArchiveContactQueryVo(Collections.singletonList(sysContact.getModuleId()), sysContact.getModuleName(), ContactTypeCodeConstants.WHATSAPP);
        List<SysContactWhatsAppVo> archiveContactList = archiveCommonMapper.getArchiveContactList(queryVo);

        // 要更新WhatsApp的分管人
        SysContactWhatsAppVo currentContact = archiveContactList.stream()
                .filter(item -> item.getContactId().equals(archiveActiveAssociationVo.getArchiveContactId()))
                .findFirst().orElse(null);

        // 重复的WhatsApp号码
        List<SysContactWhatsAppVo> repeatContactList = archiveContactList.stream()
                .filter(item -> ArchiveChatRelationUtil.isWhatsAppEqual(item.getFieldValue(), archiveActiveAssociationVo.getChatNumber()))
                .toList();

        // 存在重复的WhatsApp号码
        if (repeatContactList.size() > 1) {
            return BaseResult.ofFail(CommonErrorCode.CONTACT_WHATSAPP_REPEAT);
        }

        // 将要替换的数据
        SysContactWhatsAppVo deleteWhatsAppContact = null;
        if (repeatContactList.size() == 1) {
            deleteWhatsAppContact = repeatContactList.get(0);
        } else if (Objects.nonNull(currentContact)) {
            deleteWhatsAppContact = currentContact;
        }

        // 获取提示信息
        String result = getPromptMessage(sysContact, currentContact, archiveActiveAssociationVo, deleteWhatsAppContact);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 删除档案WhatsApp关联关系的提示语
     *
     * @param archiveActiveVo 删除的数据
     * @return 提示语数据
     */
    public BaseResult<String> deleteVerifyPrompt(ArchiveActiveVo archiveActiveVo) {
        SysContact sysContact = sysContactService.getById(archiveActiveVo.getArchiveContactId());
        if (Objects.isNull(sysContact)) {
            return BaseResult.ofFail(CommonErrorCode.CONTACT_NOT_EXISTS);
        }
        BizSourceBillTypeEnum sourceBillTypeEnum = SourceBillTypeConvertUtil.getBizSourceBillTypeEnumByModuleName(sysContact.getModuleName());
        List<ArchiveChatRelation> archiveChatRelationList = archiveChatRelationCommonService.listByChatIdContactIdAndArchiveIdType(archiveActiveVo.getChatContactId(),
                archiveActiveVo.getArchiveContactId(), sourceBillTypeEnum.getValue(), sysContact.getOrgId());
        if (CollUtil.isEmpty(archiveChatRelationList)) {
            return BaseResult.ofFail(CommonErrorCode.CONTACT_ARCHIVE_NOT_EXISTS);
        }

        // 取消主关联提示
        ArchiveChatRelation archiveChatRelation = archiveChatRelationList.get(0);
        ErrorCodeModel errorCodeModel = CommonErrorCode.CANCEL_PRIMARY_RELATION_PROMPT;
        // 取消普通关联
        if (BooleanUtils.isFalse(archiveChatRelation.getPrimaryWhatsapp())) {
            errorCodeModel = CommonErrorCode.CANCEL_NORMAL_RELATION_PROMPT;
        }
        String promptMsg = getMessage(errorCodeModel,
                i18nConverter.convertConstant(sourceBillTypeEnum.getI18nKey(), UserLocaleContextHolder.getLocale()),
                getArchiveNameByArchiveIdAndType(sysContact.getModuleId(), sourceBillTypeEnum), sysContact.getContactName());
        return BaseResult.ofSuccess(promptMsg);
    }

    /**
     * 普通关联的提示
     *
     * @param sysContact                 当前档案信息
     * @param currentContact             当前操作的WhatsApp
     * @param archiveActiveAssociationVo 将要修改的数据
     * @param deleteWhatsAppContact      将要替换的数据
     * @return 错误码或者给提示数据赋值
     */
    private String normalAssociationPrompt(SysContact sysContact, SysContactWhatsAppVo currentContact,
                                           ArchiveActiveAssociationVo archiveActiveAssociationVo, SysContactWhatsAppVo deleteWhatsAppContact) {
        // 修改的值是一致的，直接通过
        if (Objects.nonNull(currentContact) && ArchiveChatRelationUtil.isWhatsAppEqual(currentContact.getFieldValue(), archiveActiveAssociationVo.getChatNumber())) {
            return StringUtils.EMPTY;
        }
        List<Long> archiveContactIds = Lists.newArrayList(archiveActiveAssociationVo.getArchiveContactId());
        if (Objects.nonNull(deleteWhatsAppContact)) {
            archiveContactIds.add(deleteWhatsAppContact.getContactId());
        }
        if (Objects.nonNull(currentContact)) {
            archiveContactIds.add(currentContact.getContactId());
        }

        // 获取已有关联的数据
        BizSourceBillTypeEnum bizSourceBillTypeEnum = SourceBillTypeConvertUtil.getBizSourceBillTypeEnumByModuleName(sysContact.getModuleName());

        // 档案名称
        String archiveName = getArchiveNameByArchiveIdAndType(sysContact.getModuleId(), bizSourceBillTypeEnum);
        String currentWhatsApp = Objects.nonNull(currentContact) ? currentContact.getFieldValue() : StringUtils.EMPTY;

        // 不存在已关联的联系人
        if (Objects.isNull(deleteWhatsAppContact)) {
            return handleNoDeleteContactCase(currentContact, bizSourceBillTypeEnum, archiveName, archiveActiveAssociationVo, currentWhatsApp);
        }

        if (Objects.isNull(currentContact)) {
            return getMessage(CommonErrorCode.EXIST_CONTACT_CURRENT_WHATSAPP_EMPTY_PROMPT,
                    i18nConverter.convertConstant(bizSourceBillTypeEnum.getI18nKey(), UserLocaleContextHolder.getLocale()), archiveName, deleteWhatsAppContact.getContactName());
        }

        // 存在已关联的联系人
        List<ArchiveChatRelation> archiveChatRelationList = archiveChatRelationCommonService.listByChatIdAndBillIdList(archiveContactIds, sysContact.getModuleId(),
                bizSourceBillTypeEnum.getValue(), sysContact.getOrgId());
        Map<Long, ArchiveChatRelation> archiveContactIdMap = archiveChatRelationList.stream()
                .collect(Collectors.toMap(ArchiveChatRelation::getArchiveContactId, Function.identity()));
        // 当前需要替换的WhatsApp联系人未关联关系
        ErrorCodeModel errorCodeModel = CommonErrorCode.EXIST_CONTACT_CURRENT_WHATSAPP_NOT_EMPTY_RELATION_PROMPT;
        if (!archiveContactIdMap.containsKey(currentContact.getContactId())) {
            errorCodeModel = CommonErrorCode.EXIST_CONTACT_CURRENT_WHATSAPP_NOT_EMPTY_NOT_RELATION_PROMPT;
        }
        return getMessage(errorCodeModel,
                i18nConverter.convertConstant(bizSourceBillTypeEnum.getI18nKey(), UserLocaleContextHolder.getLocale()),
                archiveName, deleteWhatsAppContact.getContactName(), currentContact.getContactName(), currentContact.getFieldValue(), archiveActiveAssociationVo.getChatNumber());
    }

    /**
     * 主关联的提示
     *
     * @param currentContact             当前操作的WhatsApp
     * @param archiveActiveAssociationVo 将要修改的数据
     * @return 错误码或者给提示数据赋值
     */
    private String primaryAssociationPrompt(SysContactWhatsAppVo currentContact, ArchiveActiveAssociationVo archiveActiveAssociationVo) {
        // 如果当前档案没有WhatsApp信息 则直接忽略
        if (Objects.isNull(currentContact)) {
            return StringUtils.EMPTY;
        }
        // 判断当前WhhatsApp号是否存在主关联，不存在主关联则直接放心
        BizSourceBillTypeEnum bizSourceBillTypeEnum = SourceBillTypeConvertUtil.getBizSourceBillTypeEnumByModuleName(currentContact.getModuleName());
        List<ArchiveChatRelation> archiveChatRelationList = archiveChatRelationCommonService.listByChatIdContactIdAndArchiveType(
                Collections.singletonList(archiveActiveAssociationVo.getChatContactId()), bizSourceBillTypeEnum.getValue(), currentContact.getOrgId());
        ArchiveChatRelation primaryArchiveChat = archiveChatRelationList.stream().filter(relation -> BooleanUtils.isTrue(relation.getPrimaryWhatsapp())).findFirst().orElse(null);
        if (Objects.isNull(primaryArchiveChat) || Objects.equals(primaryArchiveChat.getArchiveContactId(), archiveActiveAssociationVo.getArchiveContactId())) {
            return StringUtils.EMPTY;
        }

        // 需要更新的档案名称
        String oldArchiveName = getArchiveNameByArchiveIdAndType(primaryArchiveChat.getBillId(), bizSourceBillTypeEnum);
        SysContact oldContact = sysContactService.getById(primaryArchiveChat.getArchiveContactId());

        // 当前档案名称
        String newArchiveName = getArchiveNameByArchiveIdAndType(currentContact.getModuleId(), bizSourceBillTypeEnum);
        return getMessage(CommonErrorCode.PRIMARY_WHATSAPP_CHANGE_CONTACT_PROMPT,
                archiveActiveAssociationVo.getChatContactName(), archiveActiveAssociationVo.getChatNumber(),
                i18nConverter.convertConstant(bizSourceBillTypeEnum.getI18nKey(), UserLocaleContextHolder.getLocale()), oldArchiveName, oldContact.getContactName(),
                newArchiveName, currentContact.getContactName(), newArchiveName, oldArchiveName);
    }

    /**
     * 根据联系人信息获取档案名称
     *
     * @param moduleId              档案Id
     * @param bizSourceBillTypeEnum 档案类型
     * @return 档案名称信息
     */
    private String getArchiveNameByArchiveIdAndType(Long moduleId, BizSourceBillTypeEnum bizSourceBillTypeEnum) {
        Object object = serviceTemplateContext.getCommonQueryService(bizSourceBillTypeEnum.getValue()).getById(moduleId);

        if (Objects.isNull(object)) {
            return StringUtils.EMPTY;
        }
        if (object instanceof CrmCustomerBase crmCustomerBase) {
            return crmCustomerBase.getCustomerName();
        }
        if (object instanceof BpSupplierArchivesBase supplierArchivesBase) {
            return supplierArchivesBase.getSupplierName();
        }
        if (object instanceof BpCarrierArchivesBase carrierArchivesBase) {
            return carrierArchivesBase.getCarrierName();
        }
        if (object instanceof BpDealingsArchivesBase dealingsArchivesBase) {
            return dealingsArchivesBase.getDealingsName();
        }
        return StringUtils.EMPTY;
    }

    /**
     * 根据是否为主WhatsApp获取相应的提示信息
     *
     * @param sysContact                 当前档案联系人
     * @param currentContact             当前操作的WhatsApp
     * @param archiveActiveAssociationVo 将要修改的数据
     * @param deleteWhatsAppContact      将要替换的数据
     * @return 提示信息
     */
    private String getPromptMessage(SysContact sysContact, SysContactWhatsAppVo currentContact,
                                    ArchiveActiveAssociationVo archiveActiveAssociationVo, SysContactWhatsAppVo deleteWhatsAppContact) {
        if (BooleanUtils.isFalse(archiveActiveAssociationVo.getPrimaryWhatsapp())) {
            return normalAssociationPrompt(sysContact, currentContact, archiveActiveAssociationVo, deleteWhatsAppContact);
        }
        return primaryAssociationPrompt(currentContact, archiveActiveAssociationVo);
    }

    /**
     * 处理没有待删除联系人的情况
     *
     * @param currentContact             当前联系人
     * @param bizSourceBillTypeEnum      业务单据类型
     * @param archiveName                档案名称
     * @param archiveActiveAssociationVo 关联VO
     * @param currentWhatsApp            当前WhatsApp号码
     * @return 提示信息
     */
    private String handleNoDeleteContactCase(SysContactWhatsAppVo currentContact,
                                             BizSourceBillTypeEnum bizSourceBillTypeEnum,
                                             String archiveName,
                                             ArchiveActiveAssociationVo archiveActiveAssociationVo,
                                             String currentWhatsApp) {
        // 要替换的联系人WhatsApp信息不存在
        if (Objects.isNull(currentContact) || StringUtils.isBlank(currentContact.getFieldValue())) {
            return StringUtils.EMPTY;
        }

        List<ArchiveChatRelation> existsArchiveChatRelationList = archiveChatRelationCommonService
                .listByArchiveContactIdAndArchiveType(Collections.singletonList(currentContact.getContactId()), bizSourceBillTypeEnum.getValue(), currentContact.getOrgId());

        ErrorCodeModel errorCodeModel = CommonErrorCode.NOT_EXIST_CONTACT_EXIST_RELATION_PROMPT;
        if (CollectionUtils.isNotEmpty(existsArchiveChatRelationList)) {
            errorCodeModel = CommonErrorCode.NOT_EXIST_CONTACT_NOT_EXIST_RELATION_PROMPT;
        }
        return getMessage(errorCodeModel,
                i18nConverter.convertConstant(bizSourceBillTypeEnum.getI18nKey(), UserLocaleContextHolder.getLocale()),
                archiveName, currentContact.getContactName(), currentWhatsApp, archiveActiveAssociationVo.getChatNumber());
    }


    /**
     * 获取消息格式化内容
     *
     * @param errorCodeModel 错误消息
     * @param args           参数
     * @return 消息
     */
    public String getMessage(ErrorCodeModel errorCodeModel, Object... args) {
        if (Objects.isNull(errorCodeModel) || StringUtils.isBlank(errorCodeModel.getMessage())) {
            return StringUtils.EMPTY;
        }
        return messageSource.getMessage(String.valueOf(errorCodeModel.getCode()), args, null, UserLocaleContextHolder.getLocale());
    }


}