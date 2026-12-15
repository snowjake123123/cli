package com.huake.erp.mail;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.extra.mail.MailAccount;
import cn.hutool.extra.mail.MailUtil;
import com.huake.erp.mail.api.dto.MailSendDto;
import com.huake.erp.mail.util.RandomMailContentGenerator;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.MimeMessageHelper;

import javax.mail.MessagingException;
import javax.mail.Transport;
import javax.mail.internet.MimeMessage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * 批量随机邮件发送测试类
 *
 * @author xiaokang
 * @since 2025-08-14
 */
@Slf4j
public class BatchRandomMailSendTest {

    private static final String TEST_ATTACHMENT_PATH = "C:\\Users\\Administrator\\Pictures";


    // 邮件账号池配置 - 实际使用时建议移到配置文件
    private List<MailAccountConfig> accountConfigs = new ArrayList<>() {{
        add(new MailAccountConfig("chandao@ideerso.com", "Gqilu2022", "smtp.mxhichina.com", 465));
        add(new MailAccountConfig("jenkins@ideerso.com", "Gqilu2022", "smtp.mxhichina.com", 465));
        add(new MailAccountConfig("gitlab@ideerso.com", "Gqilu2022", "smtp.mxhichina.com", 465));
//        add(new MailAccountConfig("sunxk@263.net", "S123QAZ", "smtp.263.net", 465));
        add(new MailAccountConfig("18191251227@189.cn", "Yn@1Zw%4x@9Dg=9W", "smtp.189.cn", 465));
        add(new MailAccountConfig("qlqd2024@163.com", "UAJJHPBNDYWESTQN", "smtp.163.com", 465));
        add(new MailAccountConfig("nieyu0505001@163.com", "GYLWSFSYITXIYZET", "smtp.163.com", 465));
        add(new MailAccountConfig("ql_18629525990@sina.com", "11068283324950d0", "smtp.sina.com", 465));
        add(new MailAccountConfig("nieyu0505001@126.com", "SDNrrU3fXuNMz6aj", "smtp.126.com", 465));
        add(new MailAccountConfig("nieyu0505001@yeah.net", "LSPpKfNeGK5EirmT", "smtp.yeah.net", 465));
        add(new MailAccountConfig("13572541181@139.com", "fd3af731af593617af00", "smtp.139.com", 465));


//        add(new MailAccountConfig("jh18191251227@outlook.com", "jh369369", "smtp-mail.outlook.com", 587));
//        add(new MailAccountConfig("nieyu0505@outlook.com", "woaini19900505", "smtp-mail.outlook.com", 587));
    }};

    // 每个账号发送的邮件数量
    private final int emailsPerAccount = 100;

    /**
     * 多账号随机发送测试
     * 每个账号向其他所有账号发送指定数量的邮件
     */
    public void testMultiAccountRandomSend() {
        int totalSuccess = 0;
        int totalFailure = 0;

        // 每个账号发送指定数量的邮件
        for (int i = 0; i < emailsPerAccount; i++) {
            // 随机打乱账号顺序
            Collections.shuffle(accountConfigs);
            // 遍历每个发送账号
            for (MailAccountConfig senderConfig : accountConfigs) {
                log.info("开始处理发送账号: {}", senderConfig.getEmail());

                // 获取排除自身的目标账号列表
                List<String> targetEmails = accountConfigs.stream()
                        .map(MailAccountConfig::getEmail)
                        .filter(email -> !email.equals(senderConfig.getEmail()))
                        .collect(Collectors.toList());

                if (targetEmails.isEmpty()) {
                    log.warn("账号 {} 没有可发送的目标账号", senderConfig.getEmail());
                    continue;
                }

                // 创建发送账号的MailAccount
                MailAccount senderAccount = createMailAccount(senderConfig);

                try {
                    // 生成随机邮件内容
                    RandomMailContentGenerator.MailContent randomContent = RandomMailContentGenerator.generateRandomContent();

                    // 构建邮件发送DTO
                    MailSendDto mailSendDto = MailSendDto.builder()
                            .from(senderConfig.getEmail())
                            .to(targetEmails.toArray(String[]::new))
                            .subject(randomContent.getSubject())
                            .content(randomContent.getContent())
                            .mailAccount(senderAccount)
                            .build();

                    // 发送邮件（带重试）
                    boolean success = sendWithRetry(mailSendDto);

                    if (success) {
                        totalSuccess++;
                        log.info("发送成功 ({}/{}): {}", totalSuccess, (accountConfigs.size() * (accountConfigs.size() - 1) * emailsPerAccount),
                                senderConfig.getEmail());
                    } else {
                        totalFailure++;
                        log.warn("发送失败: {}", senderConfig.getEmail());
                    }
                } catch (Exception e) {
                    totalFailure++;
                    log.error("发送邮件时发生异常: {}", senderConfig.getEmail(), e);
                }
            }

            // 随机延迟60-2120秒
            int delaySeconds = 60 + new Random().nextInt(61);
            ThreadUtil.sleep(delaySeconds * 1000);
        }

        // 输出统计结果
        log.info("所有账号邮件发送完成！");
        log.info("总发送量: {}", totalSuccess + totalFailure);
        log.info("成功: {} 封", totalSuccess);
        log.info("失败: {} 封", totalFailure);
        log.info("成功率: {}%", (totalSuccess + totalFailure) > 0 ?
                (totalSuccess * 100 / (totalSuccess + totalFailure)) : 0);
    }

    /**
     * 创建邮件账户配置
     */
    private MailAccount createMailAccount(MailAccountConfig config) {
        MailAccount mailAccount = new MailAccount();
        mailAccount.setHost(config.getSmtpHost());
        mailAccount.setPort(config.getSmtpPort());
        mailAccount.setAuth(true);
        mailAccount.setFrom(config.getEmail());
        mailAccount.setUser(config.getEmail());
        mailAccount.setPass(config.getPassword());
        // 根据端口设置安全协议
        mailAccount.setSslEnable(config.getSmtpPort() == 465);
        mailAccount.setStarttlsEnable(config.getSmtpPort() == 587);
        return mailAccount;
    }

    /**
     * 带重试机制的邮件发送
     */
    private boolean sendWithRetry(MailSendDto mailSendDto) {
        for (int retry = 0; retry < 2; retry++) {
            try {
                MimeMessage mimeMessage = buildMsg(mailSendDto, mailSendDto.getMailAccount());
                Transport.send(mimeMessage);
                return true;
            } catch (Exception e) {
                log.warn("第{}次发送失败，将重试", retry + 1, e);
                if (retry < 2 - 1) {
                    // 指数退避策略
                    ThreadUtil.sleep(1000 * (retry + 1) * 2);
                }
            }
        }
        return false;
    }


    private MimeMessage buildMsg(MailSendDto mail, MailAccount mailAccount) throws MessagingException {
        MimeMessage message = new MimeMessage(MailUtil.getSession(mailAccount, false));
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(mail.getFrom());
        helper.setTo(mail.getTo());
        if (CharSequenceUtil.isNotBlank(mail.getReplyAddress())) {
            helper.setReplyTo(mail.getReplyAddress());
        }
        helper.setSubject(mail.getSubject());

        // 随机附件
        File randomAttachment = FileRandomPicker.pickOne(TEST_ATTACHMENT_PATH);
        if (randomAttachment != null) {
            helper.addAttachment(randomAttachment.getName(), randomAttachment);
            log.info("已添加随机附件: {}", randomAttachment.getAbsolutePath());
        }

        // 构建正文 + 内嵌图片
        String content = mail.getContent();
        File randomImage = FileRandomPicker.pickOne(TEST_ATTACHMENT_PATH);
        String cid = null;
        if (randomImage != null) {
            cid = "img" + System.currentTimeMillis();
            content += "<br><img src=\"cid:" + cid + "\"/>";
        }
        // 先设置正文
        helper.setText(content, true);
        // 再绑定内嵌图片
        if (randomImage != null) {
            helper.addInline(cid, randomImage);
            log.info("已添加随机内嵌图片: {}", randomImage.getAbsolutePath());
        }
        return message;
    }

    /**
     * 邮件账号配置类
     */
    @Data
    private static class MailAccountConfig {
        private String email;
        private String password;
        private String smtpHost;
        private int smtpPort;

        public MailAccountConfig(String email, String password, String smtpHost, int smtpPort) {
            this.email = email;
            this.password = password;
            this.smtpHost = smtpHost;
            this.smtpPort = smtpPort;
        }
    }
}
