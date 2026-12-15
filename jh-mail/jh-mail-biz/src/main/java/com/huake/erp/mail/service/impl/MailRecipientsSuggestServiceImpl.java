package com.huake.erp.mail.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.dao.MailContactsMapper;
import com.huake.erp.mail.dao.MailRecipientsSuggestMapper;
import com.huake.erp.mail.entity.MailRecipientsSuggest;
import com.huake.erp.mail.service.MailRecipientsSuggestService;
import com.huake.erp.mail.util.PinyinUtil;
import com.huake.erp.mail.vo.MailRecipientSuggestVO;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * <p>
 * 邮件收件人智能联想表 服务实现类
 * </p>
 *
 * @author 杨海生
 * @since 2026-02-10
 */
@Slf4j
@Service
public class MailRecipientsSuggestServiceImpl extends ServiceImpl<MailRecipientsSuggestMapper, MailRecipientsSuggest> implements MailRecipientsSuggestService {

    @Resource
    private MailContactsMapper mailContactsMapper;

    @Override
    public List<MailRecipientSuggestVO> suggestRecipients(List<Long> accountIds, String keyword, Integer limit) {
        if (CollUtil.isEmpty(accountIds)) {
            return Collections.emptyList();
        }
        String keywordPinyin = null;
        if (StrUtil.isNotBlank(keyword) && PinyinUtil.isChinese(keyword)) {
            keywordPinyin = PinyinUtil.toPinyin(keyword);
        }
        return baseMapper.suggestRecipients(accountIds, keyword, keywordPinyin, limit);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void upsertSuggestion(Long accountId, String email, String alias) {
        if (accountId == null || StrUtil.isBlank(email)) {
            return;
        }
        String pinyin = null;
        String pinyinFirst = null;
        if (StrUtil.isNotBlank(alias)) {
            pinyin = PinyinUtil.toPinyin(alias);
            pinyinFirst = PinyinUtil.toPinyinFirstLetter(alias);
        }
        baseMapper.upsertSuggestion(accountId, email, alias, pinyin, pinyinFirst, LocalDateTime.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void upsertSuggestionBatch(List<MailRecipientsSuggest> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        // 分批处理，避免SQL过长
        List<List<MailRecipientsSuggest>> partition = CollUtil.split(list, 500);
        for (List<MailRecipientsSuggest> subList : partition) {
            baseMapper.upsertSuggestionBatch(subList);
        }
    }

    /**
     * 根据邮箱获取邮件昵称信息
     *
     * @param addressList 邮箱列表
     * @return 邮件昵称信息
     */
    @Override
    public List<MailRecipientsSuggest> searchMailNicknameFromAddress(Set<String> addressList) {
        if (CollUtil.isEmpty(addressList)) {
            return Lists.newArrayList();
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        return baseMapper.searchMailNicknameFromAddress(user.getOrgId(), user.getUserId(), addressList);
    }

    @Override
    public void migrateToRecipientSuggest(Integer batchSize, Integer threadCount) {
        log.info("开始迁移历史收件人数据...");
        // 默认配置
        if (batchSize == null || batchSize <= 0) {
            batchSize = 500;
        }
        if (threadCount == null || threadCount <= 0) {
            threadCount = 20;
        }

        AtomicInteger totalProcessed = new AtomicInteger(0);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        // 信号量控制并发任务数，避免 OOM
        Semaphore semaphore = new Semaphore(threadCount * 2);
        List<Future<?>> futures = new ArrayList<>();

        try {
            long lastMaxId = 0;

            while (true) {
                // 游标分页查询历史数据
                List<Map<String, Object>> contactsList = mailContactsMapper.selectContactsForMigrationCursor(lastMaxId, batchSize);

                if (CollUtil.isEmpty(contactsList)) {
                    break;
                }

                // 更新游标
                Object idObj = contactsList.get(contactsList.size() - 1).get("id");
                lastMaxId = ((Number) idObj).longValue();

                // 获取信号量
                semaphore.acquire();

                // 提交给线程池处理
                futures.add(executor.submit(() -> {
                    try {
                        // 批次内去重
                        Map<String, MailRecipientsSuggest> suggestMap = new java.util.HashMap<>();

                        for (Map<String, Object> contact : contactsList) {
                            try {
                                Long accountId = ((Number) contact.get("account_id")).longValue();
                                String email = (String) contact.get("contact_address");
                                String alias = (String) contact.get("contact_alias");

                                if (StrUtil.isNotBlank(email)) {
                                    String key = accountId + "_" + email;
                                    if (!suggestMap.containsKey(key)) {
                                        MailRecipientsSuggest suggest = new MailRecipientsSuggest();
                                        suggest.setId(IdWorker.getId());
                                        suggest.setAccountId(accountId);
                                        suggest.setContactAddress(email);
                                        suggest.setContactAlias(alias);
                                        if (StrUtil.isNotBlank(alias)) {
                                            suggest.setContactAliasPinyin(PinyinUtil.toPinyin(alias));
                                            suggest.setContactAliasPinyinFirst(PinyinUtil.toPinyinFirstLetter(alias));
                                        }
                                        suggest.setSendDate(LocalDateTime.now());
                                        suggestMap.put(key, suggest);
                                    }
                                }
                            } catch (Exception e) {
                                log.error("迁移转换数据失败: {}", contact, e);
                            }
                        }

                        if (CollUtil.isNotEmpty(suggestMap.values())) {
                            upsertSuggestionBatch(new ArrayList<>(suggestMap.values()));
                        }

                        int processed = contactsList.size();
                        int total = totalProcessed.addAndGet(processed);
                        log.info("历史收件人数据迁移中，本批次处理：{} 条，累计处理：{} 条", processed, total);
                    } catch (Exception e) {
                        log.error("批量处理异常", e);
                    } finally {
                        semaphore.release();
                    }
                }));
            }

            // 等待所有任务完成
            for (Future<?> future : futures) {
                try {
                    future.get();
                } catch (Exception e) {
                    log.error("等待迁移任务完成时发生异常", e);
                }
            }

            log.info("历史收件人数据迁移完成，共遍历 {} 条原始记录", totalProcessed.get());

        } catch (InterruptedException e) {
            log.error("迁移任务被中断", e);
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("迁移历史数据时发生异常", e);
        } finally {
            executor.shutdown();
        }
    }
}
