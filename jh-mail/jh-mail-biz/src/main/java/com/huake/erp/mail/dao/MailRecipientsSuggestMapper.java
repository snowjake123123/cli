package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailRecipientsSuggest;
import com.huake.erp.mail.vo.MailRecipientSuggestVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 邮件收件人智能联想表 Mapper 接口
 * </p>
 *
 * @author 杨海生
 * @since 2026-02-10
 */
@Mapper
public interface MailRecipientsSuggestMapper extends BaseMapper<MailRecipientsSuggest> {

    /**
     * 收件人智能联想查询
     *
     * @param accountIds    当前登录人的所有账号ID集合
     * @param keyword       搜索关键词
     * @param keywordPinyin 关键词拼音
     * @param limit         限制条数
     * @return 联想建议列表
     */
    List<MailRecipientSuggestVO> suggestRecipients(@Param("accountIds") List<Long> accountIds,
                                                   @Param("keyword") String keyword,
                                                   @Param("keywordPinyin") String keywordPinyin,
                                                   @Param("limit") Integer limit);

    /**
     * 插入或更新收件人联想
     *
     * @param accountId   账号ID
     * @param email       邮箱
     * @param alias       昵称
     * @param pinyin      拼音
     * @param pinyinFirst 拼音首字母
     * @param sendDate    发送时间
     */
    void upsertSuggestion(@Param("accountId") Long accountId,
                          @Param("email") String email,
                          @Param("alias") String alias,
                          @Param("pinyin") String pinyin,
                          @Param("pinyinFirst") String pinyinFirst,
                          @Param("sendDate") LocalDateTime sendDate);

    /**
     * 批量插入或更新收件人联想
     *
     * @param list 联想列表
     */
    void upsertSuggestionBatch(@Param("list") List<MailRecipientsSuggest> list);

    /**
     * 根据邮箱获取邮件昵称信息
     *
     * @param orgId       组织ID
     * @param userId      用户id
     * @param addressList 邮箱列表
     * @return 邮件昵称信息
     */
    List<MailRecipientsSuggest> searchMailNicknameFromAddress(@Param("orgId") Long orgId, @Param("userId") Long userId, @Param("addressList") Set<String> addressList);
}
