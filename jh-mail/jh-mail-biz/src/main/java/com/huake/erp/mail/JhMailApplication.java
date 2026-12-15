package com.huake.erp.mail;

import com.huake.erp.common.feign.annotation.EnableErpFeignClients;
import com.huake.erp.mail.util.MailTermConstants;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @author 杨海生
 * @since 2025年7月3日
 * <p>
 * 邮件服务
 */
@EnableErpFeignClients
@EnableDiscoveryClient
@EnableAspectJAutoProxy(proxyTargetClass = true)
@EnableScheduling
@SpringBootApplication(scanBasePackages = {"com.huake.erp"})
public class JhMailApplication {
    public static void main(String[] args) {
        // 邮件附件过长时不截取 默认超过60会截取 截取后会导致附件名称乱码
        System.getProperties().setProperty(MailTermConstants.SPLIT_LONG_PARAMS, "false");
        System.setProperty("mail.mime.base64.ignoreerrors", "true");
        // 兼容旧版 Apple Mail 的不规范附件文件名编码 bug
        System.setProperty("mail.mime.applefilenames", "true");
        // mail.mime.multipart.allowempty 默认为false 如果改为true 如果文件不存在，则不会报错 但是发送出去的邮件不带附件 慎改
        // System.setProperty("mail.mime.multipart.allowempty", "true");

        SpringApplication.run(JhMailApplication.class, args);
    }
}
