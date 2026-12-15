package com.huake.erp.mail.parse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.mail.vo.MailAllFieldVo;

/**
 * EmailResponse转换示例
 *
 * @author system
 * @since 2024-01-16
 */
public class ConverterExample {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 从JSON字符串转换为MailAllFieldVo
     *
     * @param jsonResponse _parse_email返回的JSON字符串
     * @return MailAllFieldVo对象
     */
    public static MailAllFieldVo fromJsonToMailVo(String jsonResponse) {
        try {
            // 1. 将JSON字符串反序列化为EmailResponse对象
            EmailResponse emailResponse = objectMapper.readValue(jsonResponse, EmailResponse.class);
            
            // 2. 使用转换器转换为MailAllFieldVo
            return EmailResponseConverter.convert(emailResponse);
            
        } catch (Exception e) {
            throw new RuntimeException("转换邮件响应失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 直接从EmailResponse对象转换
     *
     * @param emailResponse EmailResponse对象
     * @return MailAllFieldVo对象
     */
    public static MailAllFieldVo fromEmailResponseToMailVo(EmailResponse emailResponse) {
        return EmailResponseConverter.convert(emailResponse);
    }
    
    /**
     * 使用示例
     */
    public static void main(String[] args) {
        // 示例1: 从JSON字符串转换
        String jsonResponse = "{\"subject\":\"测试邮件\",\"from_\":[\"sender@example.com\"],\"to\":[\"receiver@example.com\"]}";
        MailAllFieldVo mailVo1 = fromJsonToMailVo(jsonResponse);
        System.out.println("转换结果1: " + mailVo1.getSubject());
        
        // 示例2: 从EmailResponse对象转换
        EmailResponse emailResponse = new EmailResponse();
        emailResponse.setSubject("另一个测试邮件");
        emailResponse.getFrom().add("another@example.com");
        
        MailAllFieldVo mailVo2 = fromEmailResponseToMailVo(emailResponse);
        System.out.println("转换结果2: " + mailVo2.getSubject());
    }
}