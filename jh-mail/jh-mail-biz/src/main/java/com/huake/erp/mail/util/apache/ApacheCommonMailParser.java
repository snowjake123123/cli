package com.huake.erp.mail.util.apache;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Tuple;
import com.google.common.collect.Maps;
import com.huake.erp.mail.util.MailParsingUtil;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.MailContentVo;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import lombok.extern.slf4j.Slf4j;

import javax.activation.DataSource;
import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * apache commons mail 解析工具类
 *
 * @author xiaokang
 * @since 2024-04-09
 */
@Slf4j
public final class ApacheCommonMailParser {


    public static JhMimeMessageParser parse(MimeMessage mimeMessage) throws IOException {
        JhMimeMessageParser messageParser = new JhMimeMessageParser(mimeMessage);
        try {
            messageParser.parse();
        } catch (MessagingException e) {
            log.error("apache common mails parse exception ", e);
        }
        return messageParser;
    }

    public static MailContentVo parseContent(MimeMessage mimeMessage) throws IOException, MessagingException {
        MailContentVo contentVo = new MailContentVo();
        JhMimeMessageParser messageParser = new JhMimeMessageParser(mimeMessage).parseContent();
        // 邮件正文
        if (messageParser.hasPlainContent()) {
            contentVo.getContent().append(messageParser.getPlainContent());
        }
        if (messageParser.hasHtmlContent()) {
            contentVo.setContent(new StringBuilder());
            contentVo.getContent().append(messageParser.getHtmlContent());
        }
        return contentVo;
    }


    public static void parse2Mail(MimeMessage mimeMessage, MailAllFieldVo fieldVo) throws IOException, MessagingException {
        JhMimeMessageParser messageParser = new JhMimeMessageParser(mimeMessage).parse();
        Long mailId = fieldVo.getMailId();
        List<Tuple> tuples = fieldVo.getTuples();
        // 是否包含邮件附件
        Set<DataSource> attachmentList = messageParser.getAttachmentList();
        AtomicInteger attachmentCount = new AtomicInteger(0);
        if (CollUtil.isNotEmpty(attachmentList)) {
            for (DataSource dataSource : attachmentList) {
                attachmentCount.getAndAdd(MailParsingUtil.storeDataSource(dataSource, mailId, FileObjTypeEnum.MAIL_ATTACHMENT.getObjType(), tuples));
            }
        }
        fieldVo.setHasAttachment(attachmentCount.get() > 0);
        // 邮件正文
        MailContentVo contentVo = new MailContentVo();
        contentVo.setContent(new StringBuilder()).setContainPlain(false);
        if (messageParser.hasPlainContent()) {
            contentVo.getContent().append(messageParser.getPlainContent());
        }
        if (messageParser.hasHtmlContent()) {
            contentVo.setContent(new StringBuilder());
            contentVo.getContent().append(messageParser.getHtmlContent());
        }
        fieldVo.setContent(contentVo.getContent().toString());
        // 内联图片
        Collection<String> contentIds = messageParser.getContentIds();
        Map<String, String> innerImg = Maps.newHashMap();
        AtomicInteger contentCidCount = new AtomicInteger(0);
        for (String contentId : contentIds) {
            DataSource dataSource = messageParser.findAttachmentByCid(contentId);
            if (Objects.nonNull(dataSource)) {
                int result = MailParsingUtil.storeDataSource(dataSource, mailId, FileObjTypeEnum.MAIL_CONTENT_ATTACHMENT.getObjType(), tuples);
                if (result > 0) {
                    innerImg.put(contentId, dataSource.getName());
                }
                contentCidCount.getAndAdd(result);
            }
        }
        fieldVo.setTuples(tuples);
        fieldVo.setCidAttachment(innerImg);
        if (contentCidCount.get() > 0) {
            fieldVo.setHasCidAttachment(true);
        }
    }

    private ApacheCommonMailParser() {
    }
}
