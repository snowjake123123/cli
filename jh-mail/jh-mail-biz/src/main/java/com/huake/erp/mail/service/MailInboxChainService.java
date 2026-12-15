package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.constants.MailCommonConstant;
import com.huake.erp.mail.dao.MailChainMapper;
import com.huake.erp.mail.entity.MailChain;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.vo.MailSearchVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 邮件链路
 *
 * @author xiaokang
 * @since 2025-09-16
 */
@Slf4j
@Service
public class MailInboxChainService extends ServiceImpl<MailChainMapper, MailChain> {
    @Resource
    private MailInfoService mailInfoService;

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;


    public BaseResult<List<MailDetailVo>> history(MailSearchVo mail) {
        BaseResult<List<MailDetailVo>> emptyResult = BaseResult.ofSuccess(Collections.singletonList(new MailDetailVo()));
        MailDetailVo currentReplies;
        try {
            currentReplies = mailInfoService.getReceiveDetailByMailId(mail.getMailId());

            List<MailDetailVo> mailCommonFieldVos = Collections.singletonList(findRootMail(currentReplies));
            List<MailDetailVo> mailDetailVos = filterAndSplitList(mailCommonFieldVos, mail, currentReplies);
            if (CollUtil.size(mailDetailVos) > 1) {
                return BaseResult.ofSuccess(mailDetailVos);
            }
        } catch (ServiceException e) {
            return emptyResult;
        }
        return emptyResult;
    }


    public MailDetailVo findRootMail(MailDetailVo currentMail) {
        // 检查是否为根节点
        if (isRootNode(currentMail)) {
            return currentMail;
        }

        MailDetailVo nextLevelMail = mailInfoService.getReceiveDetailByMailId(currentMail.getReplayMailId());

        // 递归调用
        return findRootMail(nextLevelMail);
    }

    // 辅助方法，判断是否为根节点
    private boolean isRootNode(MailDetailVo mail) {
        return mail == null || mail.getReplayMailId() == null;
    }


    /**
     * 根据邮件搜索条件过滤并分割邮件列表。
     * 如果搜索时间段为空，则返回整个邮件列表。
     * 否则，仅返回在指定时间范围内的邮件。
     *
     * @param list 邮件列表，类型为泛型T，必须继承自MailCommonFieldVo，该列表包含所有邮件的共同字段。
     * @param mail 邮件搜索条件对象，包含开始时间和结束时间等搜索条件。
     * @return 过滤后的邮件列表，仅包含在指定时间范围内的邮件。
     */
    private List<MailDetailVo> filterAndSplitList(List<MailDetailVo> list, MailSearchVo mail, MailInfo currentReplies) {
        //找到跟节点  根据跟节点找到下层节点 存入数据表
        asyncChain(list, mail.getMailId());
        List<MailDetailVo> resultList = new ArrayList<>();
        generateMailChainList(!list.isEmpty() ? list.get(list.size() - 1) : null, resultList, mail.getMailId(), currentReplies);
        // 检查开始时间和结束时间是否为空，如果为空，则返回整个邮件列表。
        if (mail.getStartTime() == null || mail.getEndTime() == null) {
            return resultList.stream()
                    .filter(this::judgeItem)
                    .skip(MailCommonConstant.SKIP_NUMS)
                    .collect(Collectors.collectingAndThen(
                            Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(MailDetailVo::getSubject))),
                            Set::stream
                    ))
                    .sorted(Comparator.comparing(MailDetailVo::getSendDate).reversed())
                    .collect(Collectors.toList());
        }

        // 将搜索的开始时间和结束时间转换为LocalDate类型。
        LocalDate startTime = convertToDate(mail.getStartTime());
        LocalDate endTime = convertToDate(mail.getEndTime());

        // 过滤邮件列表，仅保留发送时间在指定时间范围内的邮件。
        return resultList.stream()
                .filter(this::judgeItem)
                .skip(MailCommonConstant.SKIP_NUMS)
                .collect(Collectors.collectingAndThen(
                        Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(MailDetailVo::getSubject))),
                        Set::stream
                ))
                .filter(item -> (convertToDate(item.getSendDate()).isAfter(startTime) || convertToDate(item.getSendDate()).isEqual(startTime))
                        && (convertToDate(item.getSendDate()).isBefore(endTime) || convertToDate(item.getSendDate()).isEqual(endTime)))
                .sorted(Comparator.comparing(MailDetailVo::getSendDate, Comparator.nullsLast(Date::compareTo)).reversed())
                .collect(Collectors.toList());
    }

    private <T extends MailInfo> boolean judgeItem(T item) {
        return !item.getIsDeprecated();
    }

    private void asyncChain(List<MailDetailVo> list, Long mailId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        threadPoolTaskExecutor.execute(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                StringBuilder buffer = new StringBuilder();
                generateMailChain(!list.isEmpty() ? list.get(list.size() - 1) : null, buffer);
                if (ObjectUtil.isNotEmpty(baseMapper.selectById(mailId))) {
                    baseMapper.updateById(new MailChain(mailId, buffer.toString(), user.getOrgId()));
                } else {
                    baseMapper.saveChainRecord(new MailChain(mailId, buffer.toString(), user.getOrgId()));
                }
                log.info(buffer.toString());
            } catch (Exception e) {
                log.error("生成邮件链路失败", e);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
    }

    /**
     * 生成邮件链列表
     *
     * @param t      当前邮件实体，可以是发送邮件或接收邮件
     * @param tList  存储所有邮件实体的列表，用于构建邮件链
     * @param mailId 初始邮件的ID，用于追溯邮件链
     *               <p>
     *               此方法通过递归方式将一封邮件及其回复链全部收集到一个列表中，
     *               用于后续的邮件链处理，如展示邮件对话等场景。
     *               它处理两种类型的邮件实体：MailSendInfo（发送邮件）和MailReceiveInfo（接收邮件）。
     *               对于每种类型的邮件，它都会查找相关的回复邮件（发送或接收），
     *               并将这些邮件及其回复链添加到列表中。
     */
    private void generateMailChainList(MailDetailVo t, List<MailDetailVo> tList, Long mailId, MailInfo receiveInfo) {
        // 如果当前邮件实体为空，则直接返回，不进行处理
        if (t == null) {
            return;
        }
        t.setMailType(MailFolderBoxEnum.INBOX.getKey().equals(t.getFolderType()) ? 1 : 2);
        tList.add(t);

        if (t.getSendDate().after(receiveInfo.getSendDate())) {
            return;
        }
        // 查询当前发送邮件的所有回复邮件，按照发送日期降序排列
        List<MailDetailVo> currentReplies = mailInfoService.getReplayMailsByMailId(t.getMailId());

        if (!currentReplies.isEmpty()) {
            currentReplies = currentReplies.stream().sorted(Comparator.comparing(MailInfo::getSendDate).reversed()).collect(Collectors.toList());
            // 对所有回复邮件递归调用本方法，继续收集回复链
            currentReplies.forEach(item -> {
                if (item.getSendDate().after(receiveInfo.getSendDate())) {
                    return;
                }
                generateMailChainList(item, tList, mailId, receiveInfo);
            });
        }
    }


    /**
     * 生成邮件链，用于追溯邮件的发送和回复关系。
     * 通过递归方式，将邮件的发送和回复信息串联起来，形成一个链式结构。
     *
     * @param t      邮件信息对象，可以是发送邮件或接收邮件的信息。
     * @param buffer 用于存储邮件链的字符串缓冲区。
     * @param <T>    泛型参数，限定为实现MailCommonFieldVo接口的类，确保可以访问邮件的共同字段。
     */
    private <T extends MailInfo> void generateMailChain(T t, StringBuilder buffer) {
        // 如果邮件信息对象为空，则直接返回，不进行处理。
        if (t == null) {
            return;
        }
        // 如果是接收邮件的信息，则查询对应的发送邮件信息。
        List<MailDetailVo> currentSends = mailInfoService.getReplayMailsByMailId(t.getReplayMailId());
        // 将接收邮件的ID添加到缓冲区。
        buffer.append(t.getMailId()).append(";");
        // 递归处理所有的发送邮件信息。
        currentSends.forEach(item -> generateMailChain(item, buffer));
    }


    /**
     * 将Date类型转换为LocalDate类型。
     * 这个方法用于处理日期对象的转换，以便在不依赖于具体时区的情况下处理日期逻辑。
     * Date对象表示的是一个具体的瞬间，而LocalDate则专注于日期部分，不包含时间信息和时区信息。
     *
     * @param date 待转换的Date对象，它代表一个具体的日期和时间。
     * @return 转换后的LocalDate对象，仅包含日期信息。
     */
    private LocalDate convertToDate(Date date) {
        // 将Date对象转换为Instant对象，Instant表示一个全球唯一的瞬间。
        return date.toInstant()
                // 将Instant对象结合系统默认时区转换为ZonedDateTime对象。
                .atZone(ZoneId.systemDefault())
                // 从ZonedDateTime对象中提取LocalDate对象，完成转换。
                .toLocalDate();
    }


}
