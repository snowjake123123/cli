package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReceiveClue;
import com.huake.erp.mail.entity.MailReceiveDispense;
import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.api.enums.MailMarkTypeEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.api.vo.MailMarkVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件标记服务
 *
 * @author xiaokang
 * @since 2025-09-17
 */
@Slf4j
@Service
public class MailFlagService extends ServiceImpl<MailInfoMapper, MailInfo> {
    @Resource
    private MailAccountInfoService mailAccountInfoService;
    @Resource
    private MailInfoService mailInfoService;
    @Resource
    private MailReceiveSeenRecordService receiveSeenRecordService;
    @Resource
    private MailReceiveDispenseService mailReceiveDispenseService;
    @Resource
    private MailReceiveClueService mailReceiveClueService;
    @Resource
    private MailSingleShowMutationGuard singleShowMutationGuard;
    @Resource
    private MailFollowupEventService mailFollowupEventService;


    /**
     * 将邮件放入到回收站
     *
     * @param mails 邮件集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void recycle(List<MailVo> mails) {
        if (CollUtil.isEmpty(mails)) {
            return;
        }

        MailMarkVo markVo = new MailMarkVo();
        markVo.setMarkType(MailMarkTypeEnum.DEPRECATED_AND_RECYCLE.getKey());
        markVo.setMailVos(mails);
        markVo.setMarkValue(Boolean.TRUE);
        batchFlagMail(markVo);
    }

    /**
     * 批量标记 重要邮件、取消重要邮件、已读、未读、已处理、未处理
     *
     * @param markVo 标记VO
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchFlagMail(MailMarkVo markVo) {
        doBatchFlagMail(markVo);
        if (Boolean.TRUE.equals(markVo.getMarkValue()) && CollUtil.isNotEmpty(markVo.getMailVos())
                && List.of(MailMarkTypeEnum.RECYCLE.getKey(), MailMarkTypeEnum.DEPRECATED.getKey(),
                MailMarkTypeEnum.DEPRECATED_AND_RECYCLE.getKey()).contains(markVo.getMarkType())) {
            mailFollowupEventService.invalidated(markVo.getMailVos());
        }
    }

    /**
     * 完成原标记业务后再通知来源失效，失败时由外层事务一起回滚。
     */
    private void doBatchFlagMail(MailMarkVo markVo) {
        log.info("batchFlagMail param = {}", JSONObject.toJSONString(markVo));

        List<MailVo> mails = markVo.getMailVos();
        if (CollUtil.isEmpty(mails)) {
            log.warn("No mail items to process");
            return;
        }
        log.info("batchFlagMail mails = {}", mails.stream().map(MailVo::getMailId).toList());

        //校验是否存在空的DispenseType
        if (mails.stream().anyMatch(mail -> mail.getDispenseType() == null)) {
            log.error("Some mail items have null dispense type");
            throw new ServiceException(MailErrorCode.E60525);
        }

        // 校验标记类型是否合法
        Integer markType = markVo.getMarkType();
        Boolean markValue = markVo.getMarkValue();
        MailMarkTypeEnum typeEnum = MailMarkTypeEnum.parseValue(markType);

        // 单邮件优化：避免Stream分组操作
        if (mails.size() == 1) {
            MailVo singleMail = mails.get(0);
            Integer dispenseType = singleMail.getDispenseType();
            if (MailDispenseTypeEnum.ORIGIN.getKey().equals(dispenseType)) {
                handleOriginalMails(mails, typeEnum, markValue);
            } else if (MailDispenseTypeEnum.DISPENSE.getKey().equals(dispenseType)) {
                handleDispenseMails(mails, typeEnum, markValue);
            } else if (MailDispenseTypeEnum.CLUE.getKey().equals(dispenseType)) {
                handleClueMails(mails, typeEnum, markValue);
            }
            return;
        }

        // 多邮件处理：先统计邮件类型分布，避免无效分组和处理
        Set<Integer> existingTypes = mails.stream()
                .map(MailVo::getDispenseType)
                .collect(Collectors.toSet());

        // 如果只有一种类型，避免分组操作，直接处理
        if (existingTypes.size() == 1) {
            Integer singleType = existingTypes.iterator().next();
            if (MailDispenseTypeEnum.ORIGIN.getKey().equals(singleType)) {
                handleOriginalMails(mails, typeEnum, markValue);
            } else if (MailDispenseTypeEnum.DISPENSE.getKey().equals(singleType)) {
                handleDispenseMails(mails, typeEnum, markValue);
            } else if (MailDispenseTypeEnum.CLUE.getKey().equals(singleType)) {
                handleClueMails(mails, typeEnum, markValue);
            }
            return;
        }

        // 多种类型时才进行分组，只处理实际存在的类型
        Map<Integer, List<MailVo>> mailsByType = mails.stream()
                .collect(Collectors.groupingBy(MailVo::getDispenseType));

        // 按存在的类型有选择地处理，避免不必要的查找和判断
        for (Integer type : existingTypes) {
            List<MailVo> mailsOfType = mailsByType.get(type);
            if (MailDispenseTypeEnum.ORIGIN.getKey().equals(type)) {
                handleOriginalMails(mailsOfType, typeEnum, markValue);
            } else if (MailDispenseTypeEnum.DISPENSE.getKey().equals(type)) {
                handleDispenseMails(mailsOfType, typeEnum, markValue);
            } else if (MailDispenseTypeEnum.CLUE.getKey().equals(type)) {
                handleClueMails(mailsOfType, typeEnum, markValue);
            }
        }
    }

    /**
     * 处理原始邮件标记
     *
     * @param originalMails 原始邮件列表
     * @param typeEnum      标记类型
     * @param markValue     标记值
     */
    private void handleOriginalMails(List<MailVo> originalMails, MailMarkTypeEnum typeEnum, Boolean markValue) {
        List<Long> mailIds = originalMails.stream().map(MailVo::getMailId).collect(Collectors.toList());
        if (Boolean.TRUE.equals(markValue) && (MailMarkTypeEnum.RECYCLE.equals(typeEnum)
                || MailMarkTypeEnum.DEPRECATED.equals(typeEnum)
                || MailMarkTypeEnum.DEPRECATED_AND_RECYCLE.equals(typeEnum))) {
            singleShowMutationGuard.assertDestructiveMutationAllowed(mailIds);
        }
        List<MailInfo> mailInfos = mailInfoService.listByIds(mailIds);

        if (CollUtil.isEmpty(mailInfos)) {
            return;
        }

        switch (typeEnum) {
            case READ ->
                // 标记 已读|未读
                    flagRead(mailInfos, markValue);
            case DEAL ->
                // 标记 已处理|未处理
                    flagMailInfo(mailIds, markValue, MailInfo::getIsDeal);
            case RED ->
                // 标记重要邮件
                    flagMailInfo(mailIds, markValue, MailInfo::getRedFlag);
            case RECYCLE -> // 标记移动到回收箱 只有在已废弃时才可以移动到回收箱
                    flagMailInfo(mailIds, markValue, MailInfo::getIsRecycle);
            case DEPRECATED -> {
                // 判断是否含线索邮件
                List<MailInfo> clueMails = mailInfos.stream().filter(mailReceiveInfo -> Boolean.TRUE.equals(mailReceiveInfo.getIsDispense())
                                && MailDispenseTypeEnum.CLUE.getKey().equals(mailReceiveInfo.getDispenseType()))
                        .collect(Collectors.toList());
                if (CollUtil.isNotEmpty(clueMails)) {
                    // 删除线索邮件
                    mailReceiveClueService.physicsDelMailsByMailIds(mailIds);
                }
                List<MailInfo> dispenseMails = CollUtil.subtractToList(mailInfos, clueMails);
                if (CollUtil.isNotEmpty(dispenseMails)) {
                    List<Long> otherMailIds = dispenseMails.stream().map(MailInfo::getMailId).collect(Collectors.toList());
                    // 校验是否包含主动归并|分发邮件
                    mailReceiveDispenseService.validateDispenseMail(dispenseMails);
                    // 标记弃用邮件
                    flagMailInfo(otherMailIds, markValue, MailInfo::getIsDeprecated);
                    // 标记删除源邮件的线索邮件
                    mailReceiveClueService.physicsDelMailsBySourceMailIds(otherMailIds);
                }
            }
            case DEPRECATED_AND_RECYCLE -> {
                List<MailInfo> clueMails = mailInfos.stream().filter(mailReceiveInfo -> Boolean.TRUE.equals(mailReceiveInfo.getIsDispense())
                                && MailDispenseTypeEnum.CLUE.getKey().equals(mailReceiveInfo.getDispenseType()))
                        .collect(Collectors.toList());
                if (CollUtil.isNotEmpty(clueMails)) {
                    // 删除线索邮件
                    mailReceiveClueService.physicsDelMailsByMailIds(clueMails.stream().map(MailInfo::getMailId).toList());
                }
                // 校验是否包含主动归并|分发邮件
                List<MailInfo> dispenseMails = CollUtil.subtractToList(mailInfos, clueMails);
                if (CollUtil.isNotEmpty(dispenseMails)) {
                    List<Long> otherMailIds = dispenseMails.stream().map(MailInfo::getMailId).collect(Collectors.toList());
                    mailReceiveDispenseService.validateDispenseMail(dispenseMails);
                    // 标记弃用邮件 & 标记移动到回收箱
                    flagMailInfo(otherMailIds, markValue, MailInfo::getIsDeprecated, MailInfo::getIsRecycle);
                    // 标记删除源邮件的线索邮件
                    mailReceiveClueService.physicsDelMailsBySourceMailIds(otherMailIds);
                }
            }
            default -> BaseResult.ofFail(MailErrorCode.MAIL_MARK_TYPE_ERROR);
        }
    }


    /**
     * 处理分发邮件标记
     *
     * @param dispenseMails 分发邮件列表
     * @param typeEnum      标记类型
     * @param markValue     标记值
     */
    private void handleDispenseMails(List<MailVo> dispenseMails, MailMarkTypeEnum typeEnum, Boolean markValue) {
        List<Long> mailIds = dispenseMails.stream().map(MailVo::getMailId).collect(Collectors.toList());
        List<MailReceiveDispense> mailReceiveDispenses = mailReceiveDispenseService.listByIds(mailIds);
        //转换为原始邮件，方便处理
        List<MailInfo> mailInfos = mailReceiveDispenseService.convertToMailReceiveInfo(mailReceiveDispenses);

        if (CollUtil.isEmpty(mailReceiveDispenses)) {
            return;
        }

        switch (typeEnum) {
            case READ ->
                // 标记 已读|未读
                    flagRead(mailInfos, markValue);
            case DEAL ->
                // 标记 已处理|未处理
                    mailReceiveDispenseService.flagMailInfo(mailIds, markValue, MailReceiveDispense::getIsDeal);
            case RED ->
                // 标记重要邮件
                    mailReceiveDispenseService.flagMailInfo(mailIds, markValue, MailReceiveDispense::getRedFlag);
            case DEPRECATED, RECYCLE -> // 标记删除分发邮件
                    mailReceiveDispenseService.physicsDelMailsByDispenseIds(mailIds);
            case DEPRECATED_AND_RECYCLE -> throw new ServiceException(MailErrorCode.E60516);

            default -> BaseResult.ofFail(MailErrorCode.MAIL_MARK_TYPE_ERROR);
        }
    }

    /**
     * 处理线索邮件标记
     *
     * @param clueMails 线索邮件列表
     * @param typeEnum  标记类型
     * @param markValue 标记值
     */
    private void handleClueMails(List<MailVo> clueMails, MailMarkTypeEnum typeEnum, Boolean markValue) {
        List<Long> mailIds = clueMails.stream().map(MailVo::getMailId).collect(Collectors.toList());
        List<MailReceiveClue> mailReceiveClues = mailReceiveClueService.listByIds(mailIds);
        List<MailInfo> mailInfos = mailReceiveClueService.convertToMailReceiveInfo(mailReceiveClues);
        switch (typeEnum) {
            case READ ->
                // 标记 已读|未读
                    flagRead(mailInfos, markValue);
            case DEAL ->
                // 标记 已处理|未处理
                    mailReceiveClueService.flagMailInfo(mailIds, markValue, MailReceiveClue::getIsDeal);
            case RED ->
                // 标记重要邮件
                    mailReceiveClueService.flagMailInfo(mailIds, markValue, MailReceiveClue::getRedFlag);
            case RECYCLE -> {
                //不做任何操作
            }
            case DEPRECATED, DEPRECATED_AND_RECYCLE -> {
                // 标记删除线索邮件
                mailReceiveClueService.physicsDelMailsByMailIds(mailIds);
            }
            default -> BaseResult.ofFail(MailErrorCode.MAIL_MARK_TYPE_ERROR);
        }
    }

    /**
     * 标记已读|未读
     *
     * @param mailInfos 邮件
     * @param markValue 标记值
     */
    public void flagRead(List<MailInfo> mailInfos, Boolean markValue) {
        if (CollUtil.isEmpty(mailInfos) || Objects.isNull(markValue)) {
            return;
        }

        // 批量查询邮箱账号
        Set<Long> accountIds = mailInfos.stream().map(MailInfo::getAccountId)
                .collect(Collectors.toSet());
        List<MailAccountVo> mailAccountVos = mailAccountInfoService.getAccountByAccountIds(accountIds);
        Map<Long, MailAccountVo> mailAccountMap =
                mailAccountVos.stream().collect(Collectors.toMap(MailAccountVo::getAccountId, Function.identity()));

        Map<Long, List<MailInfo>> mailReceiveInfoMap = mailInfos.stream()
                .collect(Collectors.groupingBy(MailInfo::getAccountId));

        // 更新邮件已读状态、已读时间
        updateMailSeen(mailAccountMap, mailReceiveInfoMap, markValue, true);
    }


    /**
     * 更新邮件已读状态、已读时间
     *
     * @return 返回是否更新成功
     */
    public Boolean updateMailSeen(Map<Long, MailAccountVo> mailAccountMap, Map<Long, List<MailInfo>> mailReceiveInfoMap,
                                  Boolean markValue, Boolean updateSeenRecord) {
        // 如果是检查账号登录 不标记已读
        if (SecurityUtil.isCheckLoginUser()) {
            return false;
        }

        // 如果当前登录人不是分管人 是作为上级主管或其他
        List<MailInfo> mailInfos = Lists.newArrayList();
        mailReceiveInfoMap.forEach((accountId, mails) -> mailInfos.addAll(mails));
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> mailIds = mailInfos.stream().map(MailInfo::getMailId).collect(Collectors.toSet());
        // 处理邮件已读记录
        if (Boolean.TRUE.equals(updateSeenRecord)) {
            dealMailSeenRecord(markValue, mailIds, user);
        }
        // 预先按类型分组邮件，避免在每个账户循环中重复过滤
        Map<Integer, List<MailInfo>> mailsByType = mailInfos.stream()
                .collect(Collectors.groupingBy(m ->
                        ObjUtil.isEmpty(m.getDispenseType()) ? MailDispenseTypeEnum.ORIGIN.getKey() : m.getDispenseType()
                ));

        // 只处理实际存在的邮件类型
        List<MailInfo> originMails = mailsByType.getOrDefault(MailDispenseTypeEnum.ORIGIN.getKey(), Collections.emptyList());
        List<MailInfo> dispenseMails = mailsByType.getOrDefault(MailDispenseTypeEnum.DISPENSE.getKey(), Collections.emptyList());
        List<MailInfo> clueMails = mailsByType.getOrDefault(MailDispenseTypeEnum.CLUE.getKey(), Collections.emptyList());

        mailAccountMap.forEach((accountId, accountVo) -> {
            // 如果不是邮箱分管人 更新邮件状态逻辑不执行
            if (Objects.nonNull(accountVo) && !user.getUserId().equals(accountVo.getUserId())) {
                return;
            }
            List<Long> needSeenTimeIds = Lists.newArrayList();

            // 只处理非空的邮件类型，避免无效调用
            if (CollUtil.isNotEmpty(originMails)) {
                mailInfoService.updateMailSeenStatus(markValue, originMails, needSeenTimeIds);
            }
            if (CollUtil.isNotEmpty(dispenseMails)) {
                mailReceiveDispenseService.updateMailSeenStatus(markValue, dispenseMails, needSeenTimeIds);
            }
            if (CollUtil.isNotEmpty(clueMails)) {
                mailReceiveClueService.updateMailSeenStatus(markValue, clueMails, needSeenTimeIds);
            }
        });
        return true;
    }

    private void dealMailSeenRecord(Boolean markValue, Set<Long> mailIds, SecurityUserInfo user) {
        if (Boolean.TRUE.equals(markValue)) {
            // 保存非邮件分管人在 客户（供应商等）跟进记录看到的邮件已读状态
            receiveSeenRecordService.saveSeenRecord(mailIds, user);
        } else {
            // 如果取消已读 要删除已读的记录
            receiveSeenRecordService.delSeenRecord(mailIds, user.getUserId());
        }
    }


    /**
     * 批量标记邮件发送信息
     *
     * @param mailIds   邮件
     * @param markValue 标记值
     */
    @SafeVarargs
    public final void flagMailInfo(List<Long> mailIds, Boolean markValue, SFunction<MailInfo, Boolean>... fieldNames) {
        LambdaUpdateWrapper<MailInfo> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.in(MailInfo::getMailId, mailIds);
        for (SFunction<MailInfo, Boolean> fieldName : fieldNames) {
            lambdaUpdateWrapper.set(fieldName, markValue);
        }
        lambdaUpdateWrapper.set(MailInfo::getUpdateBy, SecurityUtil.getUser().getUserId());
        lambdaUpdateWrapper.set(MailInfo::getUpdateTime, new Date());
        mailInfoService.update(lambdaUpdateWrapper);
    }


}
