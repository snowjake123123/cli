package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Tuple;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.vo.mail.BusinessArchiveChargeUserVo;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.file.api.dto.MailAttachmentDto;
import com.huake.erp.file.api.feign.RemoteFileService;
import com.huake.erp.file.api.feign.RemoteSysFileRelatedService;
import com.huake.erp.file.api.message.FileMessage;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.api.enums.MailArchivesFlagEnum;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.enums.MailSettingTypeEnum;
import com.huake.erp.mail.api.vo.MailFromArchivesVo;
import com.huake.erp.mail.api.vo.MailUserMailFromVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.dao.MailReceiveClueMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailContent;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReceiveClue;
import com.huake.erp.mail.enums.MailContentStorageTypeEnum;
import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.util.MailAttachmentConverter;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.MailSearchVo;
import com.huake.erp.mail.vo.account.MailAccountSettingVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.folder.UpdateMailFolderVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.resp.SysContactSimpleVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.system.api.feign.RemoteSysContactService;
import com.huake.erp.system.api.feign.RemoteSysParamSettingService;
import com.huake.erp.user.api.feign.RemoteSysOrganizationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * (MailInfo)表服务实现类
 *
 * @author sunxk
 * @since 2023-02-08
 */
@Slf4j
@Service
public class MailInfoService extends ServiceImpl<MailInfoMapper, MailInfo> {

    @Resource
    private MailFollowupEventService mailFollowupEventService;

    @Resource
    private RemoteFileService remoteFileService;

    @Resource
    private MailInfoService selfService;

    @Resource
    private RemoteSysFileRelatedService remoteFileRelatedService;

    @Resource
    private MailInfoMapper mailInfoMapper;

    @Resource
    private MailContentService mailContentService;

    @Resource
    private MailCommonCacheService mailCommonCacheService;

    @Resource
    private MailReceiveDispenseService mailReceiveDispenseService;
    @Resource
    private MailReceiveSeenRecordService receiveSeenRecordService;

    @Resource
    private MailReceiveClueService mailReceiveClueService;

    @Resource
    private MailReceiveClueMapper mailReceiveClueMapper;

    @Resource
    private MailContactsService mailContactsService;

    @Resource
    private MailCommonService mailCommonService;

    @Resource
    private MailAccountSettingService accountSettingService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private MailSingleShowMutationGuard singleShowMutationGuard;

    @Resource
    private RemoteSysContactService remoteSysContactService;

    @Resource
    private MailMergerService mailMergerService;

    @Resource
    private MailSendInfoService mailSendInfoService;

    @Resource
    @Lazy
    private RemoteSysParamSettingService remoteSysParamSettingService;

    @Resource
    private RemoteSysOrganizationService remoteSysOrganizationService;
    @Resource
    private OutboxService outboxService;
    @Resource
    private MailPushMsgService mailPushMsgService;
    @Resource
    private MailContentOssService mailContentOssService;

    /**
     * 查询邮件基本信息
     *
     * @param mailId 邮件id
     * @return 邮件基本信息
     */
    public MailInfo getMailInfoByMailId(Long mailId) {
        return mailInfoMapper.selectById(mailId);
    }


    /**
     * 查询邮件详细信息
     *
     * @param mailId 邮件id
     * @return 邮件基本信息
     */
    public MailDetailVo getReceiveDetailByMailId(Long mailId) {
        MailDetailVo detailVo = baseMapper.queryDetailById(mailId);
        if (null == detailVo) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        // 正文需要单独获取（可能存储在 OSS）
        var mailContent = mailContentService.getMailContentByMaiId(mailId);
        if (mailContent != null) {
            detailVo.setContent(mailContent.getContent());
        }
        detailVo.setReplyTo();
        detailVo.setDispenseType(MailDispenseTypeEnum.ORIGIN.getKey());
        return detailVo;
    }

    public List<MailInfo> getMailsByIds(Collection<Long> mailIds) {
        return mailInfoMapper.selectByIds(mailIds);
    }

    public List<MailInfo> getAccountMailByIdsAccountIdType(Collection<Long> mailIds, Long accountId, Long folderId) {
        if (CollUtil.isEmpty(mailIds) || Objects.isNull(accountId)) {
            return new ArrayList<>();
        }
        LambdaQueryWrapper<MailInfo> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(MailInfo::getAccountId, accountId);
        queryWrapper.eq(MailInfo::getFolderId, folderId);
        queryWrapper.in(MailInfo::getMailId, mailIds);
        return baseMapper.selectList(queryWrapper);
    }


    /**
     * 关联箱邮件分页查询
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailDetailVo>> relationPage(MailSearchVo mailSearchVO) {
        int pageNum = mailSearchVO.getPageNum();
        int pageSize = mailSearchVO.getPageSize();
        Page<MailDetailVo> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<MailDetailVo> mailPage = mailInfoMapper.getRelationMailPage(page, mailSearchVO);
        // 设置当前页邮箱建档信息
        List<MailDetailVo> pageRecords = mailPage.getRecords();
        setCrmArchives(pageRecords, user);
        return BaseResult.ofSuccess(mailPage);
    }


    /**
     * 线索邮件分页查询
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailDetailVo>> cluePage(MailSearchVo mailSearchVO) {
        int pageNum = mailSearchVO.getPageNum();
        int pageSize = mailSearchVO.getPageSize();
        Page<MailDetailVo> page = new Page<>(pageNum, pageSize);
        // 查询当前人分管账号的的所有线索邮箱
        SecurityUserInfo user = SecurityUtil.getUser();
        mailSearchVO.setUserId(user.getUserId());
        //根据用户id获取用户分管的邮箱accountId
        Set<Long> accountIds = Sets.newHashSet(user.getUserId());
        mailSearchVO.setAccountIds(accountIds);
        if (Objects.isNull(mailSearchVO.getArchivesFlag())) {
            Page<MailDetailVo> mailPage = mailReceiveClueMapper.getClueMailPage(page, mailSearchVO);
            // 设置当前页邮箱建档信息
            List<MailDetailVo> pageRecords = mailPage.getRecords();
            setCrmArchives(pageRecords, user);
            return BaseResult.ofSuccess(mailPage);
        } else {
            List<MailDetailVo> mailList = mailReceiveClueMapper.getClueMailPage(mailSearchVO);
            List<MailDetailVo> vos = pageFilter(mailList, mailSearchVO, user);
            return BaseResult.ofSuccess(PageUtil.getPage(vos, mailSearchVO.getPageNum(), mailSearchVO.getPageSize()));
        }
    }

    /**
     * 指定账号 待处理邮件分页查询 包含收件箱、自定义文件夹、分发邮件中的待处理邮件
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailDetailVo>> unDealPage(Long accountId, MailSearchVo mailSearchVO) {
        mailSearchVO.setAccountId(accountId);
        mailSearchVO.setIsDeal(false);
        mailSearchVO.setFolderType(MailFolderBoxEnum.INBOX.getKey());
        int pageNum = mailSearchVO.getPageNum();
        int pageSize = mailSearchVO.getPageSize();
        Page<MailDetailVo> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        // 是否查询已建档 如果为空 说明前端不过滤是否建档状态 查询当页的所有邮件正常匹配
        if (Objects.isNull(mailSearchVO.getArchivesFlag())) {
            Page<MailDetailVo> mailPage = mailInfoMapper.getUnDealPage(page, mailSearchVO);
            // 设置当前页邮箱建档信息
            List<MailDetailVo> pageRecords = mailPage.getRecords();
            setCrmArchives(pageRecords, user);
            return BaseResult.ofSuccess(mailPage);
        } else {
            List<MailDetailVo> mailList = mailInfoMapper.getUnDealPage(mailSearchVO);
            List<MailDetailVo> vos = pageFilter(mailList, mailSearchVO, user);
            return BaseResult.ofSuccess(PageUtil.getPage(vos, mailSearchVO.getPageNum(), mailSearchVO.getPageSize()));
        }
    }

    /**
     * 收件箱等文件夹邮件分页查询
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailDetailVo>> folderMailPage(Long accountId, MailSearchVo mailSearchVO) {
        mailSearchVO.setAccountId(accountId);
        mailSearchVO.setIsMail(true);
        int pageNum = mailSearchVO.getPageNum();
        int pageSize = mailSearchVO.getPageSize();
        Page<MailDetailVo> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        // 是否查询已建档 如果为空 说明前端不过滤是否建档状态 查询当页的所有邮件正常匹配
        if (Objects.isNull(mailSearchVO.getArchivesFlag())) {
            Page<MailDetailVo> mailPage = mailInfoMapper.getFolderMailPage(page, mailSearchVO);
            // 设置当前页邮箱建档信息
            List<MailDetailVo> pageRecords = mailPage.getRecords();
            setCrmArchives(pageRecords, user);
            return BaseResult.ofSuccess(mailPage);
        } else {
            List<MailDetailVo> mailList = mailInfoMapper.getFolderMailPage(mailSearchVO);
            List<MailDetailVo> vos = pageFilter(mailList, mailSearchVO, user);
            return BaseResult.ofSuccess(PageUtil.getPage(vos, mailSearchVO.getPageNum(), mailSearchVO.getPageSize()));
        }
    }

    /**
     * 用户待处理邮件分页查询 包含收件箱、自定义文件夹、线索邮件、分发邮件中的待处理邮件总数
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailDetailVo>> getUserUnDealPage(MailSearchVo mailSearchVO) {
        mailSearchVO.setIsDeal(false);
        mailSearchVO.setFolderType(MailFolderBoxEnum.INBOX.getKey());
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> accountIds = mailAccountInfoService.getUserAllMailAccount(user).stream().map(MailAccountVo::getAccountId).collect(Collectors.toSet());
        // 虚拟账号id 虚拟账号id等同于 用户id
        mailSearchVO.setUserId(user.getUserId());
        mailSearchVO.setAccountIds(accountIds);
        int pageNum = mailSearchVO.getPageNum();
        int pageSize = mailSearchVO.getPageSize();
        Page<MailDetailVo> page = new Page<>(pageNum, pageSize);
        // 是否查询已建档 如果为空 说明前端不过滤是否建档状态 查询当页的所有邮件正常匹配
        if (Objects.isNull(mailSearchVO.getArchivesFlag())) {
            Page<MailDetailVo> mailPage = mailInfoMapper.getUserUnDealPage(page, mailSearchVO);
            // 设置当前页邮箱建档信息
            List<MailDetailVo> pageRecords = mailPage.getRecords();
            setCrmArchives(pageRecords, user);
            return BaseResult.ofSuccess(mailPage);
        } else {
            List<MailDetailVo> mailList = mailInfoMapper.getUserUnDealPage(mailSearchVO);
            List<MailDetailVo> vos = pageFilter(mailList, mailSearchVO, user);
            return BaseResult.ofSuccess(PageUtil.getPage(vos, mailSearchVO.getPageNum(), mailSearchVO.getPageSize()));
        }
    }


    /**
     * 用户未读邮件分页查询 查询用户分管的所有邮箱未读邮件(不含垃圾箱)
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailDetailVo>> userUnReadPage(MailSearchVo mailSearchVO) {
        // 排除线索邮件
        mailSearchVO.setIsSeen(false);
        mailSearchVO.setFolderType(MailFolderBoxEnum.INBOX.getKey());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 虚拟账号id 虚拟账号id等同于 用户id
        mailSearchVO.setUserId(user.getUserId());
        Set<Long> accountIds = mailAccountInfoService.getUserAllMailAccount(user).stream().map(MailAccountVo::getAccountId).collect(Collectors.toSet());
        if (CollUtil.isEmpty(accountIds)) {
            // 没有邮箱账号时 仅查询线索邮件
            mailSearchVO.setAccountId(user.getUserId());
        } else {
            mailSearchVO.setAccountIds(accountIds);
        }
        int pageNum = mailSearchVO.getPageNum();
        int pageSize = mailSearchVO.getPageSize();
        Page<MailDetailVo> page = new Page<>(pageNum, pageSize);
        // 是否查询已建档 如果为空 说明前端不过滤是否建档状态 查询当页的所有邮件正常匹配
        if (Objects.isNull(mailSearchVO.getArchivesFlag())) {
            Page<MailDetailVo> mailPage = mailInfoMapper.getUserUnReadPage(page, mailSearchVO);
            // 设置当前页邮箱建档信息
            List<MailDetailVo> pageRecords = mailPage.getRecords();
            setCrmArchives(pageRecords, user);
            return BaseResult.ofSuccess(mailPage);
        } else {
            List<MailDetailVo> mailList = mailInfoMapper.getUserUnReadPage(mailSearchVO);
            List<MailDetailVo> vos = pageFilter(mailList, mailSearchVO, user);
            return BaseResult.ofSuccess(PageUtil.getPage(vos, mailSearchVO.getPageNum(), mailSearchVO.getPageSize()));
        }
    }


    /**
     * 设置收件箱邮件客户归档信息
     *
     * @param pageRecords 邮件接收详情列表
     */
    public void setCrmArchives(List<MailDetailVo> pageRecords, SecurityUserInfo user) {
        if (CollUtil.isEmpty(pageRecords)) {
            return;
        }

        // -------------------- 1. 邮箱收集 & 统一映射 --------------------
        // 收集所有邮件来源邮箱地址（按回复地址顺序，回复地址为空时使用发件人）
        Set<String> allFromAddresses = pageRecords.stream()
                .flatMap(vo -> resolveFromAddresses(vo).stream())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        // 获取 邮箱地址 → 档案信息 映射
        Map<String, MailFromArchivesVo> mailFromArchivesMap = mailCommonService.getMailFromArchivesMap(pageRecords);

        // -------------------- 2. 限制建档与例外 --------------------
        List<Integer> types = Lists.newArrayList(
                MailSettingTypeEnum.RESTRICT.getKey(),
                MailSettingTypeEnum.EXCEPTION.getKey()
        );
        Set<MailAccountSettingVo> settingVos = accountSettingService.getOrgSettingByTypes(user.getOrgId(), types);
        Map<Integer, Set<MailAccountSettingVo>> setMap = settingVos.stream()
                .collect(Collectors.groupingBy(MailAccountSettingVo::getType, Collectors.toSet()));

        Set<String> restrictAccounts = setMap.getOrDefault(MailSettingTypeEnum.RESTRICT.getKey(), Collections.emptySet())
                .stream().map(v -> normalizeEmail(v.getMailAccount())).collect(Collectors.toSet());

        Set<String> exceptionAccounts = setMap.getOrDefault(MailSettingTypeEnum.EXCEPTION.getKey(), Collections.emptySet())
                .stream().map(v -> normalizeEmail(v.getMailAccount())).collect(Collectors.toSet());

        Set<String> mailSuffixes = getMailSuffix(allFromAddresses);

        // -------------------- 3. 归并信息 --------------------
        List<Long> mailIds = pageRecords.stream().map(MailDetailVo::getMailId).toList();
        List<MailArchiveInfo> mailMergers = mailMergerService.getMergerArchiveByMailIds(mailIds);
        // 归并邮件设置分管人等信息
        mailCommonService.reflectSetArchives(mailMergers);
        Map<Long, List<MailArchiveInfo>> mailIdMergeMap = mailMergers.stream()
                .collect(Collectors.groupingBy(MailArchiveInfo::getMailId));

        // -------------------- 4. 统一缓存邮箱 → 档案信息 --------------------
        Map<String, Set<MailArchiveInfo>> unifiedArchiveInfoMap = new HashMap<>();
        for (String address : allFromAddresses) {
            Set<MailArchiveInfo> mergedInfos = new LinkedHashSet<>();

            // 邮箱建档信息
            MailFromArchivesVo fromVo = mailFromArchivesMap.get(address);
            if (fromVo != null && CollUtil.isNotEmpty(fromVo.getArchiveInfos())) {
                mergedInfos.addAll(fromVo.getArchiveInfos());
            }

            // 注意：这里没有加入 mailId 维度的归并记录
            // 因为不同邮件 mailId 不同，归并信息会在下文循环中合并
            unifiedArchiveInfoMap.put(address, MailArchiveInfo.sort(mergedInfos));
        }

        // -------------------- 5. 遍历邮件，赋值建档状态 --------------------
        for (MailDetailVo vo : pageRecords) {
            List<String> fromAddresses = resolveFromAddresses(vo);
            String fromAddress = selectFromAddress(fromAddresses, mailFromArchivesMap,
                    mailSuffixes, exceptionAccounts, restrictAccounts);
            if (CharSequenceUtil.isBlank(fromAddress)) {
                continue;
            }

            // 邮箱尾缀例外判断
            if (CharSequenceUtil.contains(fromAddress, StrPool.AT)) {
                vo.setIsException(exceptionAccounts.contains(fromAddress.substring(fromAddress.indexOf(StrPool.AT))));
            }

            // 合并档案信息
            Set<MailArchiveInfo> finalArchiveInfos = new LinkedHashSet<>();
            // 记录发件人或回复地址的所有匹配档案信息 （避免重复）ps:解决先归并再归档重复的情况
            Set<String> fromAddressArchives = new HashSet<>();
            // 1. 再合并归并记录（按 mailId）
            List<MailArchiveInfo> mergerInfos = mailIdMergeMap.get(vo.getMailId());
            if (CollUtil.isNotEmpty(mergerInfos)) {
                vo.setIsMerger(true);
                finalArchiveInfos.addAll(mergerInfos);
                // 记录归并来源邮箱
                fromAddressArchives.addAll(mergerInfos.stream().map(info -> info.getArchivesId() + "_" + info.getArchivesName()).collect(Collectors.toSet()));
            }

            // 2. 先合并全局邮箱档案信息
            Set<MailArchiveInfo> unifiedInfos = unifiedArchiveInfoMap.get(fromAddress);
            if (CollUtil.isNotEmpty(unifiedInfos)) {
                for (MailArchiveInfo mailArchiveInfo : unifiedInfos) {
                    // 记录全局邮箱来源
                    if (fromAddressArchives.add(mailArchiveInfo.getArchivesId() + "_" + mailArchiveInfo.getArchivesName())) {
                        finalArchiveInfos.add(mailArchiveInfo);
                    }
                }
            }
            if (CollUtil.isNotEmpty(finalArchiveInfos)) {
                // 排序 客户优先、回收站客户次优先
                finalArchiveInfos = MailArchiveInfo.sort(finalArchiveInfos);
            }
            int archivesFlag = getArchivesFlag(user, finalArchiveInfos, fromAddress, mailSuffixes, exceptionAccounts, restrictAccounts);
            vo.setArchivesFlag(archivesFlag);

            // -------------------- 7. 拷贝一份，防止引用被覆盖 --------------------
            Set<MailArchiveInfo> tempArchiveInfos = finalArchiveInfos.stream()
                    .map(info -> BeanUtil.copyProperties(info, MailArchiveInfo.class))
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            vo.setArchiveInfos(tempArchiveInfos);
        }
    }

    private int getArchivesFlag(SecurityUserInfo user, Set<MailArchiveInfo> finalArchiveInfos, String fromAddress,
                                Set<String> mailSuffixes, Set<String> exceptionAccounts, Set<String> restrictAccounts) {
        // -------------------- 6. 计算建档标志 --------------------
        int archivesFlag = MailArchivesFlagEnum.NO_ARCHIVES.getKey();
        if (CollUtil.isNotEmpty(finalArchiveInfos)) {
            // 已建档
            MailArchiveInfo mailArchiveInfo = CollUtil.get(finalArchiveInfos, 0);
            List<BusinessArchiveChargeUserVo> allChargeUsers = mailArchiveInfo.getChargeUserVos();
            boolean containsCurrentUser = allChargeUsers.stream()
                    .anyMatch(u -> Objects.equals(u.getChargeUserId(), user.getUserId()));

            if (containsCurrentUser) {
                archivesFlag = MailArchivesFlagEnum.ARCHIVES_WITH_OWNER.getKey();
            } else {
                // 已建档但分管人不包含当前用户
                archivesFlag = MailArchivesFlagEnum.ARCHIVES_NO_OWNER.getKey();
            }
            if (BizSourceBillTypeEnum.CUSTOMER.getValue().equals(mailArchiveInfo.getSourceBillType())
                    && Boolean.TRUE.equals(mailArchiveInfo.getIsPublic())) {
                archivesFlag = MailArchivesFlagEnum.ARCHIVES_PUBLIC.getKey();
            }
            setArchiveContactNames(mailArchiveInfo, Sets.newHashSet(fromAddress));
        } else {
            // 未建档 — 判断疑似建档、限制建档
            if (CharSequenceUtil.contains(fromAddress, StrPool.AT)) {
                String suffix = fromAddress.substring(fromAddress.indexOf(StrPool.AT));
                if (mailSuffixes.contains(suffix) && !exceptionAccounts.contains(suffix)) {
                    archivesFlag = MailArchivesFlagEnum.UNCERTAIN_ARCHIVES.getKey();
                }
            }
            if (restrictAccounts.contains(fromAddress)) {
                archivesFlag = MailArchivesFlagEnum.LIMIT_ARCHIVES.getKey();
            }
        }
        return archivesFlag;
    }

    /**
     * 获取邮件来源邮箱地址，保留回复地址的原始顺序。
     */
    private List<String> resolveFromAddresses(MailDetailVo vo) {
        if (CharSequenceUtil.isNotBlank(vo.getReplayTo())) {
            List<String> replyAddresses = Arrays.stream(vo.getReplayTo().split(StrPool.COMMA))
                    .map(MailIdUtil::handleContactAddress)
                    .map(this::normalizeEmail)
                    .filter(CharSequenceUtil::isNotBlank)
                    .distinct()
                    .toList();
            if (CollUtil.isNotEmpty(replyAddresses)) {
                return replyAddresses;
            }
        }
        String fromAddress = normalizeEmail(vo.getFromAddress());
        return CharSequenceUtil.isBlank(fromAddress) ? Collections.emptyList() : List.of(fromAddress);
    }

    /**
     * 回复地址中优先选择已建档地址；全部未建档时优先选择疑似建档地址。
     */
    private String selectFromAddress(List<String> fromAddresses,
                                     Map<String, MailFromArchivesVo> mailFromArchivesMap,
                                     Set<String> mailSuffixes,
                                     Set<String> exceptionAccounts,
                                     Set<String> restrictAccounts) {
        if (CollUtil.isEmpty(fromAddresses)) {
            return "";
        }
        Optional<String> archivedAddress = fromAddresses.stream()
                .filter(address -> {
                    MailFromArchivesVo archivesVo = mailFromArchivesMap.get(address);
                    return archivesVo != null && CollUtil.isNotEmpty(archivesVo.getArchiveInfos());
                })
                .findFirst();
        return archivedAddress.orElseGet(() -> fromAddresses.stream()
                .filter(address -> isUncertainArchiveAddress(address, mailSuffixes, exceptionAccounts, restrictAccounts))
                .findFirst()
                .orElse(fromAddresses.get(0)));
    }

    private boolean isUncertainArchiveAddress(String address, Set<String> mailSuffixes,
                                              Set<String> exceptionAccounts, Set<String> restrictAccounts) {
        int atIndex = address.indexOf(StrPool.AT);
        if (atIndex < 0) {
            return false;
        }
        String suffix = address.substring(atIndex);
        return mailSuffixes.contains(suffix)
                && !exceptionAccounts.contains(suffix)
                && !restrictAccounts.contains(address);
    }

    /**
     * 规范邮箱格式（去空格 + 小写）
     */
    private String normalizeEmail(String email) {
        return Optional.ofNullable(email)
                .map(e -> e.trim().toLowerCase())
                .orElse("");
    }

    /**
     * 填充发件箱、草稿箱联系人名称
     *
     * @param mailArchiveInfo 档案信息
     * @param fromAddressSet  发件人地址
     */
    public void setArchiveContactNames(MailArchiveInfo mailArchiveInfo, Set<String> fromAddressSet) {
        // 匹配
        List<SysContactSimpleVo> contactVos = mailArchiveInfo.getContactVos();
        Set<String> contactNames = Sets.newHashSet();
        if (CollUtil.isNotEmpty(contactVos)) {
            // 匹配联系人
            for (SysContactSimpleVo contactVo : contactVos) {
                for (String fromAddress : fromAddressSet) {
                    if (CharSequenceUtil.isNotBlank(contactVo.getContactName())
                            && (CharSequenceUtil.equalsIgnoreCase(contactVo.getCommonMail(), fromAddress)
                            || CharSequenceUtil.equalsIgnoreCase(contactVo.getAlternativeMail(), fromAddress))) {
                        contactNames.add(contactVo.getContactName());
                    }
                }
            }
        }
        mailArchiveInfo.setContactNames(String.join("、", contactNames));
    }

    /**
     * 从邮件接收详情列表中提取邮箱后缀集合。
     *
     * @param mails 邮件接收详情列表，包含每封邮件的详细接收信息。
     * @return 返回一个包含不重复邮箱后缀的集合。
     */
    public Set<String> getMailSuffix(Set<String> mails) {
        List<String> mailSuffixList = mails.stream().filter(mail -> mail.contains(StrPool.AT))
                .map(mail -> mail.substring(mail.indexOf(StrPool.AT))).collect(Collectors.toSet()).stream().toList();
        BaseResult<List<SysContact>> contactListResult = remoteSysContactService.searchContactByMailDomain(mailSuffixList);
        if (contactListResult == null || !contactListResult.isSuccess()) {
            log.error("查询邮件接收详情列表中提取邮箱后缀集合失败，{}", contactListResult);
            return Collections.emptySet();
        }
        // 常用邮箱
        List<SysContact> contactList = contactListResult.getData();
        List<SysContact> commonMailList = contactList.stream().filter(o -> Objects.nonNull(o.getCommonMail())).toList();
        Map<String, List<SysContact>> commonMailMap = commonMailList.stream()
                .filter(Objects::nonNull)
                .filter(v -> CharSequenceUtil.isNotBlank(v.getCommonMail()))
                .collect(Collectors.groupingBy(v -> v.getCommonMail().toLowerCase()));

        // 备用邮箱
        List<SysContact> alternativeMailList = contactList.stream()
                .filter(o -> Objects.nonNull(o.getAlternativeMail())).toList();
        Map<String, List<SysContact>> alternativeMailMap = alternativeMailList.stream()
                .filter(Objects::nonNull)
                .filter(v -> CharSequenceUtil.isNotBlank(v.getAlternativeMail()))
                .collect(Collectors.groupingBy(v -> v.getAlternativeMail().toLowerCase()));

        Set<String> mailAddress = new HashSet<>();
        mailAddress.addAll(commonMailMap.keySet());
        mailAddress.addAll(alternativeMailMap.keySet());
        return mailAddress.stream().filter(mail -> mail.contains(StrPool.AT))
                .map(mail -> mail.substring(mail.indexOf(StrPool.AT))).collect(Collectors.toSet());
    }


    /**
     * 分页&过滤是否建档
     */
    public List<MailDetailVo> pageFilter(List<MailDetailVo> mailList, MailSearchVo mailSearchVO, SecurityUserInfo user) {
        if (CollUtil.isEmpty(mailList)) {
            return mailList;
        }
        // 设置邮件建档信息
        setCrmArchives(mailList, user);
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
     * 保存接收邮件
     *
     * @param user            邮箱账号
     * @param mailAllFieldVos 接收邮件
     * @param mailFolderInfo  邮箱文件夹
     * @param isDeal          是否处理
     * @return #{@link MailInfo}
     */
    @Transactional(rollbackFor = Exception.class)
    public List<MailInfo> saveMailInfos(SecurityUserInfo user, Set<MailAllFieldVo> mailAllFieldVos, MailFolderInfo mailFolderInfo, Boolean isDeal) {
        if (CollUtil.isEmpty(mailAllFieldVos)) {
            return Lists.newArrayList();
        }
        log.info("开始保存邮件 tenantId={} orgId={} userId={} accountId={} folderId={} mailCount={}",
                user.getTenantId(), user.getOrgId(), user.getUserId(), mailFolderInfo.getAccountId(), mailFolderInfo.getFolderId(), mailAllFieldVos.size());
        Long userId = user.getUserId();
        Long orgId = user.getOrgId();
        Date date = new Date();
        mailAllFieldVos.forEach(mailInfo -> {
            mailInfo.setCreateBy(userId);
            mailInfo.setFolderId(mailFolderInfo.getFolderId());
            mailInfo.setFolderType(mailFolderInfo.getFolderType());
            mailInfo.setCreateTime(date);
            mailInfo.setUpdateBy(userId);
            mailInfo.setUpdateTime(date);
            mailInfo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            mailInfo.setSendStatus(MailSendStatusEnum.SUCCESS.getKey());
            // 历史邮件 默认已处理
            mailInfo.setIsDeal(isDeal);
            mailInfo.setOrgId(orgId);
            mailInfo.setTenantId(user.getTenantId());
            if (mailFolderInfo.isSendFolder()) {
                // 发件箱默认已读、默认已处理
                mailInfo.setIsSeen(true);
                mailInfo.setSeenTime(date);
                mailInfo.setIsDeal(true);
            }
        });
        List<MailInfo> mailInfos = BeanUtil.copyToList(mailAllFieldVos, MailInfo.class);
        // 保存本次同步的邮件
        boolean anyMatch = mailInfos.stream().anyMatch(v -> v.getOrgId() == null || v.getTenantId() == null);
        if (anyMatch) {
            log.error("保存接收邮件失败，存在orgId或tenantId为null的邮件，{}", mailInfos);
        }
        mailInfoMapper.saveMailInfos(mailInfos);
        // 保存邮件附件
        List<Tuple> attachmentList = Lists.newArrayList();
        mailAllFieldVos.stream().filter(s -> CollUtil.isNotEmpty(s.getTuples())).forEach(v -> attachmentList.addAll(v.getTuples()));
        this.saveMailAttachment(attachmentList, null, user.getTenantId(), user.getOrgId(), user.getUserId());
        // 保存邮件正文信息
        mailContentService.saveMailContents(mailAllFieldVos);
        //保存收件箱邮箱地址信息
        mailContactsService.saveContacts(mailInfos);
        // 自动归并线索邮件 isDeal false 说明是新增邮件 不是历史邮件
        List<MailReceiveClue> clueMails;
        // 仅收件箱需要自动归并线索邮件
        log.info("原始邮件已在事务内保存，检查线索归并条件 accountId={} folderId={} folderType={} isDeal={} sendFolder={} mailCount={}",
                mailFolderInfo.getAccountId(), mailFolderInfo.getFolderId(), mailFolderInfo.getFolderType(), isDeal, mailFolderInfo.isSendFolder(), mailAllFieldVos.size());
        if (Boolean.FALSE.equals(isDeal) && !mailFolderInfo.isSendFolder()) {
            clueMails = mailReceiveClueService.autoMerger2Clue(user, mailAllFieldVos);
            log.info("[mail-clue] 自动归并返回 accountId={} folderId={} sourceMailCount={} clueMailCount={}",
                    mailFolderInfo.getAccountId(), mailFolderInfo.getFolderId(), mailAllFieldVos.size(), CollUtil.size(clueMails));
            // 推送线索邮件消息
            if (CollUtil.isNotEmpty(clueMails)) {
                // 创建邮件ID到主题的映射
                Map<Long, String> mailIdToSubjectMap = mailInfos.stream().collect(Collectors.toMap(MailInfo::getMailId, MailInfo::getSubject));

                // 为每个线索邮件推送消息
                for (MailReceiveClue clueReceiveInfo : clueMails) {
                    String subject = mailIdToSubjectMap.get(clueReceiveInfo.getSourceMailId());
                    log.info("[mail-clue] 检查线索消息推送 mailId={} sourceMailId={} targetAccountId={} hasSubject={}",
                            clueReceiveInfo.getMailId(), clueReceiveInfo.getSourceMailId(), clueReceiveInfo.getAccountId(), CharSequenceUtil.isNotBlank(subject));
                    if (CharSequenceUtil.isNotBlank(subject)) {
                        mailPushMsgService.pushClueMailsMsg(clueReceiveInfo, subject);
                        log.info("[mail-clue] 线索消息推送调用返回 mailId={} sourceMailId={} targetAccountId={}",
                                clueReceiveInfo.getMailId(), clueReceiveInfo.getSourceMailId(), clueReceiveInfo.getAccountId());
                    }
                }
            }
        }
        // 缓存本次保存的uid
        Set<String> uniqueKeys = mailInfos.stream().map(MailInfo::getUniqueKey).collect(Collectors.toSet());
        Long accountId = mailFolderInfo.getAccountId();
        mailCommonCacheService.appendMailUniqueKey(user.getTenantId(), user.getOrgId(), accountId, mailFolderInfo.getFolderId(), uniqueKeys);
        return mailInfos;
    }

    /**
     * 上传邮件附件
     *
     * @param attachmentList 同步邮件
     */
    public void saveMailAttachment(List<Tuple> attachmentList, List<Long> deleteMailIds, Long tenantId, Long orgId, Long userId) {
        if (CollUtil.isEmpty(attachmentList)) {
            return;
        }
        List<Tuple> truelyList = Lists.newArrayList();
        List<Tuple> contentList = Lists.newArrayList();
        attachmentList.forEach(v -> {
            Integer objType = v.get(2);
            if (FileObjTypeEnum.MAIL_ATTACHMENT.getObjType().equals(objType)) {
                truelyList.add(v);
            } else if (FileObjTypeEnum.MAIL_CONTENT_ATTACHMENT.getObjType().equals(objType)) {
                contentList.add(v);
            }
        });
        // 删除掉旧文件关联信息
        if (CollUtil.isNotEmpty(deleteMailIds)) {
//            remoteFileRelatedService.deleteFileRelatedByObjIds(deleteMailIds);
            outboxService.sendMessage(deleteMailIds, FileMessage.deleteFileRelatedByObjIds());
        }
        if (CollUtil.isNotEmpty(truelyList)) {
            List<MailAttachmentDto> attachmentDtos = MailAttachmentConverter.convertTuplesToDto(truelyList);
            BaseResult<Void> result = remoteFileService.uploadMailAttachment(attachmentDtos, FileObjTypeEnum.MAIL_ATTACHMENT.getObjType(), tenantId, orgId, userId);
            if (!result.isSuccess()) {
                log.error("上传邮件附件失败。详细信息：{}", result.getMsg());
            }
        }
        if (CollUtil.isNotEmpty(contentList)) {
            List<MailAttachmentDto> contentDtos = MailAttachmentConverter.convertTuplesToDto(contentList);
            BaseResult<Void> result = remoteFileService.uploadMailAttachment(contentDtos, FileObjTypeEnum.MAIL_CONTENT_ATTACHMENT.getObjType(), tenantId, orgId, userId);
            if (!result.isSuccess()) {
                log.error("上传邮件正文附件失败。详细信息：{}", result.getMsg());
            }
        }
    }


    /**
     * 更新邮件为已回复状态
     *
     * @param mailId  被回复邮件id
     * @param isReply 是否已回复
     */
    public void updateMailIsReplay(Long mailId, boolean isReply) {
        baseMapper.updateMailIsReplay(mailId, isReply);
    }


    /**
     * 更新邮件为已回执状态
     *
     * @param mailId 被回复邮件id
     */
    public void updateMailIsReceipt(Long mailId) {
        MailInfo mailInfo = this.mailInfoMapper.selectById(mailId);
        if (Objects.isNull(mailInfo) || Boolean.TRUE.equals(mailInfo.getIsReceipt())) {
            return;
        }
        mailInfo.setIsReceipt(true);
        super.updateById(mailInfo);
    }


    /**
     * 增加邮件备注
     *
     * @param mailId  邮件id
     * @param remarks 备注信息
     * @return int
     */
    public BaseResult<Integer> addRemarks(Long mailId, String remarks) {
        baseMapper.update(null, new LambdaUpdateWrapper<MailInfo>().set(MailInfo::getRemarks, remarks).eq(MailInfo::getMailId, mailId));
        return BaseResult.ofSuccess();
    }

    /**
     * 查询账号下的所有邮件ID (包括逻辑删除的)
     *
     * @param accountId 账号ID
     * @return mailIds
     */
    public List<Long> selectMailIdsByAccountId(Long accountId) {
        return baseMapper.selectMailIdsByAccountId(accountId);
    }

    /**
     * 物理删除邮件信息
     *
     * @param mailIds 邮件ID集合
     */
    public void physicsMailsByMailIds(List<Long> mailIds) {
        if (CollUtil.isNotEmpty(mailIds)) {
            baseMapper.physicsMailsByMailIds(mailIds);
        }
    }

    /**
     * 删除邮件备注
     *
     * @param mailId 邮件id
     * @return int
     */
    public Integer delRemarks(Long mailId) {
        LambdaUpdateWrapper<MailInfo> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.eq(MailInfo::getMailId, mailId);
        lambdaUpdateWrapper.set(MailInfo::getRemarks, null);
        return baseMapper.update(null, lambdaUpdateWrapper);
    }


    /**
     * 根据发件人地址获取接收的邮件信息
     *
     * @param fromAddress 发件人地址的集合
     * @return 根据发件人地址获取的接收的邮件信息列表
     */
    public List<MailInfo> getReceiveMailByFromAddress(Set<String> fromAddress) {
        if (CollUtil.isEmpty(fromAddress)) {
            return Lists.newArrayList();
        }
        return mailInfoMapper.getReceiveMailByFromAddress(fromAddress);
    }


    /**
     * 查询某段时间内某账号的所有未删除的邮件
     *
     * @param accountId 账号id
     * @param startDate 起始日期
     * @param endDate   截止日期
     * @return #{@link MailInfo}
     */
    public List<MailDetailVo> selectReceiveMails(Long accountId, Date startDate, Date endDate) {
        return mailInfoMapper.selectReceiveMails(accountId, startDate, endDate);
    }


    /**
     * 从回收站批量删除收件箱邮件
     *
     * @param deleteMailIds    主键
     * @param validateDispense 校验是否被分发
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByMailIds(Collection<Long> deleteMailIds, Boolean validateDispense) {
        // 判断删除数据是否为空
        if (CollUtil.isEmpty(deleteMailIds)) {
            return;
        }
        singleShowMutationGuard.assertDestructiveMutationAllowed(deleteMailIds);

        // 修改邮件信息为删除状态
        baseMapper.logicBatchDelete(deleteMailIds);
        mailFollowupEventService.originDeleted(new ArrayList<>(deleteMailIds));
        // 从回收站删除收件箱邮件时 需要把源邮件分发|归并出去的邮件物理删除
        List<Long> dispenseIds = new ArrayList<>();
        if (Boolean.TRUE.equals(validateDispense)) {
            dispenseIds.addAll(mailReceiveDispenseService.getDispenseIdsBySourceMailIds(deleteMailIds));
        }
        // 被分发的邮件物理删除
        if (CollUtil.isNotEmpty(dispenseIds)) {
            baseMapper.physicsMailsByMailIds(dispenseIds);
            deleteMailIds.addAll(dispenseIds);
        }
        // 物理删除邮件正文信息
        mailContentService.physicsDelMailsByMailIds(deleteMailIds);
        // 删除邮件联系人
        mailContactsService.physicsDelMailsByMailIds(deleteMailIds);
        // 删除已读记录
        receiveSeenRecordService.delSeenRecord(new HashSet<>(deleteMailIds));
        // 删除文件关联信息
        outboxService.sendMessage(deleteMailIds, FileMessage.deleteFileRelatedByObjIds());
//        remoteFileRelatedService.deleteFileRelatedByObjIds(deleteMailIds);
    }


    /**
     * 根据账号id和文件夹id查询所有邮件的uid
     *
     * @param accountId 账号id
     * @param folderId  文件夹id
     * @return 邮件uid集合
     */
    public Set<String> queryAllUidByAccountIdAndFolder(Long accountId, Long folderId) {
        return mailInfoMapper.queryAllUidByAccountIdAndFolder(accountId, folderId);
    }


    /**
     * 覆盖更新邮件附件标识、主题、抄送人、密送人等字段
     *
     * @param mailInfos 收件收件
     */
    public void coverUpdateReceiveMails(List<MailInfo> mailInfos) {
        if (CollUtil.isEmpty(mailInfos)) {
            return;
        }
        mailInfoMapper.coverUpdateReceiveMails(mailInfos);
        // 更新收件箱地址信息
        mailContactsService.saveContacts(mailInfos);
    }


    /**
     * 清理已删除邮件
     */
    @Transactional(rollbackFor = Exception.class)
    public void cleanJunkMails() {
        log.info("垃圾邮件清理任务开始");
        Map<Long, Long> allOrganizationMap = remoteSysOrganizationService.getAllOrganizationMap().getData();
        if (CollUtil.isEmpty(allOrganizationMap)) {
            return;
        }
        // 查询要删除的邮件
        allOrganizationMap.forEach((orgId, tenantId) -> {
            SysParamSetting paramSetting = remoteSysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.MAIL_JUNK_CLEAN_SWITCH.getParamKey(), orgId, tenantId).getData();
            if (null == paramSetting || Boolean.FALSE.equals(BooleanUtil.toBoolean(paramSetting.getParamValue()))) {
                log.info("=========== 【垃圾邮件清理任务】orgId = {}=========== 垃圾邮件自动清理开关 未配置或未打开", orgId);
                return;
            }
            SysParamSetting mailJunkSaveTime = remoteSysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.MAIL_JUNK_SAVE_TIME.getParamKey(), orgId, tenantId).getData();
            if (null == mailJunkSaveTime || CharSequenceUtil.isBlank(mailJunkSaveTime.getParamValue())) {
                log.info("=========== 【垃圾邮件清理任务】orgId = {}=========== 清理时间配置未打开", orgId);
                return;
            }
            // 系统清理按当前组织投递失效事实，处理结束后恢复调用方上下文。
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(tenantId, orgId, 0L));
            try {
                String paramValue = mailJunkSaveTime.getParamValue();
                List<Long> mailIds = mailInfoMapper.getJunkMailIdsBySaveTime(Integer.parseInt(paramValue), orgId, tenantId);
                if (CollUtil.isEmpty(mailIds)) {
                    log.info("=========== 【垃圾邮件清理任务】orgId = {}=========== 没有垃圾邮件需要清理", orgId);
                    return;
                }
                log.info("=========== 【垃圾邮件清理任务】orgId = {} mailIds = {}", orgId, mailIds);
                selfService.deleteByMailIds(mailIds, false);
            } catch (Exception e) {
                log.error("=========== 【垃圾邮件清理任务】orgId = {}=========== deleteByMailIds error", orgId, e);
            } finally {
                if (previous == null) {
                    HuakeSecurityContextHolder.clearContext();
                } else {
                    HuakeSecurityContextHolder.setContext(previous);
                }
            }
        });
    }

    public void updateMailSeenStatus(Boolean markValue, List<MailInfo> mailInfos, List<Long> needSeenTimeIds) {
        if (CollUtil.isEmpty(mailInfos)) {
            return;
        }
        Set<Long> mailIds = mailInfos.stream().map(MailInfo::getMailId).collect(Collectors.toSet());
        if (Boolean.TRUE.equals(markValue)) {
            // 标记为已读时 第一次已读的需要记录已读时间
            mailInfos.forEach(v -> {
                if (Objects.isNull(v.getSeenTime())) {
                    needSeenTimeIds.add(v.getMailId());
                }
            });
            // 修改邮件已读状态 并记录已读时间
            if (CollUtil.isNotEmpty(needSeenTimeIds)) {
                LambdaUpdateWrapper<MailInfo> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                lambdaUpdateWrapper.in(MailInfo::getMailId, needSeenTimeIds);
                lambdaUpdateWrapper.set(MailInfo::getIsSeen, markValue);
                lambdaUpdateWrapper.set(MailInfo::getSeenTime, new Date());
                update(lambdaUpdateWrapper);
            }
        }
        // 保存不需要记录已读时间的
        Collection<Long> subtract = CollUtil.subtract(mailIds, needSeenTimeIds);
        if (CollUtil.isNotEmpty(subtract)) {
            LambdaUpdateWrapper<MailInfo> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
            lambdaUpdateWrapper.in(MailInfo::getMailId, subtract);
            lambdaUpdateWrapper.set(MailInfo::getIsSeen, markValue);
            update(lambdaUpdateWrapper);
        }
    }


    /**
     * 根据邮件VO列表查询发件人地址信息
     *
     * @param mailVos 邮件VO列表，包含邮件ID和分发类型
     * @return 包含mailId和fromAddress的邮件信息列表，同时返回dispenseType
     * @author 杨海生
     * @since 2025-8-4
     */
    public List<MailInfo> queryFromAddressByMailVos(List<MailVo> mailVos) {
        if (CollUtil.isEmpty(mailVos)) {
            return Lists.newArrayList();
        }

        List<MailInfo> resultList = Lists.newArrayList();

        // 根据dispenseType分组
        Map<Integer, List<MailVo>> typeGroupMap = mailVos.stream().collect(Collectors.groupingBy(MailVo::getDispenseType));

        for (Map.Entry<Integer, List<MailVo>> entry : typeGroupMap.entrySet()) {
            Integer dispenseType = entry.getKey();
            List<Long> mailIds = entry.getValue().stream().map(MailVo::getMailId).collect(Collectors.toList());

            if (CollUtil.isEmpty(mailIds)) {
                continue;
            }

            List<MailInfo> currentResults = Lists.newArrayList();
            // 查询邮件、分发邮件、线索邮件信息 包含发件人地址和回复地址
            if (MailDispenseTypeEnum.ORIGIN.getKey().equals(dispenseType)) {
                currentResults = getMailsByIds(mailIds);
                currentResults.forEach(mail -> mail.setDispenseType(dispenseType));
            } else if (MailDispenseTypeEnum.DISPENSE.getKey().equals(dispenseType)) {
                // 分发邮件：查询分发记录并转换为MailReceiveInfo
                currentResults = mailReceiveDispenseService.query4MailsByDispenseIds(mailIds);
            } else if (MailDispenseTypeEnum.CLUE.getKey().equals(dispenseType)) {
                // 线索邮件：查询线索记录并转换为MailReceiveInfo
                currentResults = mailReceiveClueService.query4MailsByClueMailIds(mailIds);
            }

            // 为查询结果设置dispenseType
            if (CollUtil.isNotEmpty(currentResults)) {
                resultList.addAll(currentResults);
            }
        }

        return resultList;
    }


    public void updateMailFolderId(List<UpdateMailFolderVo> updateMailFolderVos) {
        if (CollUtil.isEmpty(updateMailFolderVos)) {
            return;
        }
        baseMapper.updateMailFolderId(updateMailFolderVos);
    }

    /**
     * 更新邮件回复ID
     *
     * @param mailId      邮件ID
     * @param replyMailId 回复邮件ID
     */
    public void updateMailReplyId(Long mailId, Long replyMailId) {
        baseMapper.updateMailReplyId(mailId, replyMailId);
    }

    public UpdateMailFolderVo getFolderMaxUid(Long accountId) {
        return baseMapper.getFolderMaxUid(accountId);
    }


    /**
     * 获取uid为空的邮件
     *
     * @param messageIds 邮件messageIds
     * @param accountId  账号id
     * @return #{@link MailInfo}
     */
    public List<MailInfo> getUidNullMailsByMessageIdsAndAccountId(Set<String> messageIds, Long accountId) {
        if (CollUtil.isEmpty(messageIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getUidNullMailsByMessageIdsAndAccountId(messageIds, accountId);
    }


    /**
     * 查询用户邮件联系人
     *
     * @param userIds 用户ids
     * @return mailFrom
     */
    public List<MailUserMailFromVo> getInboxMailFromByUserIds(List<Long> userIds, Long orgId) {
        return baseMapper.getInboxMailFromByUserIds(userIds, orgId);
    }


    /**
     * 查询用户邮件联系人
     *
     * @param userIds 用户ids
     * @return mailFrom
     */
    public List<MailUserMailFromVo> getSendMailFromByUserIds(List<Long> userIds, Long orgId, Date startDate, Date endDate) {
        return baseMapper.getSendMailFromByUserIds(userIds, orgId, startDate, endDate);
    }

    /**
     * 查询回复邮件
     *
     * @param mailId 邮件id
     * @return 邮件基本信息
     */
    public List<MailDetailVo> getReplayMailsByMailId(Long mailId) {
        return baseMapper.getReplayMailsByMailId(mailId);
    }

    /**
     * 处理历史邮件,上传邮件正文到OSS（异步处理所有邮件）
     * <p>
     * 优化点：
     * 1. 一次调用处理所有邮件，循环分批直到全部完成
     * 2. 邮箱账号一次性加载，避免每批次重复查询
     * 3. 使用批量上传 OSS 提升效率
     *
     * @param batchSize 每批处理数量（可选，默认200）
     */
    public void migrateHistoryMailsToOssAsync(Integer batchSize) {
        if (batchSize == null || batchSize <= 0) {
            batchSize = 200;
        }

        log.info("======== 开始异步处理历史邮件迁移到OSS，批次大小: {} ========", batchSize);

        // 1. 一次性查询所有邮箱账号信息并缓存
        List<MailAccountInfo> allAccounts = mailAccountInfoService.listAll();
        Map<Long, MailAccountInfo> accountMap = allAccounts.stream()
                .collect(Collectors.toMap(MailAccountInfo::getAccountId, a -> a, (a1, a2) -> a1));
        log.info("已加载 {} 个邮箱账号信息", allAccounts.size());

        // 2. 循环分批处理，直到没有更多记录
        long totalProcessed = 0;
        long totalSuccess = 0;
        long totalFailed = 0;
        int batchNumber = 0;

        while (true) {
            batchNumber++;
            // 查询待处理的一批邮件
            List<MailContent> batch = queryPendingBatch(batchSize);
            if (CollUtil.isEmpty(batch)) {
                log.info("没有更多待处理的邮件，迁移任务完成");
                break;
            }

            log.info("第 {} 批次：查询到 {} 条待处理邮件", batchNumber, batch.size());

            // 批量处理当前批次
            Map<String, Object> batchResult = processMigrateBatch(batch, accountMap);

            int batchTotal = (int) batchResult.get("total");
            int batchSuccess = (int) batchResult.get("success");
            int batchFailed = (int) batchResult.get("failed");

            totalProcessed += batchTotal;
            totalSuccess += batchSuccess;
            totalFailed += batchFailed;

            log.info("第 {} 批次完成：处理 {} 条, 成功 {} 条, 失败 {} 条 | 累计：总处理 {} 条, 成功 {} 条, 失败 {} 条",
                    batchNumber, batchTotal, batchSuccess, batchFailed,
                    totalProcessed, totalSuccess, totalFailed);
        }

        log.info("======== 邮件迁移全部完成：总处理 {} 条, 成功 {} 条, 失败 {} 条 ========",
                totalProcessed, totalSuccess, totalFailed);
    }

    /**
     * 查询待处理的一批邮件（存储类型为DB且正文不为空，自动过滤掉账号不存在的邮件，且内容大小超过阈值）
     *
     * @param batchSize 批次大小
     * @return 待处理的邮件列表
     */
    private List<MailContent> queryPendingBatch(Integer batchSize) {
        return mailContentService.selectPendingMigrationBatch(batchSize);
    }

    /**
     * 批量处理邮件迁移到OSS（使用批量上传优化）
     *
     * @param mailContents 邮件内容列表
     * @param accountMap   邮箱账号映射
     * @return 处理结果统计
     */
    public Map<String, Object> processMigrateBatch(List<MailContent> mailContents, Map<Long, MailAccountInfo> accountMap) {
        // 准备批量上传数据
        Map<String, String> uploadRequests = new HashMap<>();    // ossPath -> content
        Map<String, Long> mailIdMap = new HashMap<>();           // ossPath -> mailId
        Map<Long, MailContent> mailContentMap = new HashMap<>(); // mailId -> MailContent
        Map<Long, String> mailContentCache = new HashMap<>();    // mailId -> 原始content（用于计算大小）

        int skippedCount = 0;

        for (MailContent mailContent : mailContents) {
            String content = mailContent.getContent();
            if (!mailContentOssService.shouldUseOss()) {
                skippedCount++;
                continue; // 未超阈值，跳过
            }

            MailAccountInfo account = accountMap.get(mailContent.getAccountId());
            if (account == null) {
                log.warn("邮件 {} 对应的账号 {} 不存在，跳过", mailContent.getMailId(), mailContent.getAccountId());
                continue; // 账号不存在，跳过
            }

            String ossPath = mailContentOssService.generateOssPath(
                    mailContent.getTenantId(),
                    mailContent.getOrgId(),
                    account.getAccountId(),
                    mailContent.getMailId()
            );

            uploadRequests.put(ossPath, content);
            mailIdMap.put(ossPath, mailContent.getMailId());
            mailContentMap.put(mailContent.getMailId(), mailContent);
            mailContentCache.put(mailContent.getMailId(), content);
        }

        if (skippedCount > 0) {
            log.debug("本批次跳过 {} 条正文未超阈值的邮件", skippedCount);
        }

        if (uploadRequests.isEmpty()) {
            return Map.of("total", mailContents.size(), "success", 0, "failed", 0);
        }

        // 批量上传到OSS
        Set<String> successPaths = mailContentOssService.batchUploadContent(uploadRequests, mailIdMap);

        // 批量更新数据库
        List<MailContent> updateList = new ArrayList<>();
        for (String ossPath : successPaths) {
            Long mailId = mailIdMap.get(ossPath);
            MailContent mc = mailContentMap.get(mailId);
            String originalContent = mailContentCache.get(mailId);

            mc.setStorageType(MailContentStorageTypeEnum.OSS);
            mc.setOssPath(ossPath);
            mc.setContent(null);  // 清空DB中的正文
            updateList.add(mc);
        }

        if (CollUtil.isNotEmpty(updateList)) {
            mailContentService.updateBatchById(updateList);
            log.debug("成功更新 {} 条邮件记录", updateList.size());
        }

        int failedCount = uploadRequests.size() - successPaths.size();
        return Map.of(
                "total", mailContents.size(),
                "success", successPaths.size(),
                "failed", failedCount
        );
    }

}
