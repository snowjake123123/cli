package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.api.feign.RemoteFileRelatedSearchService;
import com.huake.erp.file.api.feign.RemoteSysFileService;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.mail.api.dto.CountBySendNumDto;
import com.huake.erp.mail.api.dto.SelectMailInfoDto;
import com.huake.erp.mail.api.dto.SendMailCountDto;
import com.huake.erp.mail.api.dto.TotalBySendDto;
import com.huake.erp.mail.api.vo.CountBySendNumVo;
import com.huake.erp.mail.api.vo.SelectMailInfoVo;
import com.huake.erp.mail.api.vo.SendMailCountVo;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.dao.MailSendInfoMapper;
import com.huake.erp.mail.entity.MailContent;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailTimedRecord;
import com.huake.erp.mail.api.enums.MailArchivesFlagEnum;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.enums.MailSettingTypeEnum;
import com.huake.erp.mail.service.impl.MailSendServiceImpl;
import com.huake.erp.business.vo.mail.BusinessArchiveChargeUserVo;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.mail.api.vo.MailFromArchivesVo;
import com.huake.erp.mail.vo.MailSearchVo;
import com.huake.erp.mail.vo.account.MailAccountSettingVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.folder.UpdateMailFolderVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.mail.vo.send.MailSendResult;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.AuthXXLJobMsg;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import com.huake.erp.security.api.feign.RemoteSecurityUserInfoService;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件发件内容信息表(MailSendInfo)表服务实现类
 *
 * @author sunxk
 * @since 2023-02-23
 */
@Slf4j
@Service
public class MailSendInfoService extends ServiceImpl<MailSendInfoMapper, MailInfo> {

    @Resource
    private MailSendInfoMapper mailSendInfoMapper;

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailContentService mailContentService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private RemoteFileRelatedSearchService remoteFileRelatedSearchService;

    @Resource
    private MailContactsService mailContactsService;

    @Resource
    private MailCommonService mailCommonService;

    @Resource
    private MailAccountSettingService accountSettingService;

    @Resource
    private MailTimedRecordService mailTimedRecordService;

    @Resource
    private MailSingleShowMutationGuard singleShowMutationGuard;

    @Resource
    private MailSendServiceImpl mailSendService;

    @Resource
    private RemoteSecurityUserInfoService remoteSecurityUserInfoService;

    @Resource
    private RemoteSysFileService remoteSysFileService;

    @Resource
    private MailReadStatusService mailReadStatusService;

    @Resource
    private MailFollowupEventService mailFollowupEventService;

    public void updateMassSingleShowRecipients(Long mailId, Collection<String> recipients) {
        MailInfo mailInfo = getById(mailId);
        if (mailInfo == null) {
            return;
        }
        mailInfo.setReceiveAddress(String.join(",", recipients));
        mailInfo.setCcAddress("");
        mailInfo.setBccAddress("");
        updateById(mailInfo);
        mailContactsService.deleteAndSaveContacts(java.util.Collections.singletonList(mailInfo));
    }

    /**
     * 修复uid为空的发件箱邮件
     *
     * @param updateSendMails 需要更新的邮件信息
     */
    public void updateMailSendUid(List<MailInfo> updateSendMails) {
        mailSendInfoMapper.updateMailSendUid(updateSendMails);
    }


    /**
     * 更新发送结果，并在同一事务中登记成功邮件的 CRM Outbox 通知。
     *
     * @param mailSendInfo 包含发送结果与原操作者上下文的邮件
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateMailSendMessage(MailInfo mailSendInfo) {
        if (mailSendInfoMapper.updateMailSendMessage(mailSendInfo) != 1) {
            throw new MailFollowupOutboxException("保存邮件发送结果失败");
        }
        mailFollowupEventService.sent(mailSendInfo);
    }

    /**
     * 保存群发单显成功副本及其 CRM 通知，任一写入失败时一起回滚。
     *
     * @param mailSendInfo 已确定发送成功的单收件人副本
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveSuccessfulSend(MailInfo mailSendInfo) {
        if (!saveOrUpdate(mailSendInfo)) {
            throw new MailFollowupOutboxException("保存群发单显成功副本失败");
        }
        mailFollowupEventService.sent(mailSendInfo);
    }

    /**
     * 更新邮件发送状态
     *
     * @param mailIds 邮件内容信息
     */
    public void onlyUpdateMailSendStatus(Set<Long> mailIds, Integer sendStatus) {
        baseMapper.onlyUpdateMailSendStatus(mailIds, sendStatus);
    }


    /**
     * 发件箱分页查询
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailDetailVo>> sendPage(MailSearchVo mailSearchVO) {
        mailSearchVO.setIsMail(true);
        mailSearchVO.setFolderType(MailFolderBoxEnum.SEND.getKey());
        int pageNum = mailSearchVO.getPageNum();
        int pageSize = mailSearchVO.getPageSize();
        // 是否查询已建档
        Page<MailDetailVo> page = new Page<>(pageNum, pageSize);
        if (Objects.isNull(mailSearchVO.getArchivesFlag())) {
            Page<MailDetailVo> mailPage = mailInfoService.getBaseMapper().getSendMailPage(page, mailSearchVO);
            // 设置邮箱建档信息
            List<MailDetailVo> pageRecords = mailPage.getRecords();
            setCrmArchives(pageRecords);
            // 设置读信状态
            setMailReadStatus(pageRecords);
            return BaseResult.ofSuccess(mailPage);
        } else {
            List<MailDetailVo> mailList = mailInfoService.getBaseMapper().getSendMailPage(mailSearchVO);
            if (CollUtil.isEmpty(mailList)) {
                return BaseResult.ofSuccess(page);
            }
            List<MailDetailVo> mailDetailVos = pageFilter(mailList, mailSearchVO);
            // 设置读信状态
            setMailReadStatus(mailDetailVos);
            return BaseResult.ofSuccess(PageUtil.getPage(mailDetailVos, mailSearchVO.getPageNum(), mailSearchVO.getPageSize()));
        }
    }

    /**
     * 设置邮件读信状态
     *
     * @param mailDetailVos 邮件详情列表
     */
    private void setMailReadStatus(List<MailDetailVo> mailDetailVos) {
        if (CollUtil.isEmpty(mailDetailVos)) {
            return;
        }
        List<Long> mailIds = mailDetailVos.stream().map(MailDetailVo::getMailId).toList();
        Map<Long, Integer> readStatusMap = mailReadStatusService.getMailReadStatusBatch(mailIds);
        mailDetailVos.forEach(vo -> {
            // 如果 mail_read_status 表中没有数据，readStatusMap.get 返回 null
            vo.setReadStatus(readStatusMap.get(vo.getMailId()));
        });
    }


    /**
     * 分页&过滤是否建档
     */
    private List<MailDetailVo> pageFilter(List<MailDetailVo> mailList, MailSearchVo mailSearchVO) {
        if (CollUtil.isEmpty(mailList)) {
            return Lists.newArrayList();
        }
        setCrmArchives(mailList);
        // filter
        Integer archivesFlag = mailSearchVO.getArchivesFlag();
        List<MailDetailVo> result = Lists.newArrayList();
        for (MailDetailVo vo : mailList) {
            Set<MailArchiveInfo> archiveInfos = vo.getArchiveInfos();

            // 已建档
            if (MailArchivesFlagEnum.ARCHIVES_WITH_OWNER.getKey().equals(archivesFlag) && CollUtil.isNotEmpty(archiveInfos)) {
                result.add(vo);
            }
            if (CollUtil.isEmpty(archiveInfos)) {
                // 未建档
                if (MailArchivesFlagEnum.NO_ARCHIVES.getKey().equals(archivesFlag) && MailArchivesFlagEnum.NO_ARCHIVES.getKey().equals(vo.getArchivesFlag())) {
                    result.add(vo);
                }
                // 疑似建档
                if (MailArchivesFlagEnum.UNCERTAIN_ARCHIVES.getKey().equals(archivesFlag) && MailArchivesFlagEnum.UNCERTAIN_ARCHIVES.getKey().equals(vo.getArchivesFlag())) {
                    result.add(vo);
                }
                // 限制建档
                if (MailArchivesFlagEnum.LIMIT_ARCHIVES.getKey().equals(archivesFlag) && MailArchivesFlagEnum.LIMIT_ARCHIVES.getKey().equals(vo.getArchivesFlag())) {
                    result.add(vo);
                }
            }
        }
        return result;
    }


    /**
     * 设置客户归档信息
     *
     * @param pageRecords 邮件接收详情列表
     */
    public void setCrmArchives(List<MailDetailVo> pageRecords) {
        if (CollUtil.isEmpty(pageRecords)) {
            return;
        }
        // 将邮件发送方地址转换为Set集合
        Set<String> receiveAddressSet = new HashSet<>();
        Map<Long, Set<String>> mailIdFromAddressMap = new HashMap<>();
        pageRecords.forEach(v -> {
            // 仅处理收件人 抄送人不处理
            String receiveAddress = v.getReceiveAddress();
            if (StringUtils.isBlank(receiveAddress) && StringUtils.isNotBlank(v.getCcAddress())) {
                // 当收件人地址为空时，使用抄送人地址
                receiveAddress = v.getCcAddress();
            }
            if (StringUtils.isNotBlank(receiveAddress)) {
                HashSet<String> receiveSet = Sets.newHashSet(MailIdUtil.handleContactAddressWithNormalize(ListUtil.toList(receiveAddress.split(StringPool.COMMA))));
                receiveAddressSet.addAll(receiveSet);
                mailIdFromAddressMap.put(v.getMailId(), receiveSet);
            }
        });
        // 根据邮件发送方地址查询邮件归档信息
        Map<String, MailFromArchivesVo> mailFromArchivesMap = mailCommonService.searchMailFromArchivesInfo(receiveAddressSet, true);
        // 查询限制建档和建档例外列表
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Integer> types = Lists.newArrayList(MailSettingTypeEnum.RESTRICT.getKey(), MailSettingTypeEnum.EXCEPTION.getKey());
        Set<MailAccountSettingVo> settingVos = accountSettingService.getOrgSettingByTypes(user.getOrgId(), types);
        Map<Integer, Set<MailAccountSettingVo>> setMap = settingVos.stream().collect(Collectors.groupingBy(MailAccountSettingVo::getType, Collectors.toSet()));
        // 限制建档
        Set<String> restrictArchivesAccount = setMap.getOrDefault(MailSettingTypeEnum.RESTRICT.getKey(), new HashSet<>())
                .stream().map(MailAccountSettingVo::getMailAccount).collect(Collectors.toSet());
        // 建档例外
        Set<String> exceptionArchivesAccount = setMap.getOrDefault(MailSettingTypeEnum.EXCEPTION.getKey(), new HashSet<>())
                .stream().map(MailAccountSettingVo::getMailAccount).collect(Collectors.toSet());
        Set<String> mailSuffix = mailInfoService.getMailSuffix(receiveAddressSet);
        pageRecords.forEach(vo -> {
            Set<MailArchiveInfo> archiveInfos = new HashSet<>();
            Set<String> receiveSet = mailIdFromAddressMap.get(vo.getMailId());
            if (CollUtil.isEmpty(receiveSet)) {
                return;
            }
            receiveSet.forEach(receive -> {
                MailFromArchivesVo fromArchivesVo = BeanUtil.copyProperties(mailFromArchivesMap.get(receive), MailFromArchivesVo.class);
                if (Objects.nonNull(fromArchivesVo) && CollUtil.isNotEmpty(fromArchivesVo.getArchiveInfos())) {
                    archiveInfos.addAll(BeanUtil.copyToList(fromArchivesVo.getArchiveInfos(), MailArchiveInfo.class));
                }
            });
            // 建档vo
            Set<MailArchiveInfo> finalArchiveInfos = Sets.newHashSet(archiveInfos);
            // 处理建档状态
            Integer archivesFlag;
            if (CollUtil.isNotEmpty(finalArchiveInfos)) {
                // 已建档
                finalArchiveInfos = MailArchiveInfo.sort(finalArchiveInfos);
                MailArchiveInfo mailArchiveInfo = CollUtil.get(finalArchiveInfos, 0);
                // 档案的所有分管人
                List<BusinessArchiveChargeUserVo> allChargeUsers = mailArchiveInfo.getChargeUserVos();
                Set<BusinessArchiveChargeUserVo> chargeUserVos = allChargeUsers.stream()
                        .filter(v -> Objects.nonNull(v.getChargeUserId()) && v.getChargeUserId().equals(user.getUserId())).collect(Collectors.toSet());
                if (CollUtil.isNotEmpty(chargeUserVos)) {
                    // 已建档且当前用户是分管人之一
                    archivesFlag = MailArchivesFlagEnum.ARCHIVES_WITH_OWNER.getKey();
                } else {
                    // 已建档但分管人不包含当前用户
                    archivesFlag = MailArchivesFlagEnum.ARCHIVES_NO_OWNER.getKey();
                }
                if (BizSourceBillTypeEnum.CUSTOMER.getValue().equals(mailArchiveInfo.getSourceBillType()) && Boolean.TRUE.equals(mailArchiveInfo.getIsPublic())) {
                    // 已建档但是在公海客户 仅限客户档案
                    archivesFlag = MailArchivesFlagEnum.ARCHIVES_PUBLIC.getKey();
                }
                // 设置联系人名称
                mailInfoService.setArchiveContactNames(mailArchiveInfo, receiveSet);
            } else {
                // 未建档
                archivesFlag = MailArchivesFlagEnum.NO_ARCHIVES.getKey();
                // 是否属于疑似建档 如果在建档例外名单内 则不提示疑似建档
                for (String fromAddress : receiveSet) {
                    if (CharSequenceUtil.contains(fromAddress, StrPool.AT)
                            && mailSuffix.contains(fromAddress.substring(fromAddress.indexOf(StrPool.AT)))
                            && !exceptionArchivesAccount.contains(fromAddress.substring(fromAddress.indexOf(StrPool.AT)))) {
                        if (restrictArchivesAccount.contains(fromAddress)) {
                            archivesFlag = MailArchivesFlagEnum.LIMIT_ARCHIVES.getKey();
                            break;
                        } else {
                            archivesFlag = MailArchivesFlagEnum.UNCERTAIN_ARCHIVES.getKey();
                            break;
                        }
                    }
                    // 是否属于限制建档
                    if (restrictArchivesAccount.contains(fromAddress)) {
                        archivesFlag = MailArchivesFlagEnum.LIMIT_ARCHIVES.getKey();
                        break;
                    }
                }
            }
            vo.setArchivesFlag(archivesFlag);
            // 为避免集合对象被覆盖，此处拷贝一份
            Set<MailArchiveInfo> tempArchiveInfos = Sets.newHashSet(BeanUtil.copyToList(finalArchiveInfos, MailArchiveInfo.class));
            vo.setArchiveInfos(tempArchiveInfos);
        });
    }


    /**
     * 发件箱收件箱已标记废弃邮件分页查询(含垃圾箱)
     *
     * @param accountId
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailDetailVo>> getDeprecatedPage(Long accountId, MailSearchVo mailSearchVO) {
        int pageNum = mailSearchVO.getPageNum();
        int pageSize = mailSearchVO.getPageSize();
        Page<MailDetailVo> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        mailSearchVO.setUserId(user.getUserId());
        mailSearchVO.setAccountId(accountId);
        mailSearchVO.setDeprecatedOrRedFlag(1);
        if (Objects.isNull(mailSearchVO.getArchivesFlag())) {
            Page<MailDetailVo> mailPage = mailSendInfoMapper.getDeprecatedPage(page, mailSearchVO);
            // 设置邮箱建档信息
            List<MailDetailVo> pageRecords = mailPage.getRecords();
            Map<Integer, List<MailDetailVo>> mailTypeMap = pageRecords.stream().collect(Collectors.groupingBy(MailDetailVo::getMailType));
            // 设置发件箱邮件建档信息
            List<MailDetailVo> mailSendInfos = mailTypeMap.get(MailFolderBoxEnum.SEND.getKey());
            setCrmArchives(mailSendInfos);
            // 设置收件箱邮件建档信息 用到的字段只有mailId、fromAddress 所以可以直接复制
            List<MailDetailVo> receiveRecords = BeanUtil.copyToList(mailTypeMap.get(MailFolderBoxEnum.INBOX.getKey()), MailDetailVo.class);
            mailInfoService.setCrmArchives(receiveRecords, user);
            List<MailDetailVo> resultRecords = Lists.newArrayList();
            for (MailDetailVo pageRecord : pageRecords) {
                if (CollUtil.isNotEmpty(mailSendInfos)) {
                    for (MailDetailVo mailSendInfo : mailSendInfos) {
                        if (MailFolderBoxEnum.SEND.getKey().equals(pageRecord.getMailType())
                                && (Objects.equals(pageRecord.getMailId(), mailSendInfo.getMailId()))) {
                            pageRecord = BeanUtil.copyProperties(mailSendInfo, MailDetailVo.class);
                            pageRecord.setArchiveInfos(mailSendInfo.getArchiveInfos());
                        }
                    }
                }
                if (CollUtil.isNotEmpty(receiveRecords)) {
                    for (MailDetailVo detailVo : receiveRecords) {
                        if (MailFolderBoxEnum.INBOX.getKey().equals(pageRecord.getMailType())
                                && (Objects.equals(pageRecord.getMailId(), detailVo.getMailId()))) {
                            pageRecord = BeanUtil.copyProperties(detailVo, MailDetailVo.class);
                            pageRecord.setArchiveInfos(detailVo.getArchiveInfos());
                        }
                    }
                }
                resultRecords.add(pageRecord);
            }
            mailPage.setRecords(resultRecords);
            return BaseResult.ofSuccess(mailPage);
        } else {
            List<MailDetailVo> mailList = mailSendInfoMapper.getDeprecatedPage(mailSearchVO);
            if (CollUtil.isEmpty(mailList)) {
                return BaseResult.ofSuccess(page);
            }
            Map<Integer, List<MailDetailVo>> mailTypeMap = mailList.stream().collect(Collectors.groupingBy(MailDetailVo::getMailType));
            // 过滤发件箱邮件
            List<MailDetailVo> sendMails = pageFilter(mailTypeMap.getOrDefault(MailFolderBoxEnum.SEND.getKey(), new ArrayList<>()), mailSearchVO);
            // 过滤收件箱邮件
            List<MailDetailVo> receiveMailVos = mailTypeMap.getOrDefault(MailFolderBoxEnum.INBOX.getKey(), new ArrayList<>());
            List<MailDetailVo> receiveRecords = BeanUtil.copyToList(receiveMailVos, MailDetailVo.class);
            List<MailDetailVo> receiveMailDetailsVos = mailInfoService.pageFilter(receiveRecords, mailSearchVO, user);
            List<MailDetailVo> receiveSimpleVos = BeanUtil.copyToList(receiveMailDetailsVos, MailDetailVo.class);
            // 返回结果
            List<MailDetailVo> result = Lists.newArrayList(sendMails);
            result.addAll(receiveSimpleVos);
            return BaseResult.ofSuccess(PageUtil.getPage(result, mailSearchVO.getPageNum(), mailSearchVO.getPageSize()));
        }
    }

    /**
     * 用户重要邮件分页查询
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailDetailVo>> getImportantlyPage(MailSearchVo mailSearchVO) {
        int pageNum = mailSearchVO.getPageNum();
        int pageSize = mailSearchVO.getPageSize();
        Page<MailDetailVo> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        mailSearchVO.setDeprecatedOrRedFlag(2);
        mailSearchVO.setIsRedFlag(true);
        // 虚拟账号id 虚拟账号id等同于 用户id
        mailSearchVO.setUserId(user.getUserId());
        Set<Long> accountIds = mailAccountInfoService.getUserAllMailAccount(user).stream().map(MailAccountVo::getAccountId).collect(Collectors.toSet());
        mailSearchVO.setAccountIds(accountIds);
        if (Objects.isNull(mailSearchVO.getArchivesFlag())) {
            Page<MailDetailVo> mailPage = mailSendInfoMapper.getImportantlyPage(page, mailSearchVO);
            // 设置邮箱建档信息
            List<MailDetailVo> pageRecords = mailPage.getRecords();
            Map<Integer, List<MailDetailVo>> mailTypeMap = pageRecords.stream().collect(Collectors.groupingBy(MailDetailVo::getMailType));
            // 设置发件箱邮件建档信息
            List<MailDetailVo> mailSendInfos = mailTypeMap.get(MailFolderBoxEnum.SEND.getKey());
            setCrmArchives(mailSendInfos);
            // 设置收件箱邮件建档信息 用到的字段只有mailId、fromAddress 所以可以直接复制
            List<MailDetailVo> receiveRecords = CollUtil.subtractToList(pageRecords, mailSendInfos);
            mailInfoService.setCrmArchives(receiveRecords, user);
            List<MailDetailVo> resultRecords = Lists.newArrayList();
            for (MailDetailVo pageRecord : pageRecords) {
                if (CollUtil.isNotEmpty(mailSendInfos)) {
                    for (MailDetailVo mailSendInfo : mailSendInfos) {
                        if (MailFolderBoxEnum.SEND.getKey().equals(pageRecord.getMailType())
                                && (Objects.equals(pageRecord.getMailId(), mailSendInfo.getMailId()))) {
                            pageRecord = BeanUtil.copyProperties(mailSendInfo, MailDetailVo.class);
                            pageRecord.setArchiveInfos(mailSendInfo.getArchiveInfos());
                        }
                    }
                }
                if (CollUtil.isNotEmpty(receiveRecords)) {
                    for (MailDetailVo detailVo : receiveRecords) {
                        if (MailFolderBoxEnum.INBOX.getKey().equals(pageRecord.getMailType())
                                && (Objects.equals(pageRecord.getMailId(), detailVo.getMailId()))) {
                            pageRecord = BeanUtil.copyProperties(detailVo, MailDetailVo.class);
                            pageRecord.setArchiveInfos(detailVo.getArchiveInfos());
                        }
                    }
                }
                resultRecords.add(pageRecord);
            }
            mailPage.setRecords(resultRecords);
            return BaseResult.ofSuccess(mailPage);
        } else {
            List<MailDetailVo> mailList = mailSendInfoMapper.getImportantlyPage(mailSearchVO);
            if (CollUtil.isEmpty(mailList)) {
                return BaseResult.ofSuccess(page);
            }
            Map<Integer, List<MailDetailVo>> mailTypeMap = mailList.stream().collect(Collectors.groupingBy(MailDetailVo::getMailType));
            // 过滤发件箱邮件
            List<MailDetailVo> sendMails = pageFilter(mailTypeMap.getOrDefault(MailFolderBoxEnum.SEND.getKey(), new ArrayList<>()), mailSearchVO);
            // 过滤收件箱邮件
            List<MailDetailVo> receiveMailVos = mailTypeMap.getOrDefault(MailFolderBoxEnum.INBOX.getKey(), new ArrayList<>());
            List<MailDetailVo> receiveRecords = BeanUtil.copyToList(receiveMailVos, MailDetailVo.class);
            List<MailDetailVo> receiveMailDetailsVos = mailInfoService.pageFilter(receiveRecords, mailSearchVO, user);
            List<MailDetailVo> receiveSimpleVos = BeanUtil.copyToList(receiveMailDetailsVos, MailDetailVo.class);
            // 返回结果
            List<MailDetailVo> result = Lists.newArrayList(sendMails);
            result.addAll(receiveSimpleVos);
            return BaseResult.ofSuccess(PageUtil.getPage(result, mailSearchVO.getPageNum(), mailSearchVO.getPageSize()));
        }
    }

    /**
     * 回收站邮件分页查询 包含收件和发件
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailDetailVo>> getRecyclePage(MailSearchVo mailSearchVO) {
        int pageNum = mailSearchVO.getPageNum();
        int pageSize = mailSearchVO.getPageSize();
        Page<MailDetailVo> page = new Page<>(pageNum, pageSize);
        Long orgId = SecurityUtil.getUser().getOrgId();
        // 查询当前登录人所有邮箱账号id
        // 2024.04.09 由查询当前登录人所有邮箱账号id 改为 查询组织下所有未删除的邮箱账号
        List<MailAccountVo> mailAccountVos = mailAccountInfoService.getAllNonVirtualAccountByOrgId(orgId);
        Set<Long> accountIds = mailAccountVos.stream().map(MailAccountVo::getAccountId).collect(Collectors.toSet());
        if (CollUtil.isEmpty(accountIds)) {
            return BaseResult.ofSuccess(page);
        }
        mailSearchVO.setAccountIds(accountIds);
        return BaseResult.ofSuccess(mailSendInfoMapper.getRecyclePage(page, mailSearchVO));
    }


    /**
     * 删除草稿箱邮件
     *
     * @param deleteMailIds 草稿邮件ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteDraftMails(List<Long> deleteMailIds) {
        log.info("删除草稿箱邮件ids:{}", deleteMailIds);
        // 判断删除数据是否为空
        if (CollUtil.isEmpty(deleteMailIds)) {
            return;
        }
        singleShowMutationGuard.assertDestructiveMutationAllowed(deleteMailIds);

        // 修改邮件信息为删除状态 物理删除
        baseMapper.physicsDeleteMailSendInfo(deleteMailIds);
        // 删除定时任务
        mailTimedRecordService.deleteTimedRecordByMailIds(deleteMailIds);
        // 物理删除邮件content
        mailContentService.getBaseMapper().physicsDelMailsByMailIds(deleteMailIds);
        // 物理删除邮件联系人
        mailContactsService.physicsDelMailsByMailIds(deleteMailIds);
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<MailInfo> manages = this.list(new LambdaQueryWrapper<MailInfo>()
                .in(MailInfo::getMailId, ids));
        for (MailInfo info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getSubject());
            model.setObjId(info.getMailId());
            codes.add(model);
        }

        List<MailInfo> mailInfos = mailInfoService.list(new LambdaQueryWrapper<MailInfo>()
                .in(MailInfo::getMailId, ids));
        for (MailInfo info : mailInfos) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getSubject());
            model.setObjId(info.getMailId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 发件数量统计
     *
     * @param reqDto 查询条件
     * @return 发件数量统计结果
     */
    public List<SendMailCountVo> sendMailCount(SendMailCountDto reqDto) {
        log.info("发件数量统计, 参数：{}", JSON.toJSONString(reqDto));
        List<SendMailCountVo> mailCountVos = mailSendInfoMapper.sendMailCount(reqDto);
        log.info("发件数量统计结果：{}", JSON.toJSONString(mailCountVos));
        return mailCountVos;
    }

    /**
     * 查询邮件信息
     *
     * @param reqDto 查询条件
     * @return 邮件信息列表
     */
    public List<SelectMailInfoVo> selectMailInfo(SelectMailInfoDto reqDto) {
        return mailSendInfoMapper.selectMailInfo(reqDto);
    }

    /**
     * 发件数量统计 (供应链报表)
     *
     * @param reqDto 查询条件
     * @return 发件数量统计结果
     */
    public List<CountBySendNumVo> countBySendNum(CountBySendNumDto reqDto) {
        return mailSendInfoMapper.countBySendNum(reqDto);
    }

    /**
     * 发件总数统计 (供应链报表)
     *
     * @param reqDto 查询条件
     * @return 发件总数
     */
    public Long totalBySend(TotalBySendDto reqDto) {
        return mailSendInfoMapper.totalBySend(reqDto);
    }


    public void updateMailFolderId(List<UpdateMailFolderVo> updateMailFolderVos) {
        if (CollUtil.isEmpty(updateMailFolderVos)) {
            return;
        }
        mailSendInfoMapper.updateMailFolderId(updateMailFolderVos);
    }

    /**
     * 查询某账号下所有群发单显主记录的关联messageId集合（展开逗号拼接的related_message_ids）。
     * 用于发件箱IMAP同步时关联去重。
     *
     * @param accountId 账号ID
     * @return 该账号所有群发单显批次的全部messageId集合（含各主记录自身messageId）
     */
    public Set<String> getMassSingleShowRelatedIdSet(Long accountId) {
        List<MailInfo> massMails = mailSendInfoMapper.getMassSingleShowMails(accountId);
        if (CollUtil.isEmpty(massMails)) {
            return Sets.newHashSet();
        }
        Set<String> relatedIdSet = Sets.newHashSet();
        for (MailInfo mail : massMails) {
            if (CharSequenceUtil.isNotBlank(mail.getMessageId())) {
                relatedIdSet.add(mail.getMessageId());
            }
            if (CharSequenceUtil.isNotBlank(mail.getRelatedMessageIds())) {
                for (String mid : mail.getRelatedMessageIds().split(StringPool.COMMA)) {
                    if (CharSequenceUtil.isNotBlank(mid)) {
                        relatedIdSet.add(mid.trim());
                    }
                }
            }
        }
        return relatedIdSet;
    }

    public void sendTimeMails() {
        log.info("=========== 定时任务start 【邮件定时发送】");
        try {
            List<MailTimedRecord> mailTimedRecords = mailTimedRecordService.scanAllUnTimed();
            if (CollUtil.isEmpty(mailTimedRecords)) {
                return;
            }

            // 2、查询所有定时任务的邮箱账号
            List<Long> accountIds = mailTimedRecords.stream().map(MailTimedRecord::getAccountId).toList();
            List<MailAccountVo> mailAccountVos = mailAccountInfoService.getAccountByAccountIds(accountIds);
            mailAccountVos = mailAccountVos.stream().filter(MailAccountVo::getServerSyncSwitch).collect(Collectors.toList());

            if (CollUtil.isEmpty(mailAccountVos)) {
                log.error("邮箱账号不存在不匹配 accountIds = {}", accountIds);
                return;
            }
            Map<Long, MailAccountVo> accountVoMap = mailAccountVos.stream().collect(
                    Collectors.toMap(MailAccountVo::getAccountId, Function.identity()));

            // 3、 查询发件内容
            Set<Long> mailIds = mailTimedRecords.stream().map(MailTimedRecord::getMailId).collect(Collectors.toSet());
            List<MailInfo> mailSendInfos = mailInfoService.getMailsByIds(mailIds);
            if (CollUtil.isEmpty(mailSendInfos)) {
                log.error("发件内容不存在 mailIds = {}", mailIds);
                return;
            }
            Map<Long, MailInfo> mailSendMap = mailSendInfos.stream().collect(
                    Collectors.toMap(MailInfo::getMailId, Function.identity()));

            // 4、查询邮箱账号对应的分管人
            Set<Long> userIds = mailAccountVos.stream().map(MailAccountVo::getUserId).collect(Collectors.toSet());
            List<SecurityUserInfo> securityUserInfos = remoteSecurityUserInfoService.getSecurityUserByUserIds(userIds).getData();
            Map<Long, SecurityUserInfo> userInfoMap = securityUserInfos.stream().collect(Collectors.toMap(SecurityUserInfo::getUserId, Function.identity()));
            // 5、发件
            String threadName = Thread.currentThread().getName();
            threadName = threadName.replace(CommonConstants.VIR_POOL_MAIL, "");
            Thread.currentThread().setName(CommonConstants.VIR_POOL_MAIL + threadName);
            doExecute(mailTimedRecords, accountVoMap, mailSendMap, userInfoMap);
            // 6、 更新邮件定时任务状态
            mailTimedRecordService.updateTimedStatus(mailTimedRecords);
        } finally {
            log.info("=========== 定时任务end 【邮件定时发送】");
        }
    }

    private String doExecute(List<MailTimedRecord> mailTimedRecords, Map<Long, MailAccountVo> accountVoMap,
                             Map<Long, MailInfo> mailSendMap, Map<Long, SecurityUserInfo> userInfoMap) {
        String xxlSuccessResponse = AuthXXLJobMsg.XXL_SUCCESS_RESPONSE;
        AtomicInteger successTasks = new AtomicInteger(0);
        // 查询邮件附件
        List<Long> mailIds = mailTimedRecords.stream().map(MailTimedRecord::getMailId).toList();
        Map<Long, SysObjFileVo> mailFileMap = remoteSysFileService.getFileByObjIdsIgnoreTenant(mailIds, FileObjTypeEnum.MAIL_ATTACHMENT.getObjType()).getData();
        // 查询邮件正文
        List<MailContent> mailContents = mailContentService.selectByMailIds(mailIds);
        Map<Long, MailContent> sendContentMap = mailContents.stream().collect(Collectors.toMap(MailContent::getMailId, Function.identity()));
        //记录成功任务个数
        int totalTasks = mailTimedRecords.size();
        // 3、执行发送
        mailTimedRecords.forEach(timedRecord -> {

            Long accountId = timedRecord.getAccountId();
            Long mailId = timedRecord.getMailId();
            if (ObjectUtil.hasNull(accountId, mailId)) {
                return;
            }
            MailAccountVo accountVo = accountVoMap.get(accountId);
            MailInfo mailInfo = mailSendMap.get(mailId);
            if (ObjectUtil.hasNull(accountVo, mailInfo)) {
                return;
            }
            SecurityUserInfo userInfo = userInfoMap.get(accountVo.getUserId());
            if (Objects.isNull(userInfo)) {
                return;
            }
            userInfo.setOrgId(accountVo.getOrgId());
            try {
                HuakeSecurityContextHolder.setContext(userInfo);
                // MailSendInfo 转换 MailSendContentVo
                MailSendContentVo mailContent = MailSendContentVo.convertSendContent(mailInfo);
                MailContent mailSendContent = sendContentMap.getOrDefault(mailInfo.getMailId(), new MailContent());
                mailContent.setContent(mailSendContent.getContent());
                SysObjFileVo objFileVo = mailFileMap.get(mailInfo.getMailId());
                if (Objects.nonNull(objFileVo)) {
                    // 处理邮件附件
                    mailContent.setSysFiles(objFileVo.getFiles());
                }
                mailContent.setSendTime(timedRecord.getExpectSendTime());

                MailSendResult sendResult = mailSendService.asyncDoSend(mailInfo, mailContent, accountVo, userInfo, true);
                // 记录定时邮件发送状态、发送时间
                timedRecord.setExecuteStatus(sendResult.getSendStatus());
                timedRecord.setRealitySendTime(new Date());
                successTasks.getAndIncrement();
            } catch (Exception e) {
                log.error("mailTimedSendJobHandler execute exception! mailInfo = {}, accountVo = {}", mailInfo, accountVo, e);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
        //返回XXL-JOB执行备注
        return CharSequenceUtil.format(xxlSuccessResponse, totalTasks, successTasks);
    }


}
