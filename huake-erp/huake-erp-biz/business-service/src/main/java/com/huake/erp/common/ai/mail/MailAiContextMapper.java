package com.huake.erp.common.ai.mail;

import lombok.Data;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 邮件智能建议取往来邮件（SQL 见 mapper/MailAiContextMapper.xml）
 *
 * @author ai
 * @since 2026-11-16
 */
@Mapper
public interface MailAiContextMapper {

    /**
     * 符合条件的往来邮件封数，最多数到 cap 封
     *
     * @param q   条件
     * @param cap 数到多少封为止
     * @return 封数，不超过 cap
     */
    int countUpTo(@Param("q") MailQuery q, @Param("cap") int cap);

    /**
     * 最近的往来邮件 ID，按有效时间倒序
     *
     * @param q 条件（limit 为封数）
     * @return 原邮件 ID
     */
    List<Long> listMailIds(@Param("q") MailQuery q);

    /**
     * 被回复邮件换成原邮件 ID，并校验当前用户能看
     *
     * @param q           条件
     * @param replyMailId 写信页的邮件 ID（可能是分发副本）
     * @return 原邮件 ID；看不了为空
     */
    Long resolveReplyMail(@Param("q") MailQuery q, @Param("replyMailId") Long replyMailId);

    /**
     * 附件名
     *
     * @param q       条件
     * @param mailIds 邮件
     * @param objType 文件对象类型（邮件附件）
     * @return 附件
     */
    List<Attachment> listAttachments(@Param("q") MailQuery q, @Param("mailIds") Collection<Long> mailIds, @Param("objType") Integer objType);

    /**
     * 取邮件条件
     */
    @Data
    class MailQuery {

        /**
         * customer / partner / own
         */
        private String scope;

        /**
         * 地址（小写）
         */
        private String address;

        /**
         * 组织
         */
        private Long orgId;

        private Long tenantId;

        /**
         * 当前用户
         */
        private Long userId;

        /**
         * 档案 ID（customer）
         */
        private Long archiveId;

        /**
         * 归并到客户的单据类型
         */
        private Integer mergerBillType;

        /**
         * 取几封
         */
        private Integer limit;
    }

    /**
     * 附件
     */
    @Data
    class Attachment {

        /**
         * 邮件
         */
        private Long mailId;

        /**
         * 文件名
         */
        private String name;
    }
}
