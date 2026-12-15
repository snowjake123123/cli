package com.huake.erp.mail.parse;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.mail.vo.MailAllFieldVo;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * EmailResponse转换为MailAllFieldVo的转换器
 *
 * @author system
 * @since 2024-01-16
 */
public class EmailResponseConverter {

    /**
     * 将EmailResponse转换为MailAllFieldVo
     *
     * @param emailResponse 邮件解析响应对象
     * @return MailAllFieldVo对象
     */
    public static MailAllFieldVo convert(EmailResponse emailResponse) {
        if (emailResponse == null) {
            return null;
        }

        MailAllFieldVo mailVo = new MailAllFieldVo();

        // 基本邮件信息映射
        mailVo.setSubject(emailResponse.getSubject());
        mailVo.setMessageId(emailResponse.getMessageId());
        
        // 发件人信息 - 取第一个作为发件人地址
        if (CollUtil.isNotEmpty(emailResponse.getFrom())) {
            mailVo.setFromAddress(emailResponse.getFrom().get(0));
            // 如果有多个发件人，可以提取昵称部分
            mailVo.setFromPerson(extractPersonName(emailResponse.getFrom().get(0)));
        }
        
        // 收件人信息 - 拼接为字符串
        if (CollUtil.isNotEmpty(emailResponse.getTo())) {
            mailVo.setReceiveAddress(String.join(",", emailResponse.getTo()));
        }
        
        // 抄送人信息
        if (CollUtil.isNotEmpty(emailResponse.getCc())) {
            mailVo.setCcAddress(String.join(",", emailResponse.getCc()));
        }
        
        // 密送人信息
        if (CollUtil.isNotEmpty(emailResponse.getBcc())) {
            mailVo.setBccAddress(String.join(",", emailResponse.getBcc()));
        }
        
        // 邮件日期转换
        if (emailResponse.getDate() != null) {
            Date sendDate = Date.from(emailResponse.getDate().atZone(ZoneId.systemDefault()).toInstant());
            mailVo.setSendDate(sendDate);
        }
        
        // 邮件正文内容
        mailVo.setContent(buildContent(emailResponse));
        
        // 附件信息
        if (CollUtil.isNotEmpty(emailResponse.getAttachments())) {
            mailVo.setHasAttachment(true);
        }
        
        // 时区信息
        if (CharSequenceUtil.isNotBlank(emailResponse.getTimezone())) {
            // 可以根据需要设置相关字段
        }
        
        // 设置默认值
        mailVo.setIsSeen(false);
        mailVo.setIsReceiptSign(false);
        mailVo.setRedFlag(false);
        mailVo.setIsDraft(false);
        mailVo.setIsTimed(false);
        mailVo.setIsReplay(false);
        mailVo.setIsReceipt(false);
        
        return mailVo;
    }
    
    /**
     * 构建邮件内容
     * 优先使用HTML内容，其次使用纯文本内容，最后使用body
     */
    private static String buildContent(EmailResponse emailResponse) {
        // 优先使用HTML内容
        if (CollUtil.isNotEmpty(emailResponse.getTextHtml())) {
            return String.join("\n", emailResponse.getTextHtml());
        }
        
        // 其次使用纯文本内容
        if (CollUtil.isNotEmpty(emailResponse.getTextPlain())) {
            return String.join("\n", emailResponse.getTextPlain());
        }
        
        // 最后使用body
        if (CharSequenceUtil.isNotBlank(emailResponse.getBody())) {
            return emailResponse.getBody();
        }
        
        return "";
    }
    
    /**
     * 从邮件地址中提取人名
     * 例如: "张三 <zhangsan@example.com>" -> "张三"
     */
    private static String extractPersonName(String emailAddress) {
        if (CharSequenceUtil.isBlank(emailAddress)) {
            return "";
        }
        
        // 匹配格式: "姓名 <邮箱>" 或 "姓名<邮箱>"
        if (emailAddress.contains("<") && emailAddress.contains(">")) {
            int startIndex = emailAddress.indexOf("<");
            String name = emailAddress.substring(0, startIndex).trim();
            // 移除可能的引号
            if (name.startsWith("\"") && name.endsWith("\"")) {
                name = name.substring(1, name.length() - 1);
            }
            return name;
        }
        
        // 如果没有尖括号，直接返回邮箱地址
        return emailAddress;
    }
    
    /**
     * 批量转换
     */
    public static List<MailAllFieldVo> convertList(List<EmailResponse> emailResponses) {
        if (CollUtil.isEmpty(emailResponses)) {
            return CollUtil.newArrayList();
        }
        
        return emailResponses.stream()
                .map(EmailResponseConverter::convert)
                .collect(Collectors.toList());
    }
}