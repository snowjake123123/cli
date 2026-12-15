package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.mail.dao.MailReadStatusMapper;
import com.huake.erp.mail.entity.MailReadStatus;
import com.huake.erp.mail.enums.MailReadTraceStatusEnum;
import com.huake.erp.mail.enums.ReadStatusEnum;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.model.base.constants.MailCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 邮件读信状态服务
 *
 * @author 杨海生
 * @since 2026-01-29
 */
@Slf4j
@Service
public class MailReadStatusService extends ServiceImpl<MailReadStatusMapper, MailReadStatus> {

    @Value("${mail.trace.url}")
    private String mailTraceUrl;

    /**
     * 为单个收件人初始化读信状态记录并返回
     *
     * @param mailId    邮件ID
     * @param accountNo 收件人邮箱
     * @return 读信状态记录（包含ID，用于生成追踪像素）
     */
    public MailReadStatus initAndGetReadStatus(Long mailId, String accountNo) {
        MailReadStatus status = new MailReadStatus();
        status.setId(IdWorker.getId());
        status.setMailId(mailId);
        status.setAccountNo(accountNo);
        status.setStatus(MailReadTraceStatusEnum.UNREAD.getCode());
        save(status);
        return status;
    }

    /**
     * 根据ID标记已读（追踪回调使用）
     * 增加 Redis 防重逻辑，避免短时间内重复更新数据库
     *
     * @param id 主键ID
     */
    public void markAsReadById(Long id) {
        // 1. 检查 Redis 缓存，如果 Key 存在说明最近已处理，直接返回
        String traceKey = MailCachePrefix.buildMailReadTraceKey(id);
        if (RedisUtil.hasKey(traceKey)) {
            return;
        }

        // 2. 查询数据库状态
        MailReadStatus readStatus = baseMapper.getById(id);
        if (Objects.isNull(readStatus)) {
            return;
        }

        // 3. 如果已经是已读状态，直接写入缓存并返回（防止后续重复查询）
        if (MailReadTraceStatusEnum.READ.getCode().equals(readStatus.getStatus())) {
            RedisUtil.strSet(traceKey, NumberConstants.ONE, NumberConstants.ONE_DAY_SECONDS);
            return;
        }

        // 4. 更新为已读状态
        readStatus.setStatus(MailReadTraceStatusEnum.READ.getCode());
        readStatus.setReadTime(new Date());
        updateById(readStatus);

        // 5. 写入 Redis 缓存，标记为已处理
        RedisUtil.strSet(traceKey, NumberConstants.ONE, NumberConstants.ONE_DAY_SECONDS);

        log.info("邮件读信追踪：状态已更新 id={}, mailId={}, accountNo={}", id, readStatus.getMailId(), readStatus.getAccountNo());
    }

    /**
     * 处理邮件内容，添加追踪像素
     *
     * @param content      原有邮件内容
     * @param readStatusId 读信状态ID（用于追踪标识）
     * @param enableTrace  是否启用追踪
     * @return 处理后的邮件内容
     */
    public String handleTracePixel(String content, Long readStatusId, boolean enableTrace) {
        // 1. 清理已有的追踪像素（防止回复/转发邮件累积）
        String cleanedContent = removeExistingTracePixel(content);

        // 2. 如果不需要追踪，直接返回清理后的内容
        if (!enableTrace || Objects.isNull(readStatusId)) {
            return cleanedContent;
        }

        // 3. 生成追踪像素并添加到内容开头
        // 使用 1x1 透明像素，设置 display:none 尽量降低对视觉的影响
        String tracePixel = String.format(
                "<img src=\"%sread-status/trace/logo.png?v=%s\" width=\"1\" height=\"1\" style=\"display:none;width:1px;height:1px;\" alt=\"\" />",
                getTraceAddress(), readStatusId
        );
        return tracePixel + cleanedContent;
    }

    /**
     * 移除已有的追踪像素
     *
     * @param content 邮件内容
     * @return 清理后的内容
     */
    private String removeExistingTracePixel(String content) {
        if (CharSequenceUtil.isBlank(content)) {
            return content;
        }
        // 移除包含 trace/read 或 trace/read-status 路径的 img 标签
        // 正则表达式匹配 <img src="...read-status/trace..." ...>
        return content.replaceAll("<img[^>]*src=[\"'][^\"']*(?:trace/read|read-status/trace)[^\"']*[\"'][^>]*>", "");
    }

    /**
     * 获取追踪地址前缀
     */
    private String getTraceAddress() {
        if (CharSequenceUtil.isNotBlank(mailTraceUrl) && !mailTraceUrl.endsWith("/")) {
            return mailTraceUrl + "/";
        }
        return mailTraceUrl;
    }

    /**
     * 为邮件的所有收件人初始化读信状态记录
     * (保留此方法兼容旧逻辑)
     */
    public void initReadStatus(Long mailId, List<String> accountList) {
        if (CollUtil.isEmpty(accountList)) {
            return;
        }
        List<MailReadStatus> statusList = accountList.stream()
                .map(account -> {
                    MailReadStatus status = new MailReadStatus();
                    status.setId(IdWorker.getId());
                    status.setMailId(mailId);
                    status.setAccountNo(account);
                    status.setStatus(MailReadTraceStatusEnum.UNREAD.getCode());
                    return status;
                })
                .collect(Collectors.toList());
        saveBatch(statusList);
    }

    /**
     * 记录读信（当收件人打开邮件时调用）
     *
     * @param mailId    邮件ID
     * @param accountNo 收件人邮箱
     */
    public void markAsRead(Long mailId, String accountNo) {
        MailReadStatus readStatus = baseMapper.getByMailIdAndAccountNo(mailId, accountNo);
        if (Objects.isNull(readStatus)) {
            // 如果记录不存在，创建新记录
            readStatus = new MailReadStatus();
            readStatus.setId(IdWorker.getId());
            readStatus.setMailId(mailId);
            readStatus.setAccountNo(accountNo);
        }
        readStatus.setStatus(MailReadTraceStatusEnum.READ.getCode());
        readStatus.setReadTime(new Date());
        saveOrUpdate(readStatus);
        log.info("邮件读信状态已更新：mailId={}, accountNo={}", mailId, accountNo);
    }

    /**
     * 获取邮件的整体读信状态（用于列表展示）
     * 根据所有收件人的读信情况返回聚合状态
     *
     * @param mailId 邮件ID
     * @return 读信状态：1-未读，2-部分已读，3-全部已读
     */
    public Integer getMailReadStatus(Long mailId) {
        List<MailReadStatus> statusList = baseMapper.getByMailId(mailId);
        return calculateReadStatus(statusList);
    }

    /**
     * 批量获取邮件的读信状态（用于列表展示）
     *
     * @param mailIds 邮件ID列表
     * @return Map<邮件ID, 读信状态>  1-未读，2-部分已读，3-全部已读 4-已读，无记录的邮件不包含在Map中
     */
    public Map<Long, Integer> getMailReadStatusBatch(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return Map.of();
        }
        List<MailReadStatus> statusList = baseMapper.getByMailIds(mailIds);
        if (CollUtil.isEmpty(statusList)) {
            return Map.of();
        }
        // 按邮件ID分组
        Map<Long, List<MailReadStatus>> groupByMailId = statusList.stream()
                .collect(Collectors.groupingBy(MailReadStatus::getMailId));

        // 只返回有已读状态的邮件 (calculateReadStatus返回null的会被过滤)
        Map<Long, Integer> resultMap = new HashMap<>();
        groupByMailId.forEach((mailId, list) -> {
            Integer status = calculateReadStatus(list);
            if (status != null) {
                resultMap.put(mailId, status);
            }
        });
        return resultMap;
    }

    /**
     * 计算读信状态
     * @param statusList 收件人读信状态列表
     * @return ReadStatusEnum 的 code：1-未读，2-部分已读，3-全部已读，4-已读
     */
    private Integer calculateReadStatus(List<MailReadStatus> statusList) {
        if (CollUtil.isEmpty(statusList)) {
            return null;
        }
        boolean hasRead = statusList.stream()
                .anyMatch(s -> MailReadTraceStatusEnum.READ.getCode().equals(s.getStatus()));

        if (hasRead) {
            return ReadStatusEnum.READ.getCode();
        }
        return ReadStatusEnum.UNREAD.getCode();
    }

    /**
     * 根据邮件ID删除读信状态记录
     *
     * @param mailIds 邮件ID列表
     */
    public void deleteByMailIds(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<MailReadStatus>()
                .in(MailReadStatus::getMailId, mailIds));
    }

    /**
     * 根据邮件ID查询读信状态列表
     *
     * @param mailId 邮件ID
     * @return 读信状态列表
     */
    public List<MailReadStatus> getReadStatusByMailId(Long mailId) {
        if (mailId == null) {
            return List.of();
        }
        return baseMapper.getByMailId(mailId);
    }
}
