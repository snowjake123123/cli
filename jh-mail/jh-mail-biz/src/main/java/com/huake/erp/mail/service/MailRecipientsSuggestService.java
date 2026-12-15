package com.huake.erp.mail.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.huake.erp.mail.entity.MailRecipientsSuggest;
import com.huake.erp.mail.vo.MailRecipientSuggestVO;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * 邮件收件人智能联想表 服务类
 * </p>
 *
 * @author 杨海生
 * @since 2026-02-10
 */
public interface MailRecipientsSuggestService extends IService<MailRecipientsSuggest> {

    /**
     * 收件人智能联想查询
     *
     * @param accountIds 当前登录人的所有账号ID集合
     * @param keyword    搜索关键词
     * @param limit      限制条数
     * @return 联想建议列表
     */
    List<MailRecipientSuggestVO> suggestRecipients(List<Long> accountIds, String keyword, Integer limit);

    /**
     * 插入或更新收件人联想
     *
     * @param accountId 账号ID
     * @param email     邮箱
     * @param alias     昵称
     */
    void upsertSuggestion(Long accountId, String email, String alias);

    /**
     * 迁移历史数据到联想表
     * 异步执行
     *
     * @param batchSize   每批处理数量
     * @param threadCount 线程数
     */
    void migrateToRecipientSuggest(Integer batchSize, Integer threadCount);

    /**
     * 批量插入或更新收件人联想
     *
     * @param list 联想列表
     */
    void upsertSuggestionBatch(List<MailRecipientsSuggest> list);

    /**
     * 根据邮箱查询收件人昵称
     *
     * @param addressList 邮箱列表
     * @return 收件人昵称列表
     */
    List<MailRecipientsSuggest> searchMailNicknameFromAddress(Set<String> addressList);
}
