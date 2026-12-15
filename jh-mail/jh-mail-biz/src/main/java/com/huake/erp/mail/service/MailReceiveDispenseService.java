package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.enums.MailMarkTypeEnum;
import com.huake.erp.mail.api.vo.MailMarkVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.dao.MailReceiveClueMapper;
import com.huake.erp.mail.dao.MailReceiveDispenseMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailContent;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReceiveDispense;
import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.enums.MailJiuFireBoxEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.mail.vo.receive.MailDispenseAccountVo;
import com.huake.erp.mail.vo.receive.MailDispenseRecordVo;
import com.huake.erp.mail.vo.receive.MailDispenseReqVo;
import com.huake.erp.mail.vo.receive.MailDispenseSearchVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.api.feign.RemoteSysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件收件分发信息 service
 *
 * @author xiaokang
 * @since 2024-03-31
 */
@Slf4j
@Service
public class MailReceiveDispenseService extends ServiceImpl<MailReceiveDispenseMapper, MailReceiveDispense> {

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailReceiveSeenRecordService receiveSeenRecordService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private MailCommonService mailCommonService;

    @Resource
    private MailPushMsgService mailPushMsgService;

    @Resource
    private MailReceiveClueMapper mailReceiveClueMapper;

    @Resource
    private MailContentService mailContentService;

    @Resource
    private RemoteSysRoleDataPermissionService roleDataPermissionService;


    /**
     * 邮件分发
     *
     * @param reqVo 分发入参
     * @return 删除是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> dispenseMail(MailDispenseReqVo reqVo) {
        Long sourceMailId = reqVo.getMailId();
        Integer dispenseType = reqVo.getDispenseType();
        Integer dispenseMode = reqVo.getDispenseMode();
        MailInfo receiveInfo = mailInfoService.getMailInfoByMailId(sourceMailId);
        if (Objects.isNull(receiveInfo)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_DISPENSE_ERROR);
        }

        // 校验 被分发的邮箱账号是否存在
        List<Long> accountIds = reqVo.getAccountIds();
        if (accountIds.contains(receiveInfo.getAccountId())) {
            return BaseResult.ofFail(MailErrorCode.MAIL_DISPENSE_OWNER_ERROR);
        }

        // 已分发的账号id集合
        Set<Long> existsAccountIds = getAccountIdsBySourceMailId(sourceMailId, dispenseType);
        Collection<Long> subtractAccountIds = CollUtil.subtract(accountIds, existsAccountIds);
        if (CollUtil.isEmpty(subtractAccountIds)) {
            return BaseResult.ofSuccess();
        }

        List<MailAccountVo> accountVos = mailAccountInfoService.getAccountByAccountIds(subtractAccountIds);
        if (CollUtil.isEmpty(accountVos)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_DISPENSE_ACCOUNT_ERROR);
        }

        // 分发ing
        List<MailReceiveDispense> mailReceiveDispenses = doDispense(dispenseType, dispenseMode, receiveInfo, subtractAccountIds, accountVos);
        // 被分发的邮件需要标记状态
        updateBeDispenseMail(sourceMailId, true, dispenseType);
        // 发送分发提醒消息
        pushDispenseMailsMsg(dispenseType, dispenseMode, receiveInfo, accountVos, mailReceiveDispenses);
        return BaseResult.ofSuccess();
    }


    /**
     * 更新被分发的邮件状态
     *
     * @param mailId         被分发的邮件id
     * @param isBeDispense   是否被分发
     * @param beDispenseType 类型 1-分发 2-归并
     */
    private void updateBeDispenseMail(Long mailId, Boolean isBeDispense, Integer beDispenseType) {
        // 如果是取消分发|归并 更新被分发|归并状态为空
        if (Boolean.FALSE.equals(isBeDispense)) {
            // 取消分发后 变更源邮件状态为待处理
            if (MailDispenseTypeEnum.DISPENSE.getKey().equals(beDispenseType)) {
                MailMarkVo markVo =
                        MailMarkVo.builder().mailVos(Lists.newArrayList(MailVo.builder().mailId(mailId).dispenseType(beDispenseType).build()))
                                .folderType(MailFolderBoxEnum.INBOX.getKey()).markType(MailMarkTypeEnum.DEAL.getKey()).markValue(false)
                                .build();
                mailCommonService.markMailAndDealStatus(markVo);
            }
            beDispenseType = null;
        }
        mailInfoService.getBaseMapper().updateBeDispenseMail(mailId, isBeDispense, beDispenseType);
    }


    /**
     * 分发邮件信息到指定账户。
     *
     * @param receiveInfo 邮件接收信息的模板，包含邮件的基本信息。
     * @param accountIds  需要接收该邮件的账户ID列表。
     */
    private List<MailReceiveDispense> doDispense(Integer dispenseType, Integer dispenseMode, MailInfo receiveInfo, Collection<Long> accountIds, List<MailAccountVo> accountVos) {
        Map<Long, MailAccountVo> accountVoMap = accountVos.stream().collect(Collectors.toMap(MailAccountVo::getAccountId, Function.identity()));
        Date date = new Date();
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        List<MailReceiveDispense> receiveDispenses = new ArrayList<>();
        for (Long accountId : accountIds) {
            //生成分发邮件
            MailReceiveDispense receiveDispense = new MailReceiveDispense();
            receiveDispense.setDispenseId(IdWorker.getId());
            receiveDispense.setDispenseAccountId(accountId);
            MailAccountVo accountVo = accountVoMap.get(accountId);
            receiveDispense.setSendDate(date);
            // 记录分发邮件时间
            receiveDispense.setCreateTime(date);
            receiveDispense.setUpdateTime(date);
            receiveDispense.setDispenseType(dispenseType);
            receiveDispense.setIsDeal(false);
            receiveDispense.setIsSeen(false);
            receiveDispense.setRedFlag(false);
            receiveDispense.setRemarks("");
            receiveDispense.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            receiveDispense.setSourceMailId(receiveInfo.getMailId());
            receiveDispense.setDispenseType(dispenseType);
            receiveDispense.setDispenseMode(dispenseMode);
            receiveDispense.setSourcePersonId(userInfo.getUserId());
            receiveDispense.setSourcePerson(userInfo.getRealName());
            if (dispenseMode == 2) {
                receiveDispense.setSourcePersonId(CommonConstants.SYSTEM_BY);
                receiveDispense.setSourcePerson("系统");
            }
            if (accountVo != null) {
                receiveDispense.setDispensePerson(accountVo.getChargeUserName());
            }
            receiveDispense.setOrgId(receiveInfo.getOrgId());
            receiveDispense.setFromAddress(receiveInfo.getFromAddress());
            receiveDispense.setReceiveAddress(receiveInfo.getReceiveAddress());
            receiveDispenses.add(receiveDispense);
        }
        if (CollUtil.isNotEmpty(receiveDispenses)) {
            baseMapper.insertBatchSomeColumn(receiveDispenses);
        }
        return receiveDispenses;
    }

    private void pushDispenseMailsMsg(Integer dispenseType, Integer dispenseMode, MailInfo receiveInfo, List<MailAccountVo> accountVos, List<MailReceiveDispense> mailReceiveDispenses) {
        // 发送消息提醒
        SecurityUserInfo user = SecurityUtil.getUser();
        String operation = user.getRealName();
        if (dispenseMode == 2) {
            operation = "系统自动";
        }
        mailPushMsgService.pushDispenseMailsMsg(dispenseType, receiveInfo, operation, accountVos, mailReceiveDispenses);
    }


    /**
     * 校验是否包含主动归并|分发邮件
     *
     * @param dispenseMails 邮件列表
     */
    public void validateDispenseMail(List<MailInfo> dispenseMails) {
        if (CollUtil.isNotEmpty(dispenseMails)) {
            long count = dispenseMails.stream().filter(mailReceiveInfo -> Boolean.TRUE.equals(mailReceiveInfo.getIsBeDispense())).count();
            if (count > 0) {
                throw new ServiceException(MailErrorCode.E60514);
            }
            count = dispenseMails.stream().filter(mailReceiveInfo -> Boolean.TRUE.equals(mailReceiveInfo.getIsDispense())
                    && !MailDispenseTypeEnum.CLUE.getKey().equals(mailReceiveInfo.getDispenseType())).count();
            if (count > 0) {
                throw new ServiceException(MailErrorCode.E60516);
            }
        }
    }


    /**
     * 取消分发 由分发人发起
     *
     * @param sourceMailId 邮件id
     * @param dispenseType 类型 1-分发 2-归并
     * @return #{@link BaseResult}
     */
    public BaseResult<Boolean> undoDispenseMail(Long sourceMailId, Integer dispenseType) {
        // 查询校验收件箱邮件是否存在
        MailInfo mailInfo = mailInfoService.getReceiveDetailByMailId(sourceMailId);
        // 判断邮件来源是否分发
        if (Boolean.FALSE.equals(mailInfo.getIsBeDispense())) {
            return BaseResult.ofFail(MailErrorCode.UNDO_MAIL_DISPENSE_ERROR);
        }
        List<MailReceiveDispense> dispenseMails = getBySourceMailIdsAndDispenseType(Lists.newArrayList(sourceMailId), dispenseType);
        if (CollUtil.isNotEmpty(dispenseMails)) {
            // 物理删除
            physicsDelMailsByDispenseIds(dispenseMails.stream().map(MailReceiveDispense::getDispenseId).collect(Collectors.toList()));
            // 给被分发人发送取消分发消息
            pushUndoDispenseMailsMsg(mailInfo, dispenseMails);
        }
        // 撤销分发后 修改分发邮件状态
        updateBeDispenseMail(mailInfo.getMailId(), Boolean.FALSE, dispenseType);
        return BaseResult.ofSuccess();
    }

    private void pushUndoDispenseMailsMsg(MailInfo receiveInfo, List<MailReceiveDispense> mailReceiveDispenses) {
        // 发送消息提醒
        SecurityUserInfo user = SecurityUtil.getUser();
        String operation = user.getRealName();
        List<Long> accountIds = mailReceiveDispenses.stream().map(MailReceiveDispense::getDispenseAccountId).collect(Collectors.toList());
        List<MailAccountVo> accountVos = mailAccountInfoService.getAccountByAccountIds(accountIds);
        mailPushMsgService.pushUndoDispenseMailsMsg(receiveInfo, operation, accountVos);
    }


    /**
     * 物理删除邮件分发
     *
     * @param dispenseIds 分发邮件ids
     */
    public void physicsDelMailsByDispenseIds(List<Long> dispenseIds) {
        if (CollUtil.isEmpty(dispenseIds)) {
            return;
        }
        // 删除分发邮件
        deleteByDispenseIds(dispenseIds);
        // 删除已读记录
        receiveSeenRecordService.delSeenRecord(new HashSet<>(dispenseIds));
    }


    /**
     * 根据分发邮件ID删除相应的邮件接收分配记录。
     *
     * @param dispenseIds 分发邮件ID，如果为null则不执行删除操作。
     */
    private void deleteByDispenseIds(List<Long> dispenseIds) {
        if (CollUtil.isEmpty(dispenseIds)) {
            return;
        }
        baseMapper.physicsMailsByDispenseIds(dispenseIds);
    }


    /**
     * 根据邮件ID获取邮件派发详情
     *
     * @param dispenseId 邮件的唯一标识符
     * @return MailReceiveDispense 邮件派发的详细信息对象
     */
    public MailReceiveDispense getMailByDispenseId(Long dispenseId) {
        List<MailReceiveDispense> receiveDispenses = getMailByDispenseIds(Lists.newArrayList(dispenseId));
        if (CollUtil.isNotEmpty(receiveDispenses)) {
            return receiveDispenses.get(0);
        }
        return null;
    }


    /**
     * 根据邮件ID获取邮件派发详情
     *
     * @param dispenseIds 邮件的唯一标识符
     * @return MailReceiveDispense 邮件派发的详细信息对象
     */
    public List<MailReceiveDispense> getMailByDispenseIds(List<Long> dispenseIds) {
        if (CollUtil.isEmpty(dispenseIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getMailByDispenseIds(dispenseIds);
    }


    /**
     * 根据源邮件ID查询分发邮件id
     *
     * @param sourceMailId 源邮件ID
     * @param dispenseType 类型 1-分发 2-归并
     * @return 分发邮件id
     */
    public Set<Long> getAccountIdsBySourceMailId(Long sourceMailId, Integer dispenseType) {
        List<MailReceiveDispense> mailReceiveDispenses = getBySourceMailIdsAndDispenseType(Lists.newArrayList(sourceMailId), dispenseType);
        if (CollUtil.isEmpty(mailReceiveDispenses)) {
            return new HashSet<>();
        }
        return mailReceiveDispenses.stream().filter(v -> NormalDeleteEnum.NORMAL.getKey().equals(v.getDeleteFlag()))
                .map(MailReceiveDispense::getDispenseAccountId).collect(Collectors.toSet());
    }

    public List<MailReceiveDispense> getBySourceMailIdsAndDispenseType(Collection<Long> sourceMailIds, Integer dispenseType) {
        return baseMapper.getMailsBySourceMailIds(sourceMailIds, dispenseType);
    }


    /**
     * 通过分发邮件ID查询被分发邮件ids
     *
     * @param sourceMailIds 分发邮件IDs
     * @return 被分发邮件ids
     */
    public List<Long> getDispenseIdsBySourceMailIds(Collection<Long> sourceMailIds) {
        if (CollUtil.isEmpty(sourceMailIds)) {
            return Lists.newArrayList();
        }
        List<MailReceiveDispense> mailReceiveDispenses = getBySourceMailIdsAndDispenseType(sourceMailIds, null);
        if (CollUtil.isEmpty(mailReceiveDispenses)) {
            return Lists.newArrayList();
        }
        return mailReceiveDispenses.stream().map(MailReceiveDispense::getDispenseId).toList();
    }

    /**
     * 查询邮件分发记录
     *
     * @param sourceMailId 被分发邮件ID
     * @param dispenseType 类型 1-分发 2-归并
     * @return 分发的邮件ID集合
     */
    public List<MailDispenseAccountVo> getDispenseRecord(Long sourceMailId, Integer dispenseType) {
        return baseMapper.getDispenseRecord(sourceMailId, dispenseType);
    }

    /**
     * 分发记录查询
     *
     * @param searchVo 查询条件
     * @return 分发记录
     */
    public Page<MailDispenseRecordVo> getAuthDispenseRecord(MailDispenseSearchVo searchVo) {
        Page<MailDispenseRecordVo> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        // 查询我的授权范围用户ID
        BaseResult<Set<Long>> baseResult = roleDataPermissionService.getCurrentUserAuthScopeUserIds();
        if (!baseResult.isSuccess()) {
            log.error("getAuthDispenseRecord error, baseResult = {}", baseResult);
            return page;
        }
        Set<Long> userIds = baseResult.getData();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 查询我的授权范围内所有分管人邮箱账号
        List<MailAccountInfo> mailAccountInfos = mailAccountInfoService.getAuthAccount(userIds, user.getOrgId());
        if (CollUtil.isEmpty(mailAccountInfos)) {
            return page;
        }
        if (ObjectUtil.isNotNull(searchVo.getStartTime())) {
            searchVo.setStartTime(DateUtil.beginOfDay(searchVo.getStartTime()));
        }
        if (ObjectUtil.isNotNull(searchVo.getEndTime())) {
            searchVo.setEndTime(DateUtil.endOfDay(searchVo.getEndTime()));
        }
        if (CollUtil.isNotEmpty(userIds)) {
            // 查询谁分发出去的邮件
            searchVo.setSourcePersonIds(userIds);
        }
        List<MailAccountInfo> myAccountInfos = mailAccountInfoService.getMailAccountByUserId(user.getUserId());
        // 查询分发给哪些账号的
        List<Long> accountIds = mailAccountInfos.stream().map(MailAccountInfo::getAccountId).toList();
        searchVo.setAccountIds(accountIds);
        searchVo.setCurrentUserId(user.getUserId());
        searchVo.setMyAccountIds(myAccountInfos.stream().map(MailAccountInfo::getAccountId).toList());
        return baseMapper.getAuthDispenseRecord(page, searchVo);
    }


    /**
     * 根据邮件地址和分管人获取要删除的线索邮件ID列表
     *
     * @param emails  邮件地址
     * @param userIds 用户IDs
     * @return 线索邮件ID列表
     */
    public List<Long> getClueMailIdsByEmailsAndUserIds(Set<String> emails, Set<Long> userIds) {
        log.info("getClueMailIdsByEmailsAndUserIds emails = {} userIds = {}", emails, userIds);
        return mailReceiveClueMapper.getClueMailIdsByEmailsAndUserIds(emails, userIds);
    }

    /**
     * 根据邮件地址和分管人删除线索邮件
     *
     * @param emails  邮件地址
     * @param userIds 用户IDs
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteClueMailsByEmailsAndUserIds(Set<String> emails, Set<Long> userIds) {
        log.info("deleteClueMailsByEmailsAndUserIds emails = {} userIds = {}", emails, userIds);
        if (CollUtil.isEmpty(emails) || CollUtil.isEmpty(userIds)) {
            return;
        }
        // 获取要删除的线索邮件ID列表
        List<Long> clueMailIds = getClueMailIdsByEmailsAndUserIds(emails, userIds);
        // 物理删除线索邮件
        if (CollUtil.isNotEmpty(clueMailIds)) {
            mailReceiveClueMapper.physicsDeleteByMailIds(clueMailIds);
        }
    }

    /**
     * 查询分发邮件详情
     *
     * @param mailId 邮件id
     * @return 邮件详情
     */
    public MailDetailVo getReceiveDetailByMail(Long mailId) {
        MailDetailVo detailVo = new MailDetailVo();
        MailReceiveDispense receiveDispense = getMailByDispenseId(mailId);
        if (Objects.isNull(receiveDispense)) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        detailVo.setMailReceiveDispense(receiveDispense);
        Long sourceMailId = receiveDispense.getSourceMailId();
        // 如果是分发|归并|线索邮件 查询源邮件内容
        MailContent mailContent = mailContentService.getMailContentByMaiId(sourceMailId);
        if (Objects.nonNull(mailContent)) {
            detailVo.setContent(mailContent.getContent());
        }
        MailDetailVo sourceMail = mailInfoService.getReceiveDetailByMailId(sourceMailId);
        if (Objects.nonNull(sourceMail)) {
            detailVo.setSubject(sourceMail.getSubject());
            // 分发邮件继承源邮件抄送人，确保详情完整展示
            detailVo.setCcAddress(sourceMail.getCcAddress());
        }
        detailVo.setDispenseType(MailDispenseTypeEnum.DISPENSE.getKey());
        detailVo.setIsDispense(true);
        detailVo.setMailId(receiveDispense.getDispenseId());
        detailVo.setSourceMailId(receiveDispense.getSourceMailId());
        detailVo.setSeenTime(receiveDispense.getSeenTime());
        detailVo.setIsSeen(receiveDispense.getIsSeen());
        detailVo.setAccountId(receiveDispense.getDispenseAccountId());
        detailVo.setOrgId(receiveDispense.getOrgId());
        detailVo.setTenantId(receiveDispense.getTenantId());
        detailVo.setRemarks(receiveDispense.getRemarks());
        detailVo.setIsDeal(receiveDispense.getIsDeal());
        // 展示时间优先取源邮件有效时间(收件为实际接收时间)，与列表排序口径一致；源邮件缺失时回退分发时间
        detailVo.setSendDate(Objects.nonNull(sourceMail) && Objects.nonNull(sourceMail.getSendDate())
                ? sourceMail.getSendDate() : receiveDispense.getSendDate());
        detailVo.setRedFlag(receiveDispense.getRedFlag());
        detailVo.setReceiveAddress(receiveDispense.getReceiveAddress());
        detailVo.setFromAddress(receiveDispense.getFromAddress());
        detailVo.setCreateBy(receiveDispense.getCreateBy());
        detailVo.setCreateTime(receiveDispense.getCreateTime());
        detailVo.setUpdateBy(receiveDispense.getUpdateBy());
        detailVo.setUpdateTime(receiveDispense.getUpdateTime());
        detailVo.setCreateName(receiveDispense.getCreateName());
        detailVo.setHasAttachment(sourceMail.getHasAttachment());
        return detailVo;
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
                LambdaUpdateWrapper<MailReceiveDispense> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                lambdaUpdateWrapper.in(MailReceiveDispense::getDispenseId, needSeenTimeIds);
                lambdaUpdateWrapper.set(MailReceiveDispense::getIsSeen, markValue);
                lambdaUpdateWrapper.set(MailReceiveDispense::getSeenTime, new Date());
                update(lambdaUpdateWrapper);
            }
        }
        // 保存不需要记录已读时间的
        Collection<Long> subtract = CollUtil.subtract(mailIds, needSeenTimeIds);
        if (CollUtil.isNotEmpty(subtract)) {
            LambdaUpdateWrapper<MailReceiveDispense> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
            lambdaUpdateWrapper.in(MailReceiveDispense::getDispenseId, subtract);
            lambdaUpdateWrapper.set(MailReceiveDispense::getIsSeen, markValue);
            update(lambdaUpdateWrapper);
        }
    }

    /**
     * 根据分发记录ID查询邮件信息
     *
     * @param dispenseIds 分发邮件ID列表(dispenseId)
     * @return 包含dispenseId和fromAddress的分发邮件信息列表
     * @author 杨海生
     * @since 2025-8-4
     */
    public List<MailInfo> query4MailsByDispenseIds(List<Long> dispenseIds) {
        if (CollUtil.isEmpty(dispenseIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.query4MailsByDispenseIds(dispenseIds);
    }

    public List<MailInfo> convertToMailReceiveInfo(List<MailReceiveDispense> mailReceiveDispenses) {
        if (CollUtil.isEmpty(mailReceiveDispenses)) {
            return Lists.newArrayList();
        }
        return mailReceiveDispenses.stream().map(m -> {
            MailInfo mailInfo = new MailInfo();
            mailInfo.setMailId(m.getDispenseId());
            mailInfo.setAccountId(m.getDispenseAccountId());
            mailInfo.setDispenseType(MailDispenseTypeEnum.DISPENSE.getKey());
            mailInfo.setIsSeen(m.getIsSeen());
            mailInfo.setSeenTime(m.getSeenTime());
            return mailInfo;
        }).toList();
    }

    /**
     * 批量标记分发邮件发送信息
     *
     * @param mailIds   邮件
     * @param markValue 标记值
     */
    @SafeVarargs
    public final void flagMailInfo(List<Long> mailIds, Boolean markValue, SFunction<MailReceiveDispense, Boolean>... fieldNames) {
        LambdaUpdateWrapper<MailReceiveDispense> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.in(MailReceiveDispense::getDispenseId, mailIds);
        for (SFunction<MailReceiveDispense, Boolean> fieldName : fieldNames) {
            lambdaUpdateWrapper.set(fieldName, markValue);
        }
        lambdaUpdateWrapper.set(MailReceiveDispense::getUpdateBy, SecurityUtil.getUser().getUserId());
        lambdaUpdateWrapper.set(MailReceiveDispense::getUpdateTime, new Date());
        update(lambdaUpdateWrapper);
    }

    public long count(List<Long> mailIds) {
        LambdaQueryWrapper<MailReceiveDispense> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.in(MailReceiveDispense::getSourceMailId, mailIds);
        return baseMapper.selectCount(lambdaQueryWrapper);
    }

    public boolean readAllMails(Set<Long> accountIds, Integer inboxType) {
        LambdaUpdateWrapper<MailReceiveDispense> luw = new LambdaUpdateWrapper<>();
        luw.in(MailReceiveDispense::getDispenseAccountId, accountIds);
        luw.eq(MailReceiveDispense::getIsSeen, false);
        luw.set(MailReceiveDispense::getIsSeen, true);
        luw.set(MailReceiveDispense::getUpdateTime, new Date());
        if (MailJiuFireBoxEnum.UN_DEAL_INBOX.getKey().equals(inboxType)) {
            luw.eq(MailReceiveDispense::getIsDeal, false);
        }
        // 重要邮件
        if (MailJiuFireBoxEnum.IMPORTANT_INBOX.getKey().equals(inboxType)) {
            luw.eq(MailReceiveDispense::getRedFlag, true);
        }
        return update(luw);
    }


    /**
     * 查询管辖范围内的邮件分发记录的被分发人
     *
     * @return 被分发人
     */
    public List<DownListVo> getAuthDispensePerson(MailDispenseSearchVo searchVo) {
        BaseResult<Set<Long>> baseResult = roleDataPermissionService.getCurrentUserAuthScopeUserIds();
        if (!baseResult.isSuccess()) {
            return Lists.newArrayList();
        }
        Set<Long> userIds = baseResult.getData();
        if (CollUtil.isNotEmpty(userIds)) {
            searchVo.setSourcePersonIds(userIds);
        }
        // 获取当前用户权限范围内的邮箱账号
        SecurityUserInfo user = SecurityUtil.getUser();
        List<MailAccountInfo> mailAccountInfos = mailAccountInfoService.getAuthAccount(userIds, user.getOrgId());
        if (CollUtil.isEmpty(mailAccountInfos)) {
            return Lists.newArrayList();
        }
        List<Long> accountIds = mailAccountInfos.stream().map(MailAccountInfo::getAccountId).collect(Collectors.toList());
        searchVo.setAccountIds(accountIds);
        return baseMapper.getAuthDispensePerson(searchVo);
    }


    /**
     * 查询管辖范围内的邮件分发记录的分发人
     *
     * @return 被分发人
     */
    public List<DownListVo> getAuthSourcePerson(MailDispenseSearchVo searchVo) {
        BaseResult<Set<Long>> baseResult = roleDataPermissionService.getCurrentUserAuthScopeUserIds();
        if (!baseResult.isSuccess()) {
            return Lists.newArrayList();
        }
        // 获取当前用户权限范围内的邮箱账号
        SecurityUserInfo user = SecurityUtil.getUser();
        List<MailAccountInfo> mailAccountInfos = mailAccountInfoService.getAuthAccount(baseResult.getData(), user.getOrgId());
        if (CollUtil.isEmpty(mailAccountInfos)) {
            return Lists.newArrayList();
        }
        List<Long> accountIds = mailAccountInfos.stream().map(MailAccountInfo::getAccountId).collect(Collectors.toList());
        searchVo.setAccountIds(accountIds);
        return baseMapper.getAuthSourcePerson(searchVo);
    }

    /**
     * 增加邮件备注
     *
     * @param mailId  邮件id
     * @param remarks 备注信息
     * @return int
     */
    public BaseResult<Integer> addRemarks(Long mailId, String remarks) {
        baseMapper.update(null, new LambdaUpdateWrapper<MailReceiveDispense>().set(MailReceiveDispense::getRemarks, remarks).eq(MailReceiveDispense::getDispenseId, mailId));
        return BaseResult.ofSuccess();
    }

    /**
     * 删除邮件备注
     *
     * @param mailId 邮件id
     * @return int
     */
    public Integer delRemarks(Long mailId) {
        LambdaUpdateWrapper<MailReceiveDispense> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.eq(MailReceiveDispense::getDispenseId, mailId);
        lambdaUpdateWrapper.set(MailReceiveDispense::getRemarks, null);
        return baseMapper.update(null, lambdaUpdateWrapper);
    }

    /**
     * 查询被分发引用的邮件ID集合
     *
     * @param accountId 账号ID
     * @return 邮件ID集合
     */
    public List<Long> selectReferencedMailIds(Long accountId) {
        return baseMapper.selectReferencedMailIds(accountId);
    }

    /**
     * 根据账号ID物理删除分发记录
     *
     * @param accountId 账号ID
     */
    public void deleteByAccountId(Long accountId) {
        baseMapper.deleteByAccountId(accountId);
    }
}

