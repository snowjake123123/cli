package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.vo.mail.BusinessArchiveChargeUserVo;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.vo.MailFromArchivesVo;
import com.huake.erp.mail.dao.MailReceiveClueMapper;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReceiveClue;
import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.enums.MailJiuFireBoxEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.mail.vo.receive.MailMerger2ClueReqVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.api.message.SystemMessage;
import com.huake.erp.system.api.vo.ReceiveMailFollowedUpReqVo;
import lombok.extern.slf4j.Slf4j;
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
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 线索邮件 service
 *
 * @author xiaokang
 * @since 2024-03-31
 */
@Slf4j
@Service
public class MailReceiveClueService extends ServiceImpl<MailReceiveClueMapper, MailReceiveClue> {

    @Resource
    private MailReceiveClueMapper mailReceiveClueMapper;

    @Resource
    private MailCommonService mailCommonService;

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private OutboxService outboxService;

    @Resource
    private MailReceiveSeenRecordService receiveSeenRecordService;

    /**
     * 自动归并为线索邮件
     *
     * @param user      用户
     * @param mailInfos 线索邮件
     */
    @Transactional(rollbackFor = Exception.class)
    public List<MailReceiveClue> autoMerger2Clue(SecurityUserInfo user, Set<MailAllFieldVo> mailInfos) {
        List<MailReceiveClue> clueMails = new ArrayList<>();
        if (CollUtil.isEmpty(mailInfos)) {
            log.info("[mail-clue] 跳过自动归并：原始邮件为空");
            return clueMails;
        }
        log.info("[mail-clue] 开始自动归并 tenantId={} orgId={} userId={} sourceMailCount={}",
                user.getTenantId(), user.getOrgId(), user.getUserId(), mailInfos.size());
        List<MailAccountVo> mailAccountVos = mailAccountInfoService.getAllAccountByOrgId(user.getOrgId());
        if (CollUtil.isEmpty(mailAccountVos)) {
            log.warn("[mail-clue] 跳过自动归并：组织没有邮箱账号 orgId={} userId={}", user.getOrgId(), user.getUserId());
            return clueMails;
        }
        mailAccountVos = mailAccountVos.stream().filter(mailAccountVo -> mailAccountVo.getUserId() != null).collect(Collectors.toList());

        Map<Long, MailAccountVo> accountVoMap = mailAccountVos.stream()
                .collect(Collectors.toMap(MailAccountVo::getAccountId, Function.identity()));

        Map<Long, Long> accountUserIdMap = mailAccountVos.stream().collect(Collectors.toMap(MailAccountVo::getAccountId, MailAccountVo::getUserId));
        // 分管人邮箱账号分组
        Map<Long, List<MailAccountVo>> userAccountMap = mailAccountVos.stream().collect(Collectors.groupingBy(MailAccountVo::getUserId));
        log.info("[mail-clue] 归并账号准备完成 orgId={} accountWithUserCount={} accountUserCount={}", user.getOrgId(), accountVoMap.size(), userAccountMap.size());
        List<MailMerger2ClueReqVo> clueMailsReqList = new ArrayList<>();
        // 通过邮件地址查询对应的客户和分管人
        log.info("[mail-clue] 开始查询邮件地址对应档案 orgId={} sourceMailCount={}", user.getOrgId(), mailInfos.size());
        Map<String, MailFromArchivesVo> mailFromArchivesMap = mailCommonService.getMailFromArchivesMap4Clue(BeanUtil.copyToList(mailInfos, MailDetailVo.class));
        log.info("[mail-clue] 邮件地址档案查询返回 orgId={} addressResultCount={}", user.getOrgId(), mailFromArchivesMap.size());
        for (MailAllFieldVo receiveInfo : mailInfos) {
            log.info("当前邮件 {} {} 开始归并为线索邮件", receiveInfo.getMailId(), receiveInfo.getSubject());
            // 邮件所有地址
            Set<String> allAddress = receiveInfo.getAllAddress();
            // 当前邮件对应收件人的分管人
            Long accUserId = accountUserIdMap.get(receiveInfo.getAccountId());
            log.info("[mail-clue] 原始邮件归并上下文 orgId={} sourceMailId={} accountId={} accountUserId={} addressCount={}",
                    user.getOrgId(), receiveInfo.getMailId(), receiveInfo.getAccountId(), accUserId, CollUtil.size(allAddress));
            Set<Long> dispenseUserIds = new HashSet<>();
            for (String fromAddress : allAddress) {
                // 建档vo
                MailFromArchivesVo fromArchivesVo = BeanUtil.copyProperties(mailFromArchivesMap.get(fromAddress), MailFromArchivesVo.class);
                if (Objects.isNull(fromArchivesVo) || CollUtil.isEmpty(fromArchivesVo.getArchiveInfos())) {
                    log.warn("当前邮件 {} {} 没有客户档案", receiveInfo.getMailId(), receiveInfo.getSubject());
                    continue;
                }
                // 建档列表
                Set<MailArchiveInfo> finalArchiveInfos = Sets.newHashSet(BeanUtil.copyToList(fromArchivesVo.getArchiveInfos(), MailArchiveInfo.class));
                for (MailArchiveInfo mailArchiveInfo : finalArchiveInfos) {
                    log.info("[mail-clue] 匹配到档案 sourceMailId={} archivesId={} sourceBillType={} recycleType={} chargeUserCount={}",
                            receiveInfo.getMailId(), mailArchiveInfo.getArchivesId(), mailArchiveInfo.getSourceBillType(),
                            mailArchiveInfo.getRecycleType(), CollUtil.size(mailArchiveInfo.getChargeUserVos()));
                    // 如果匹配到的档案类型为客户且客户档案在回收站，忽略关联线索邮件 2025-12-15  新增 by xiaokang
                    if (BizSourceBillTypeEnum.CUSTOMER.getValue().equals(mailArchiveInfo.getSourceBillType())
                            && !RecycleTypeEnum.NORMAL.getType().equals(mailArchiveInfo.getRecycleType())) {
                        log.info("当前客户档案 id: {} name: {} 在回收站，忽略关联线索邮件 原邮件Id ：{} 原邮件主题：{}", mailArchiveInfo.getArchivesName(), mailArchiveInfo.getArchivesId(),
                                receiveInfo.getMailId(), receiveInfo.getSubject());
                        continue;
                    }
                    dispenseUserIds.addAll(judgeNeedAutoClue(accUserId, mailArchiveInfo, userAccountMap, allAddress));
                }
            }
            if (CollUtil.isEmpty(dispenseUserIds)) {
                log.warn("当前邮件 {} {} 没有需要归并为线索的分管人", receiveInfo.getMailId(), receiveInfo.getSubject());
                continue;
            }
            log.info("当前邮件 {} {} 归并为线索的分管人 {}", receiveInfo.getMailId(), receiveInfo.getSubject(), dispenseUserIds);
            MailMerger2ClueReqVo reqVo = new MailMerger2ClueReqVo();
            reqVo.setDispenseAccountUserIds(dispenseUserIds);
            reqVo.setMailInfo(receiveInfo);
            clueMailsReqList.add(reqVo);
        }
        // 自动归并为线索
        log.info("[mail-clue] 归并候选筛选完成 orgId={} sourceMailCount={} candidateMailCount={}", user.getOrgId(), mailInfos.size(), clueMailsReqList.size());
        return dealClueMail(clueMailsReqList, accountVoMap, user);
    }

    /**
     * 判断哪些邮件需要归并为线索
     *
     * @param accUserId       当前邮件所属账号的分管人ID
     * @param mailArchiveInfo 档案信息
     * @param userAccountMap  用户ID -> 邮箱账号列表
     * @param allAddress      当前邮件涉及的所有地址
     * @return 需要归并成线索的分管人ID集合
     */
    private Set<Long> judgeNeedAutoClue(Long accUserId, MailArchiveInfo mailArchiveInfo, Map<Long, List<MailAccountVo>> userAccountMap, Set<String> allAddress) {
        // 1. 获取档案中的分管人
        List<BusinessArchiveChargeUserVo> chargeUserVos = mailArchiveInfo.getChargeUserVos();
        // 2. 空值校验：分管人或邮箱账号为空时直接返回空集合
        if (CollUtil.isEmpty(chargeUserVos) || CollUtil.isEmpty(userAccountMap) || !BizSourceBillTypeEnum.CUSTOMER.getValue().equals(mailArchiveInfo.getSourceBillType())) {
            log.info("[mail-clue] 跳过档案分管人筛选 archivesId={} sourceBillType={} chargeUserCount={} accountUserCount={} accountUserId={}",
                    mailArchiveInfo.getArchivesId(), mailArchiveInfo.getSourceBillType(), CollUtil.size(chargeUserVos), CollUtil.size(userAccountMap), accUserId);
            return new HashSet<>();
        }
        Set<Long> clueUserIds = new HashSet<>();
        for (BusinessArchiveChargeUserVo chargeUserVo : chargeUserVos) {
            Long chargeUserId = chargeUserVo.getChargeUserId();
            // 排除当前邮件的账号用户
            if (Objects.equals(chargeUserId, accUserId)) {
                log.info("[mail-clue] 排除分管人：已是原始邮件账号用户 archivesId={} chargeUserId={} accountUserId={}", mailArchiveInfo.getArchivesId(), chargeUserId, accUserId);
                continue;
            }
            // 该分管人所有账号
            List<MailAccountVo> accountVos = userAccountMap.getOrDefault(chargeUserId, new ArrayList<>());
            // 判断是否有任意一个邮箱出现在当前邮件地址中
            boolean involved = accountVos.stream().anyMatch(acc -> allAddress.contains(MailIdUtil.normalizeEmail(acc.getAccountNo())));
            log.info("[mail-clue] 分管人参与邮件判断 archivesId={} accountUserId={} chargeUserId={} accountCount={} involved={}",
                    mailArchiveInfo.getArchivesId(), accUserId, chargeUserId, accountVos.size(), involved);
            // 如果一个都没出现，则说明他没有参与，需要归并一次
            if (!involved) {
                clueUserIds.add(chargeUserId);
            }
        }
        return clueUserIds;
    }


    /**
     * 自动归并为线索邮件
     *
     * @param merger2ClueReqVos 分发入参
     * @param accountVoMap    邮箱账号map
     * @param user              当前用户
     * @return 线索邮件列表
     */
    @Transactional(rollbackFor = Exception.class)
    public List<MailReceiveClue> dealClueMail(List<MailMerger2ClueReqVo> merger2ClueReqVos,
                                              Map<Long, MailAccountVo> accountVoMap,
                                              SecurityUserInfo user) {
        List<MailReceiveClue> clueReceiveInfos = Lists.newArrayList();
        if (CollUtil.isEmpty(merger2ClueReqVos)) {
            log.warn("当前没有需要归并为线索的邮件");
            return clueReceiveInfos;
        }
        log.info("[mail-clue] 开始创建线索记录 tenantId={} orgId={} userId={} candidateMailCount={} availableAccountCount={}",
                user.getTenantId(), user.getOrgId(), user.getUserId(), merger2ClueReqVos.size(), CollUtil.size(accountVoMap));
        Set<Long> userIds = Sets.newHashSet();
        Map<Long, MailInfo> clueSourceEmails = new HashMap<>();
        for (MailMerger2ClueReqVo reqVo : merger2ClueReqVos) {
            // 原始邮件信息
            MailInfo sourceMail = reqVo.getMailInfo();
            // 为每个分管人创建线索邮件记录
            for (Long accountId : reqVo.getDispenseAccountUserIds()) {
                // 判断是否存在邮箱账号（虚拟邮箱的accountId=userId）
                if (!accountVoMap.containsKey(accountId)) {
                    log.warn("[mail-clue] 用户缺少虚拟邮箱账号，跳过创建线索邮件 orgId={} sourceMailId={} targetUserId={}", user.getOrgId(), sourceMail.getMailId(), accountId);
                    continue;
                }
                Long ownerUserId = accountVoMap.get(accountId).getUserId();
                if (ownerUserId == null) {
                    log.warn("线索邮件账号 {} 缺少收件归属用户，跳过待跟进事件", accountId);
                    continue;
                }
                userIds.add(ownerUserId);
                // 检查是否已存在相同的线索邮件
                if (isClueMailExists(sourceMail.getMailId(), accountId)) {
                    log.info("[mail-clue] 跳过创建线索：记录已存在 orgId={} sourceMailId={} targetAccountId={}", user.getOrgId(), sourceMail.getMailId(), accountId);
                    continue;
                }
                // 创建线索邮件记录
                MailReceiveClue clueReceiveInfo = buildClueMail(sourceMail, accountId, accountVoMap, user);
                log.info("[mail-clue] 线索记录构建完成 orgId={} sourceMailId={} clueMailId={} targetAccountId={}",
                        user.getOrgId(), sourceMail.getMailId(), clueReceiveInfo.getMailId(), clueReceiveInfo.getAccountId());
                clueSourceEmails.put(clueReceiveInfo.getMailId(), sourceMail);
                clueReceiveInfos.add(clueReceiveInfo);
            }
        }

        // 批量保存线索邮件记录
        if (CollUtil.isNotEmpty(clueReceiveInfos)) {
            log.info("[mail-clue] 开始批量写入线索记录 orgId={} clueMailCount={}", user.getOrgId(), clueReceiveInfos.size());
            mailReceiveClueMapper.saveMailReceiveClues(clueReceiveInfos);
            log.info("[mail-clue] 批量写入线索记录返回，等待事务提交 orgId={} clueMailCount={}", user.getOrgId(), clueReceiveInfos.size());

            // 处理线索邮件 将客户对应的当前账号进入到待跟进处理
            List<MailFollowedVo> mailFollowedVos = clueReceiveInfos.stream().filter(c -> StrUtil.isNotEmpty(c.getFromAddress()))
                    .map(m -> {
                        MailFollowedVo mailFollowedVo = new MailFollowedVo();
                        mailFollowedVo.setMailId(m.getMailId());
                        mailFollowedVo.setMail(m.getFromAddress());
                        mailFollowedVo.setSubject(clueSourceEmails.get(m.getMailId()).getSubject());
                        mailFollowedVo.setMailFrom(clueSourceEmails.get(m.getMailId()).getFromAddress());
                        mailFollowedVo.setMailTo(clueSourceEmails.get(m.getMailId()).getReceiveAddress());
                        mailFollowedVo.setType(MailFolderBoxEnum.INBOX.getKey());
                        mailFollowedVo.setDispenseType(MailDispenseTypeEnum.CLUE.getKey());
                        mailFollowedVo.setReceivedDate(clueSourceEmails.get(m.getMailId()).getReceivedDate());
                        mailFollowedVo.setOwnerUserId(accountVoMap.get(m.getAccountId()).getUserId());
                        return mailFollowedVo;
                    }).collect(Collectors.toList());

            ReceiveMailFollowedUpReqVo receiveMailFollowedUpReqVo = ReceiveMailFollowedUpReqVo.builder()
                    .orgId(user.getOrgId())
                    .tenantId(user.getTenantId())
                    .userIds(Lists.newArrayList(userIds))
                    .mailFollowedVos(mailFollowedVos)
                    .isRelationCrm(false)
                    .build();

            if (!outboxService.sendMessage(receiveMailFollowedUpReqVo,
                    SystemMessage.handlerReceiveMailCrmContactTime()).isSuccess()) {
                throw new MailFollowupOutboxException("保存线索收信待跟进事件失败");
            }
            log.info("[mail-clue] 线索跟进消息写入outbox返回 orgId={} clueMailCount={} followedMailCount={} targetUserIds={}",
                    user.getOrgId(), clueReceiveInfos.size(), mailFollowedVos.size(), userIds);

        }

        log.info("[mail-clue] 线索记录处理结束 orgId={} candidateMailCount={} clueMailCount={}", user.getOrgId(), merger2ClueReqVos.size(), clueReceiveInfos.size());
        return clueReceiveInfos;
    }


    /**
     * 构建线索邮件记录
     *
     * @param sourceMail   原始邮件
     * @param accountId    邮件账户ID
     * @param accountVoMap 邮件账户map
     * @param user         当前用户
     * @return 线索邮件记录
     */
    private MailReceiveClue buildClueMail(MailInfo sourceMail, Long accountId, Map<Long, MailAccountVo> accountVoMap, SecurityUserInfo user) {
        Date now = new Date();

        MailReceiveClue clueRecord = MailReceiveClue.builder()
                .mailId(IdWorker.getId())
                .sourceMailId(sourceMail.getMailId())
                .accountId(accountVoMap.get(accountId).getAccountId())
                .fromAddress(sourceMail.getFromAddress())
                .sendDate(sourceMail.getSendDate())
                .isSeen(false)
                .isDeal(false)
                .isReplay(false)
                .dispensePerson(accountVoMap.get(accountId).getChargeUserName())
                .redFlag(sourceMail.getRedFlag())
                .remarks("")
                .orgId(user.getOrgId())
                .build();

        // 设置BaseModel中的字段
        clueRecord.setCreateBy(CommonConstants.SYSTEM_BY);
        clueRecord.setCreateTime(now);
        clueRecord.setUpdateBy(CommonConstants.SYSTEM_BY);
        clueRecord.setUpdateTime(now);
        clueRecord.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        clueRecord.setTenantId(user.getTenantId());

        return clueRecord;
    }

    /**
     * 检查线索邮件是否已存在
     *
     * @param sourceMailId 原始邮件ID
     * @param accountId    账号ID
     * @return 是否存在
     */
    private boolean isClueMailExists(Long sourceMailId, Long accountId) {
        LambdaQueryWrapper<MailReceiveClue> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(MailReceiveClue::getSourceMailId, sourceMailId)
                .eq(MailReceiveClue::getAccountId, accountId);
        return mailReceiveClueMapper.selectCount(queryWrapper) > 0;
    }

    /**
     * 查询用户所有的线索未读数
     *
     * @param userId 邮箱账户ids
     * @return 线索未读数
     */
    public Integer getUserClueMailUnReadNum(Long userId) {
        return mailReceiveClueMapper.getUserClueMailUnReadNum(userId);
    }

    /**
     * 根据账号ID物理删除线索邮件
     * @param accountId 账号ID
     */
    public void deleteByAccountId(Long accountId) {
        mailReceiveClueMapper.deleteByAccountId(accountId);
    }

    /**
     * 查询线索邮件详细信息
     *
     * @param mailId 邮件id
     * @return 邮件基本信息
     */
    public MailDetailVo getClueMailDetail(Long mailId) {
        MailReceiveClue mailReceiveClue = mailReceiveClueMapper.selectById(mailId);
        if (null == mailReceiveClue) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }

        // 获取原始邮件的详细信息
        MailDetailVo sourceDetailVo = mailInfoService.getReceiveDetailByMailId(mailReceiveClue.getSourceMailId());

        // 创建线索邮件的详情VO，基于原始邮件但使用线索邮件的ID和特定字段
        MailDetailVo clueDetailVo = new MailDetailVo();
        BeanUtil.copyProperties(sourceDetailVo, clueDetailVo);

        // 覆盖线索邮件特有的字段
        clueDetailVo.setMailId(mailReceiveClue.getMailId());
        clueDetailVo.setSourceMailId(mailReceiveClue.getSourceMailId());
        clueDetailVo.setAccountId(mailReceiveClue.getAccountId());
        clueDetailVo.setFromAddress(mailReceiveClue.getFromAddress());
        clueDetailVo.setSendDate(mailReceiveClue.getSendDate());
        clueDetailVo.setIsSeen(mailReceiveClue.getIsSeen());
        clueDetailVo.setIsDeal(mailReceiveClue.getIsDeal());
        clueDetailVo.setRedFlag(mailReceiveClue.getRedFlag());
        clueDetailVo.setIsReplay(mailReceiveClue.getIsReplay());
        clueDetailVo.setRemarks(mailReceiveClue.getRemarks());
        clueDetailVo.setOrgId(mailReceiveClue.getOrgId());
        clueDetailVo.setCreateBy(mailReceiveClue.getCreateBy());
        clueDetailVo.setCreateTime(mailReceiveClue.getCreateTime());
        clueDetailVo.setUpdateBy(mailReceiveClue.getUpdateBy());
        clueDetailVo.setUpdateTime(mailReceiveClue.getUpdateTime());
        clueDetailVo.setBeDispenseType(0);
        clueDetailVo.setIsBeDispense(false);

        // 标记这是一个线索邮件
        clueDetailVo.setIsDispense(true);
        clueDetailVo.setDispenseType(MailDispenseTypeEnum.CLUE.getKey());

        clueDetailVo.setReplyTo();
        return clueDetailVo;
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
                LambdaUpdateWrapper<MailReceiveClue> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                lambdaUpdateWrapper.in(MailReceiveClue::getMailId, needSeenTimeIds);
                lambdaUpdateWrapper.set(MailReceiveClue::getIsSeen, markValue);
                lambdaUpdateWrapper.set(MailReceiveClue::getSeenTime, new Date());
                update(lambdaUpdateWrapper);
            }
        }
        // 保存不需要记录已读时间的
        Collection<Long> subtract = CollUtil.subtract(mailIds, needSeenTimeIds);
        if (CollUtil.isNotEmpty(subtract)) {
            LambdaUpdateWrapper<MailReceiveClue> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
            lambdaUpdateWrapper.in(MailReceiveClue::getMailId, subtract);
            lambdaUpdateWrapper.set(MailReceiveClue::getIsSeen, markValue);
            update(lambdaUpdateWrapper);
        }
    }

    /**
     * 根据线索邮件ID查询发件人地址信息
     *
     * @param mailIds 线索邮件ID列表
     * @return 包含mailId和fromAddress的线索邮件信息列表
     * @author 杨海生
     * @since 2025-8-4
     */
    public List<MailInfo> query4MailsByClueMailIds(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.query4MailsByClueMailIds(mailIds);
    }

    public List<MailInfo> convertToMailReceiveInfo(List<MailReceiveClue> mailReceiveClues) {
        if (CollUtil.isEmpty(mailReceiveClues)) {
            return Lists.newArrayList();
        }
        return mailReceiveClues.stream().map(m -> {
            MailInfo mailInfo = new MailInfo();
            mailInfo.setMailId(m.getMailId());
            mailInfo.setAccountId(m.getAccountId());
            mailInfo.setIsSeen(m.getIsSeen());
            mailInfo.setSeenTime(m.getSeenTime());
            mailInfo.setDispenseType(MailDispenseTypeEnum.CLUE.getKey());
            return mailInfo;
        }).toList();
    }

    /**
     * 批量标记线索邮件
     *
     * @param mailIds   邮件
     * @param markValue 标记值
     */
    @SafeVarargs
    public final void flagMailInfo(List<Long> mailIds, Boolean markValue, SFunction<MailReceiveClue, Boolean>... fieldNames) {
        LambdaUpdateWrapper<MailReceiveClue> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.in(MailReceiveClue::getMailId, mailIds);
        for (SFunction<MailReceiveClue, Boolean> fieldName : fieldNames) {
            lambdaUpdateWrapper.set(fieldName, markValue);
        }
        lambdaUpdateWrapper.set(MailReceiveClue::getUpdateBy, SecurityUtil.getUser().getUserId());
        lambdaUpdateWrapper.set(MailReceiveClue::getUpdateTime, new Date());
        update(lambdaUpdateWrapper);
    }

    /**
     * 物理删除线索邮件
     *
     * @param mailIds 邮件ids
     */
    public void physicsDelMailsByMailIds(List<Long> mailIds) {
        log.info("physicsDelMailsByMailIds:{}", mailIds);
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        // 物理删除邮件信息
        getBaseMapper().physicsDeleteByMailIds(mailIds);
        // 删除已读记录
        receiveSeenRecordService.delSeenRecord(new HashSet<>(mailIds));
    }

    /**
     * 物理删除线索邮件-通过原始邮件ID删除
     *
     * @param sourceMailIds 邮件ids
     */
    public void physicsDelMailsBySourceMailIds(List<Long> sourceMailIds) {
        log.info("physicsDelMailsBySourceMailIds:{}", sourceMailIds);
        if (CollUtil.isEmpty(sourceMailIds)) {
            return;
        }
        List<MailReceiveClue> mailReceiveClues = queryBySourceMailIds(sourceMailIds);
        physicsDelMailsByMailIds(mailReceiveClues.stream().map(MailReceiveClue::getMailId).toList());
    }

    public List<MailReceiveClue> queryBySourceMailIds(List<Long> sourceMailIds) {
        if (CollUtil.isEmpty(sourceMailIds)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<MailReceiveClue> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(MailReceiveClue::getSourceMailId, sourceMailIds);
        return baseMapper.selectList(queryWrapper);
    }

    public boolean readAllMails(Set<Long> accountIds, Integer inboxType) {
        LambdaUpdateWrapper<MailReceiveClue> luw = new LambdaUpdateWrapper<>();
        luw.in(MailReceiveClue::getAccountId, accountIds);
        luw.eq(MailReceiveClue::getIsSeen, false);
        luw.set(MailReceiveClue::getIsSeen, true);
        luw.set(MailReceiveClue::getUpdateTime, new Date());
        if (MailJiuFireBoxEnum.UN_DEAL_INBOX.getKey().equals(inboxType)) {
            luw.eq(MailReceiveClue::getIsDeal, false);
        }
        // 重要邮件
        if (MailJiuFireBoxEnum.IMPORTANT_INBOX.getKey().equals(inboxType)) {
            luw.eq(MailReceiveClue::getRedFlag, true);
        }
        return update(luw);
    }


    /**
     * 增加邮件备注
     *
     * @param mailId  邮件id
     * @param remarks 备注信息
     * @return int
     */
    public BaseResult<Integer> addRemarks(Long mailId, String remarks) {
        baseMapper.update(null, new LambdaUpdateWrapper<MailReceiveClue>().set(MailReceiveClue::getRemarks, remarks).eq(MailReceiveClue::getMailId, mailId));
        return BaseResult.ofSuccess();
    }

    /**
     * 删除邮件备注
     *
     * @param mailId 邮件id
     * @return int
     */
    public Integer delRemarks(Long mailId) {
        log.info("delRemarks:{}", mailId);
        LambdaUpdateWrapper<MailReceiveClue> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.eq(MailReceiveClue::getMailId, mailId);
        lambdaUpdateWrapper.set(MailReceiveClue::getRemarks, null);
        return baseMapper.update(null, lambdaUpdateWrapper);
    }

    /**
     * 查询被线索引用的邮件ID集合
     * @param accountId 账号ID
     * @return 邮件ID集合
     */
    public List<Long> selectReferencedMailIds(Long accountId) {
        return baseMapper.selectReferencedMailIds(accountId);
    }
}

