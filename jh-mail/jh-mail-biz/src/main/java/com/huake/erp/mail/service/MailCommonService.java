package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.BooleanUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.bp.vo.resp.BpFollowUpRecordRespVo;
import com.huake.erp.business.api.feign.RemoteBusinessArchivesService;
import com.huake.erp.business.enums.FollowUpRdTypeEnum;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.crm.enums.CustomerFollowUpRecordTypeEnum;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordRespVo;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.enums.MailMarkTypeEnum;
import com.huake.erp.mail.api.vo.MailFromArchivesVo;
import com.huake.erp.mail.api.vo.MailMarkVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReceiveSeenRecord;
import com.huake.erp.mail.entity.MailRecipientsSuggest;
import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.vo.MailAddRemarkVo;
import com.huake.erp.mail.vo.MailDeleteRemarkVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.api.feign.RemoteSysContactService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Date;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;


/**
 * @author xiaokang
 * @since 2023-08-15
 */
@Slf4j
@Service
public class MailCommonService {

    @Resource
    private MailFlagService mailFlagService;
    @Resource
    private MailInfoService mailInfoService;
    @Resource
    private RemoteSysContactService remoteSysContactService;
    @Resource
    private MailReceiveSeenRecordService mailReceiveSeenRecordService;
    @Resource
    private MailFollowupEventService mailFollowupEventService;
    @Resource
    private RemoteBusinessArchivesService remoteBusinessArchivesService;
    @Resource
    private MailReceiveClueService mailReceiveClueService;
    @Resource
    private MailReceiveDispenseService mailReceiveDispenseService;
    @Resource
    private MailRecipientsSuggestService mailRecipientsSuggestService;

    /**
     * 批量标记 重要邮件、取消重要邮件、已读、未读、已处理、未处理
     *
     * @param markVo 标记VO
     * @return 标记结果
     */
    public BaseResult<Boolean> markMail(MailMarkVo markVo) {
        log.info("markMail:{}", JSONObject.toJSONString(markVo));
        // 校验标记类型是否合法
        Integer markType = markVo.getMarkType();
        Boolean checkValue = MailMarkTypeEnum.checkKey(markType);
        if (!checkValue) {
            return BaseResult.ofFail(MailErrorCode.MAIL_MARK_TYPE_ERROR);
        }
        List<Long> mailIds = markVo.getMailIds();

        Integer folderType = markVo.getFolderType();


        // 标记收件箱邮件
        if (Objects.isNull(folderType) || MailFolderBoxEnum.INBOX.getKey().equals(folderType)) {
            markMailAndDealStatus(markVo);
        }

        // 标记发件箱邮件
        if (Objects.isNull(folderType) || MailFolderBoxEnum.SEND.getKey().equals(folderType)) {
            List<MailInfo> sendMails = mailInfoService.listByIds(mailIds);
            if (CollUtil.isNotEmpty(sendMails)) {
                markVo.setMailIds(sendMails.stream().map(MailInfo::getMailId).toList());
                mailFlagService.batchFlagMail(markVo);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 处理邮件变更为已处理逻辑
     * 该方法会从传入的邮件信息列表中提取出收件人邮箱地址，并更新邮件联系人的待跟进状态
     *
     * @param markVo 邮件接收信息列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void markMailAndDealStatus(MailMarkVo markVo) {
        log.info("mark mail dealStatus param = {}", JSONObject.toJSONString(markVo));
        List<Long> mailIds = markVo.getMailIds();
        Integer markType = markVo.getMarkType();
        List<MailVo> mailVos = markVo.getMailVos();
        List<MailInfo> receiveMails;
        if (CollUtil.isEmpty(mailVos)) {
            throw new ServiceException(MailErrorCode.MAIL_FLAG_NOT_EMPTY);
        }
        receiveMails = mailInfoService.queryFromAddressByMailVos(mailVos);

        if (CollUtil.isEmpty(receiveMails)) {
            log.info("mark mail dealStatus receiveMails isEmpty mailIds = {}", mailIds);
            return;
        }
        markVo.setMailVos(receiveMails.stream().map(m -> MailVo.builder().mailId(m.getMailId()).dispenseType(m.getDispenseType()).build()).collect(Collectors.toList()));
        mailFlagService.batchFlagMail(markVo);
        if (Objects.equals(markType, MailMarkTypeEnum.DEAL.getKey()) && BooleanUtil.isTrue(markVo.getMarkValue())) {
            mailFollowupEventService.processed(receiveMails, new Date());
        }
    }


    /**
     * 从回收站批量删除收件箱邮件
     *
     * @param mailIds     主键
     * @param mailBoxType 文件夹类型 1-收件箱 2-发件箱
     * @return 删除是否成功
     */
    public BaseResult<Object> deleteByMailIds(List<Long> mailIds, Integer mailBoxType) {
        log.info("deleteByMailIds:{}", mailIds);
        // 删除邮件
        mailInfoService.deleteByMailIds(mailIds, true);
        return BaseResult.ofSuccess();
    }

    /**
     * 增加邮件备注
     *
     * @param addRemarkVo 邮件备注信息
     * @return int
     */
    public BaseResult<Integer> addRemarks(MailAddRemarkVo addRemarkVo) {
        log.info("addRemarks:{}", JSONObject.toJSONString(addRemarkVo));
        Long mailId = addRemarkVo.getMailId();
        String remarks = addRemarkVo.getRemarks();
        Integer dispenseType = addRemarkVo.getDispenseType();

        if (MailDispenseTypeEnum.CLUE.getKey().equals(dispenseType)) {
            return mailReceiveClueService.addRemarks(mailId, remarks);
        } else if (MailDispenseTypeEnum.DISPENSE.getKey().equals(dispenseType)) {
            return mailReceiveDispenseService.addRemarks(mailId, remarks);
        } else {
            return mailInfoService.addRemarks(mailId, remarks);
        }
    }


    /**
     * 删除邮件备注
     *
     * @param deleteRemarkVo 备注信息
     * @return 新增结果
     */
    public BaseResult<Integer> delRemarks(MailDeleteRemarkVo deleteRemarkVo) {
        log.info("delRemarks:{}", JSONObject.toJSONString(deleteRemarkVo));
        Long mailId = deleteRemarkVo.getMailId();
        Integer dispenseType = deleteRemarkVo.getDispenseType();
        if (MailDispenseTypeEnum.CLUE.getKey().equals(dispenseType)) {
            return BaseResult.ofSuccess(mailReceiveClueService.delRemarks(mailId));
        } else if (MailDispenseTypeEnum.DISPENSE.getKey().equals(dispenseType)) {
            return BaseResult.ofSuccess(mailReceiveDispenseService.delRemarks(mailId));
        } else {
            return BaseResult.ofSuccess(mailInfoService.delRemarks(mailId));
        }

    }


    /**
     * 获取邮件发件人归档信息
     *
     * @param pageRecords 邮件记录
     * @return #{@link MailFromArchivesVo}
     */
    public Map<String, MailFromArchivesVo> getMailFromArchivesMap(List<MailDetailVo> pageRecords) {
        // 将邮件回复地址或发送方地址转换为Set集合 优先级为：1、所有回复地址 2、发件人地址
        Set<String> froms = new HashSet<>();
        pageRecords.forEach(vo -> {
            List<String> replyTos = vo.getAllReplyTo();
            if (CollUtil.isNotEmpty(replyTos)) {
                froms.addAll(replyTos);
            } else {
                froms.add(vo.getFromAddress());
            }
        });
        // 根据邮件发送方地址查询邮件归档信息
        return searchMailFromArchivesInfo(froms, true);
    }


    /**
     * 线索邮件-获取邮件发件人归档信息
     *
     * @param pageRecords 邮件记录
     * @return #{@link MailFromArchivesVo}
     */
    public Map<String, MailFromArchivesVo> getMailFromArchivesMap4Clue(List<MailDetailVo> pageRecords) {
        Set<String> froms = new HashSet<>();
        // 线索邮件这里取邮件所有邮件地址  包括发件人、回复地址、收件人、抄送人
        pageRecords.forEach(vo -> froms.addAll(vo.getAllAddress()));
        // 根据邮件发送方地址查询邮件归档信息
        return searchMailFromArchivesInfo(froms, true);
    }


    /**
     * 查询邮件发件人建档信息 包括客户档案、供货商、承运商、业务伙伴等联系人邮箱
     *
     * @param mailFroms  邮件发件人
     * @param deepSearch 是否深度查询 指查询邮箱对应客户的分管人和联系人等信息
     * @return #{@link MailFromArchivesVo}
     */
    public Map<String, MailFromArchivesVo> searchMailFromArchivesInfo(Set<String> mailFroms, Boolean deepSearch) {
        // 查询发件人邮箱对应的客户档案、供货商、承运商、业务伙伴等联系人邮箱
        BaseResult<List<SysContact>> baseResult = remoteSysContactService.getContactByMailAddress(mailFroms);
        if (baseResult == null || !baseResult.isSuccess()) {
            log.error("查询邮件发件人建档信息失败，froms={}, result={}", mailFroms, baseResult);
            return Collections.emptyMap();
        }
        List<SysContact> contactList = baseResult.getData();

        return getMailFromArchivesInfo(mailFroms, contactList, deepSearch);
    }

    /**
     * 查询邮件发件人建档信息 仅查询供货商等联系人邮箱
     *
     * @param mailFroms 邮件发件人
     * @return #{@link MailFromArchivesVo}
     */
    public Map<String, MailFromArchivesVo> searchMailFromSupplierArchivesInfo(Set<String> mailFroms) {
        // 查询发件人邮箱对应的客户档案、供货商、承运商、业务伙伴等联系人邮箱
        BaseResult<List<SysContact>> baseResult = remoteSysContactService.getContactByMailAddress(mailFroms);
        if (baseResult == null || !baseResult.isSuccess()) {
            log.error("查询邮件发件人建档信息失败，froms={}, result={}", mailFroms, baseResult);
            return Collections.emptyMap();
        }
        List<SysContact> contactList = baseResult.getData();

        List<SysContact> supplierContactList = contactList.stream().filter(i -> ModuleConstants.SUPPLIER.equals(i.getModuleName())).toList();

        return getMailFromArchivesInfo(mailFroms, supplierContactList, Boolean.FALSE);
    }

    private @NotNull Map<String, MailFromArchivesVo> getMailFromArchivesInfo(Set<String> mailFroms, List<SysContact> contactList, Boolean deepSearch) {
        if (contactList == null) {
            return Collections.emptyMap();
        }
        mailFroms = mailFroms.stream().map(MailIdUtil::normalizeEmail).collect(Collectors.toSet());

        // 常用邮箱
        List<SysContact> commonMailList = contactList.stream().filter(o -> Objects.nonNull(o.getCommonMail())).toList();
        Map<String, List<SysContact>> commonMailMap =
                commonMailList.stream().filter(Objects::nonNull).filter(v -> CharSequenceUtil.isNotBlank(v.getCommonMailLower())).collect(Collectors.groupingBy(SysContact::getCommonMailLower));

        // 备用邮箱
        List<SysContact> alternativeMailList = contactList.stream().filter(o -> Objects.nonNull(o.getAlternativeMail())).toList();
        Map<String, List<SysContact>> alternativeMailMap = alternativeMailList.stream().filter(Objects::nonNull).filter(v -> CharSequenceUtil.isNotBlank(v.getAlternativeMailLower()))
                .collect(Collectors.groupingBy(SysContact::getAlternativeMailLower));


        List<MailFromArchivesVo> archiveVos = Lists.newArrayList();
        Set<MailArchiveInfo> mailArchiveInfoSet = new HashSet<>();
        Set<String> existSet = new HashSet<>();
        for (String mailAddress : mailFroms) {
            MailFromArchivesVo archivesVo = new MailFromArchivesVo();
            archivesVo.setFromAddress(mailAddress);
            Set<MailArchiveInfo> archiveInfos = Sets.newHashSet();
            // 常用邮箱
            dealMailArchive(commonMailMap, archivesVo, existSet, archiveInfos);
            // 备用邮箱
            dealMailArchive(alternativeMailMap, archivesVo, existSet, archiveInfos);
            archivesVo.setArchiveInfos(archiveInfos);
            archiveVos.add(archivesVo);
            mailArchiveInfoSet.addAll(archiveInfos);
        }
        if (Boolean.TRUE.equals(deepSearch) && CollUtil.isNotEmpty(mailArchiveInfoSet)) {
            getAndCopy(mailArchiveInfoSet, archiveVos);
        }
        return archiveVos.stream().collect(Collectors.toMap(MailFromArchivesVo::getFromAddress, Function.identity()));
    }

    /**
     * 从邮件归档信息集中获取并复制信息到另一个列表中。
     *
     * @param mailArchiveInfoSet 邮件归档信息集，包含需要处理的所有邮件归档信息。
     * @param archiveVos         需要填充归档信息的VO列表，此列表中的对象将被填充从mailArchiveInfoSet中匹配到的归档信息。
     */
    private void getAndCopy(Set<MailArchiveInfo> mailArchiveInfoSet, List<MailFromArchivesVo> archiveVos) {
        reflectSetArchives(mailArchiveInfoSet);

        // 将mailArchiveInfoSet转换为map，以archivesId作为键，便于后续查询
        Map<Long, MailArchiveInfo> archiveInfoMap = mailArchiveInfoSet.stream().collect(Collectors.toMap(MailArchiveInfo::getArchivesId, Function.identity()));

        // 遍历archiveVos，为每个VO填充匹配的归档信息
        for (MailFromArchivesVo archiveVo : archiveVos) {
            Set<MailArchiveInfo> archiveInfos = new HashSet<>();
            // 对于每个VO中的归档信息，如果在map中存在，则添加到archiveInfos中
            for (MailArchiveInfo archiveInfo : archiveVo.getArchiveInfos()) {
                if (archiveInfoMap.containsKey(archiveInfo.getArchivesId())) {
                    archiveInfos.add(archiveInfoMap.get(archiveInfo.getArchivesId()));
                }
            }
            // 设置处理后的归档信息集到VO中
            archiveVo.setArchiveInfos(archiveInfos);
        }
    }

    public void reflectSetArchives(Collection<MailArchiveInfo> mailArchiveInfoSet) {
        if (CollUtil.isEmpty(mailArchiveInfoSet)) {
            return;
        }
        Collection<MailArchiveInfo> updatedData = remoteBusinessArchivesService.updateArchivesCharge(mailArchiveInfoSet).getData();
        mailArchiveInfoSet.clear();
        mailArchiveInfoSet.addAll(updatedData);
    }


    /**
     * 处理邮件归档。
     * 该方法用于检查给定的邮件地址是否存在于常用联系人邮箱列表中，并将不存在于归档信息集合中的联系人信息添加到归档信息集合中。
     */
    private void dealMailArchive(Map<String, List<SysContact>> mailMap, MailFromArchivesVo archivesVo, Set<String> existSet, Set<MailArchiveInfo> archiveInfos) {
        String mailAddress = archivesVo.getFromAddress();
        if (mailMap.containsKey(mailAddress.toLowerCase())) {
            // 是否建档 查询该邮件联系人是否在客户、业务伙伴等常用邮箱
            archivesVo.setIsArchives(true);
            List<SysContact> sysContacts = mailMap.get(mailAddress.toLowerCase());
            for (SysContact contact : sysContacts) {
                String moduleName = contact.getModuleName();
                String key = mailAddress + contact.getModuleId() + moduleName + contact.getArchiveName();
                if (existSet.contains(key)) {
                    continue;
                }
                Integer recycleType = contact.getRecycleType();
                if (recycleType == 2) {
                    log.warn("被合并的回收站客户不参与邮件档案匹配,archivesId:{}", contact.getModuleId());
                    continue;
                }
                MailArchiveInfo archiveInfo = new MailArchiveInfo();
                archiveInfo.setArchivesId(contact.getModuleId());
                archiveInfo.setArchivesType(moduleName);
                archiveInfo.setArchivesCode(contact.getArchiveCode());
                archiveInfo.setArchivesStatus(contact.getArchivesStatus());
                archiveInfo.setRecycleType(recycleType);
                if (ModuleConstants.CUSTOMER.equals(moduleName)) {
                    archiveInfo.setSourceBillType(BizSourceBillTypeEnum.CUSTOMER.getValue());
                }
                if (ModuleConstants.SUPPLIER.equals(moduleName)) {
                    archiveInfo.setSourceBillType(BizSourceBillTypeEnum.SUPPLIER.getValue());
                }
                if (ModuleConstants.CARRIER.equals(moduleName)) {
                    archiveInfo.setSourceBillType(BizSourceBillTypeEnum.CARRIER.getValue());
                }
                if (ModuleConstants.DEALING_COMPANY.equals(moduleName)) {
                    archiveInfo.setSourceBillType(BizSourceBillTypeEnum.CORRESPONDENT.getValue());
                }
                archiveInfo.setArchivesName(contact.getArchiveName());
                archiveInfos.add(archiveInfo);
                existSet.add(key);
            }
        }
    }


    /**
     * 处理业务伙伴下 供应商、承运商、往来单位 邮件阅读记录，为每条跟进记录附加是否已读的信息。
     *
     * @param user  当前操作用户
     * @param iPage 跟进记录响应列表，需要为这些记录补充是否已读的状态。
     */
    public Page<BpFollowUpRecordRespVo> dealBpMailSeenRecord(Page<BpFollowUpRecordRespVo> iPage, SecurityUserInfo user) {
        List<BpFollowUpRecordRespVo> records = iPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return iPage;
        }
        // 过滤收件箱 发件箱没有已读状态
        Set<Long> inboxMailIds = records.stream().filter(v -> FollowUpRdTypeEnum.MAIL_RECORD.getVal().equals(v.getRecordType())).filter(v -> MailFolderBoxEnum.INBOX.getKey().equals(v.getIsInto()))
                .map(BpFollowUpRecordRespVo::getRecordId).collect(Collectors.toSet());
        // 发件箱的全部为已读
        records.stream().filter(v -> !inboxMailIds.contains(v.getRecordId())).forEach(v -> v.setIsSeen(true));
        if (CollUtil.isNotEmpty(inboxMailIds)) {
            List<MailReceiveSeenRecord> receiveSeenRecords = mailReceiveSeenRecordService.getReceiveSeenRecord(inboxMailIds, user.getUserId());
            Map<Long, MailReceiveSeenRecord> receiveSeenRecordMap = receiveSeenRecords.stream().collect(Collectors.toMap(MailReceiveSeenRecord::getMailId, Function.identity(), (v1, v2) -> v1));
            for (BpFollowUpRecordRespVo upRecordRespVo : records) {
                if (receiveSeenRecordMap.containsKey(upRecordRespVo.getRecordId())) {
                    upRecordRespVo.setIsSeen(receiveSeenRecordMap.get(upRecordRespVo.getRecordId()).getIsSeen());
                }
            }
        }
        iPage.setRecords(records);
        return iPage;
    }


    /**
     * 处理客户 邮件阅读记录，为每条跟进记录附加是否已读的信息。
     *
     * @param recordRespVos 客户跟进记录
     * @param userId        用户ID
     */
    public void dealCrmMailSeenRecord(List<CrmFollowUpRecordRespVo> recordRespVos, Long userId) {
        if (CollUtil.isEmpty(recordRespVos)) {
            return;
        }
        // 双重过滤 1、过滤邮件 2、过滤收件箱 发件箱没有已读状态
        Set<Long> inboxMailIds =
                recordRespVos.stream().filter(v -> CustomerFollowUpRecordTypeEnum.EMAIL_RECORD.getKey().equals(v.getRecordType())).filter(v -> MailFolderBoxEnum.INBOX.getKey().equals(v.getIsInto()))
                        .map(CrmFollowUpRecordRespVo::getId).collect(Collectors.toSet());
        // 发件箱的全部为已读
        recordRespVos.stream().filter(v -> !inboxMailIds.contains(v.getId())).forEach(v -> v.setIsSeen(true));
        if (CollUtil.isNotEmpty(inboxMailIds)) {
            List<MailReceiveSeenRecord> receiveSeenRecords = mailReceiveSeenRecordService.getReceiveSeenRecord(inboxMailIds, userId);
            Map<Long, MailReceiveSeenRecord> receiveSeenRecordMap = receiveSeenRecords.stream().collect(Collectors.toMap(MailReceiveSeenRecord::getMailId, Function.identity(), (v1, v2) -> v1));
            for (CrmFollowUpRecordRespVo upRecordRespVo : recordRespVos) {
                if (receiveSeenRecordMap.containsKey(upRecordRespVo.getId())) {
                    upRecordRespVo.setIsSeen(receiveSeenRecordMap.get(upRecordRespVo.getId()).getIsSeen());
                }
            }
        }
    }

    /**
     * 根据邮件获取邮件昵称信息(mail_contacts 表中根据邮件查询表明)
     *
     * @param addressList 邮件地址集合
     * @return 邮件昵称映射
     */
    Pattern nicknamePattern = Pattern.compile("^([^<]+)<");
    public Map<String, String> searchMailNicknameFromAddress(Set<String> addressList) {
        List<MailRecipientsSuggest> recipientsSuggests = mailRecipientsSuggestService.searchMailNicknameFromAddress(addressList);

        Map<String, String> nicknameMap = new HashMap<>();
        for (MailRecipientsSuggest contact : recipientsSuggests) {
            Matcher matcher = nicknamePattern.matcher(contact.getContactAlias());
            nicknameMap.put(contact.getContactAddress(), contact.getContactAlias());
            if (matcher.find()) {
                String fullEmail = matcher.group(1).trim(); // aaa@163.com
                nicknameMap.put(contact.getContactAddress(), fullEmail);
            }
        }
        return nicknameMap;
    }
}
