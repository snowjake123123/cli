package com.huake.erp.mail.folder;

import cn.hutool.core.builder.Builder;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.IORuntimeException;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.mail.GlobalMailAccount;
import cn.hutool.extra.mail.InternalMailUtil;
import cn.hutool.extra.mail.MailAccount;
import cn.hutool.extra.mail.MailException;
import cn.hutool.extra.mail.MailUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.service.ProxyService;
import com.huake.erp.model.system.vo.resp.SysObjFileRelVo;
import lombok.extern.slf4j.Slf4j;

import javax.activation.DataHandler;
import javax.activation.DataSource;
import javax.activation.FileDataSource;
import javax.mail.Address;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.SendFailedException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.internet.MimeUtility;
import javax.mail.util.ByteArrayDataSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.Serial;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.Date;
import java.util.List;
import java.util.Properties;

/**
 * 邮件发送客户端
 *
 * @author looly
 * @since 3.2.0
 */
@Slf4j
public class Mail implements Builder<MimeMessage> {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 邮箱帐户信息以及一些客户端配置信息
     */
    private final MailAccount mailAccount;
    /**
     * 附件的混合部分
     */
    private final Multipart multipart = new MimeMultipart();
    /**
     * 正文、和图片的混合部分
     */
    private final Multipart contentMultipart = new MimeMultipart();
    /**
     * 收件人列表
     */
    private String[] tos;
    /**
     * 抄送人列表（carbon copy）
     */
    private String[] ccs;
    /**
     * 密送人列表（blind carbon copy）
     */
    private String[] bccs;
    /**
     * 回复地址(reply-to)
     */
    private String[] reply;
    /**
     * 标题
     */
    private String title;
    /**
     * 内容
     */
    private String content;
    /**
     * 是否为HTML
     */
    private boolean isHtml;
    /**
     * 是否需要回执
     */
    private boolean isReceiptSign = false;
    /**
     * 是否使用全局会话，默认为false
     */
    private boolean useGlobalSession = false;

    /**
     * debug输出位置，可以自定义debug日志
     */
    private PrintStream debugOutput;
    /**
     * Reference 信息
     */
    private String reference;
    /**
     * 紧急程度
     */
    private String priority;

    /**
     * 构造，使用全局邮件帐户
     */
    public Mail() {
        this(GlobalMailAccount.INSTANCE.getAccount());
    }

    /**
     * 构造
     *
     * @param mailAccount 邮件帐户，如果为null使用默认配置文件的全局邮件配置
     */
    public Mail(MailAccount mailAccount) {
        mailAccount = (null != mailAccount) ? mailAccount : GlobalMailAccount.INSTANCE.getAccount();
        this.mailAccount = mailAccount.defaultIfEmpty();
    }

    /**
     * 创建邮件客户端
     *
     * @param mailAccount 邮件帐号
     * @return Mail
     */
    public static Mail create(MailAccount mailAccount) {
        return new Mail(mailAccount);
    }

    // --------------------------------------------------------------- Constructor start

    /**
     * 创建邮件客户端，使用全局邮件帐户
     *
     * @return Mail
     */
    public static Mail create() {
        return new Mail();
    }

    public void setReference(String reference) {
        this.reference = reference;
    }
    // --------------------------------------------------------------- Constructor end

    // --------------------------------------------------------------- Getters and Setters start

    /**
     * 设置收件人
     *
     * @param tos 收件人列表
     * @return this
     * @see #setTos(String...)
     */
    public Mail to(String... tos) {
        return setTos(tos);
    }

    /**
     * 设置多个收件人
     *
     * @param tos 收件人列表
     * @return this
     */
    public Mail setTos(String... tos) {
        this.tos = tos;
        return this;
    }

    /**
     * 设置邮件紧急度
     *
     * @param priority 收件人列表
     * @return this
     */
    public Mail setPriority(String priority) {
        this.priority = priority;
        return this;
    }

    /**
     * 设置多个抄送人（carbon copy）
     *
     * @param ccs 抄送人列表
     * @return this
     * @since 4.0.3
     */
    public Mail setCcs(String... ccs) {
        this.ccs = ccs;
        return this;
    }

    /**
     * 设置多个密送人（blind carbon copy）
     *
     * @param bccs 密送人列表
     * @return this
     * @since 4.0.3
     */
    public Mail setBccs(String... bccs) {
        this.bccs = bccs;
        return this;
    }

    public boolean getIsReceiptSign() {
        return isReceiptSign;
    }

    public void setIsReceiptSign(boolean isReceiptSign) {
        this.isReceiptSign = isReceiptSign;
    }

    /**
     * 设置多个回复地址(reply-to)
     *
     * @param reply 回复地址(reply-to)列表
     * @return this
     * @since 4.6.0
     */
    public Mail setReply(String... reply) {
        this.reply = reply;
        return this;
    }

    /**
     * 设置标题
     *
     * @param title 标题
     * @return this
     */
    public Mail setTitle(String title) {
        this.title = title;
        return this;
    }

    /**
     * 设置正文<br>
     * 正文可以是普通文本也可以是HTML（默认普通文本），可以通过调用{@link #setHtml(boolean)} 设置是否为HTML
     *
     * @param content 正文
     * @return this
     */
    public Mail setContent(String content) {
        this.content = content;
        return this;
    }

    /**
     * 设置是否是HTML
     *
     * @param isHtml 是否为HTML
     * @return this
     */
    public Mail setHtml(boolean isHtml) {
        this.isHtml = isHtml;
        return this;
    }

    /**
     * 设置正文
     *
     * @param content 正文内容
     * @param isHtml  是否为HTML
     * @return this
     */
    public Mail setContent(String content, boolean isHtml) {
        setContent(content);
        return setHtml(isHtml);
    }


    /**
     * 增加附件或图片，附件使用{@link DataSource} 形式表示，可以使用{@link FileDataSource}包装文件表示文件附件
     *
     * @param sysFiles 附件列表
     * @return 当前邮件对象
     * @throws ServiceException 附件读取或组装失败，禁止继续发送
     * @since 4.0.9
     */
    public Mail setSysFiles(List<SysObjFileRelVo> sysFiles) {
        if (CollUtil.isEmpty(sysFiles)) {
            return this;
        }
        final Charset charset = this.mailAccount.getCharset();
        MimeBodyPart bodyPart;
        String nameEncoded;
        for (SysObjFileRelVo sysFile : sysFiles) {
            try {
                bodyPart = new MimeBodyPart();
                // getFilePath 已按原始存储 Key 编码，重复编码会把 %20 变为 %2520。
                try (InputStream inputStream = new URL(sysFile.getFilePath()).openStream()) {
                    DataSource source = new ByteArrayDataSource(inputStream, "application/octet-stream");
                    bodyPart.setDataHandler(new DataHandler(source));
                }
                nameEncoded = sysFile.getFileRealName();
                if (this.mailAccount.isEncodefilename() && CharSequenceUtil.isNotBlank(nameEncoded)) {
                    nameEncoded = InternalMailUtil.encodeText(nameEncoded, charset);
                }
                // 普通附件文件名
                if (CharSequenceUtil.isBlank(nameEncoded)) {
                    nameEncoded = "";
                }
                bodyPart.setFileName(nameEncoded);
                this.multipart.addBodyPart(bodyPart);
            } catch (MessagingException | IOException e) {
                log.error("mail attachment preparation failed fileId={} filePath={}",
                        sysFile.getFileId(), sysFile.getFilePath(), e);
                throw new ServiceException(MailErrorCode.MAIL_ATTACHMENT_READ_FAILED);
            }
        }
        return this;
    }

    /**
     * 增加附件或图片，附件使用{@link DataSource} 形式表示，可以使用{@link FileDataSource}包装文件表示文件附件
     *
     * @param attachments 附件列表
     * @return this
     * @since 4.0.9
     */
    public Mail setInlineImg(DataSource... attachments) {
        if (ArrayUtil.isNotEmpty(attachments)) {
            final Charset charset = this.mailAccount.getCharset();
            MimeBodyPart bodyPart;
            String nameEncoded;
            try {
                for (DataSource attachment : attachments) {
                    bodyPart = new MimeBodyPart();
                    bodyPart.setDataHandler(new DataHandler(attachment));
                    nameEncoded = attachment.getName();
                    if (this.mailAccount.isEncodefilename()) {
                        nameEncoded = InternalMailUtil.encodeText(nameEncoded, charset);
                    }
                    // 普通附件文件名
                    bodyPart.setFileName(nameEncoded);
                    if (CharSequenceUtil.startWith(attachment.getContentType(), "image/")) {
                        // 图片附件，用于正文中引用图片
                        // 确保 Content-ID 格式正确
                        bodyPart.setContentID("<" + nameEncoded + ">");
                        // 设置 Content-Disposition 为 inline
                        bodyPart.setHeader("Content-Disposition", "inline; filename=\"" + nameEncoded + "\"");
                        // 设置 Content-Type
                        bodyPart.setHeader("Content-Type", attachment.getContentType() + "; name=\"" + nameEncoded + "\"");
                    }
                    this.contentMultipart.addBodyPart(bodyPart);
                }
            } catch (MessagingException e) {
                throw new MailException(e);
            }
        }
        return this;
    }


    /**
     * 增加图片，图片的键对应到邮件模板中的占位字符串
     *
     * @param cid         图片与占位符，占位符格式为cid:${cid}
     * @param imageStream 图片流，不关闭
     * @param contentType 图片类型，null赋值默认的"image/jpeg"
     * @return this
     * @since 4.6.3
     */
    public Mail addImage(String cid, InputStream imageStream, String contentType) {
        ByteArrayDataSource imgSource;
        try {
            imgSource = new ByteArrayDataSource(imageStream, ObjectUtil.defaultIfNull(contentType, "image/jpeg"));
            imageStream.reset();
        } catch (IOException e) {
            throw new IORuntimeException(e);
        }
        imgSource.setName(cid);
        return setInlineImg(imgSource);
    }


    /**
     * 设置字符集编码
     *
     * @param charset 字符集编码
     * @return this
     * @see MailAccount#setCharset(Charset)
     */
    public Mail setCharset(Charset charset) {
        this.mailAccount.setCharset(charset);
        return this;
    }

    /**
     * 设置是否使用全局会话，默认为true
     *
     * @param isUseGlobalSession 是否使用全局会话，默认为true
     * @return this
     * @since 4.0.2
     */
    public Mail setUseGlobalSession(boolean isUseGlobalSession) {
        this.useGlobalSession = isUseGlobalSession;
        return this;
    }

    /**
     * 设置debug输出位置，可以自定义debug日志
     *
     * @param debugOutput debug输出位置
     * @return this
     * @since 5.5.6
     */
    public Mail setDebugOutput(PrintStream debugOutput) {
        this.debugOutput = debugOutput;
        return this;
    }
    // --------------------------------------------------------------- Getters and Setters end

    @Override
    public MimeMessage build() {
        try {
            return buildMsg();
        } catch (MessagingException e) {
            throw new MailException(e);
        }
    }

    /**
     * 发送
     *
     * @return message-id
     * @throws MailException 邮件发送异常
     */
    public String send() throws MailException {
        try {
            return doSend();
        } catch (MessagingException e) {
            if (e instanceof SendFailedException) {
                // 当地址无效时，显示更加详细的无效地址信息
                final Address[] invalidAddresses = ((SendFailedException) e).getInvalidAddresses();
                final String msg = StrUtil.format("Invalid Addresses: {}", ArrayUtil.toString(invalidAddresses));
                throw new MailException(msg, e);
            }
            throw new MailException(e);
        }
    }

    // --------------------------------------------------------------- Private method start

    /**
     * 执行发送
     *
     * @return message-id
     * @throws MessagingException 发送异常
     */
    private String doSend() throws MessagingException {
        final MimeMessage mimeMessage = buildMsg();
        // 邮件可能在队列或限流中等待，物理发送前刷新 Date，避免邮件头早于实际发送时间。
        mimeMessage.setSentDate(new Date());
        Transport.send(mimeMessage);
        return mimeMessage.getMessageID();
    }

    /**
     * 执行发送
     *
     * @return message-id
     * @throws MessagingException 发送异常
     */
    public String doSend(final MimeMessage mimeMessage) throws MessagingException {
        // 每次 SMTP 尝试前刷新 Date，避免邮件头包含前序重试等待时间。
        mimeMessage.setSentDate(new Date());
        Transport.send(mimeMessage);
        return mimeMessage.getMessageID();
    }

    /**
     * 构建消息
     *
     * @return {@link MimeMessage}消息
     * @throws MessagingException 消息异常
     */
    public MimeMessage buildMsg() throws MessagingException {
        final Charset charset = this.mailAccount.getCharset();
        final MimeMessage msg = new MimeMessage(getSession());
        // 发件人
        final String from = this.mailAccount.getFrom();
        if (StrUtil.isEmpty(from)) {
            // 用户未提供发送方，则从Session中自动获取
            msg.setFrom();
        } else {
            msg.setFrom(InternalMailUtil.parseFirstAddress(from, charset));
        }
        // 标题
        msg.setSubject(this.title, (null == charset) ? null : charset.name());
        // 内容和附件
        msg.setContent(buildContent(charset));
        // 收件人
        msg.setRecipients(MimeMessage.RecipientType.TO, InternalMailUtil.parseAddressFromStrs(this.tos, charset));
        // 抄送人
        if (ArrayUtil.isNotEmpty(this.ccs)) {
            msg.setRecipients(MimeMessage.RecipientType.CC, InternalMailUtil.parseAddressFromStrs(this.ccs, charset));
        }
        // 密送人
        if (ArrayUtil.isNotEmpty(this.bccs)) {
            msg.setRecipients(MimeMessage.RecipientType.BCC, InternalMailUtil.parseAddressFromStrs(this.bccs, charset));
        }
        // 回复地址(reply-to)
        if (ArrayUtil.isNotEmpty(this.reply)) {
            msg.setReplyTo(InternalMailUtil.parseAddressFromStrs(this.reply, charset));
        }
        // 回执标识
        if (isReceiptSign) {
            msg.addHeader("Disposition-Notification-To", from);
        }
        msg.addHeader("References", this.reference);
        msg.addHeader("X-Priority", this.priority);
        return msg;
    }

    /**
     * 构建邮件信息主体
     *
     * @param charset 编码，{@code null}则使用{@link MimeUtility#getDefaultJavaCharset()}
     * @return 邮件信息主体
     * @throws MessagingException 消息异常
     */
    private Multipart buildContent(Charset charset) throws MessagingException {
        // 最外层容器：混合正文和附件
        Multipart rootMultipart = new MimeMultipart("mixed");

        // 创建related容器用于存放HTML正文和内嵌图片
        Multipart relatedMultipart = new MimeMultipart("related");

        // 添加HTML正文
        MimeBodyPart htmlBody = new MimeBodyPart();
        htmlBody.setContent(content, "text/html; charset=" + charset.name());
        relatedMultipart.addBodyPart(htmlBody);

        // 添加所有内嵌图片（从contentMultipart获取）
        for (int i = 0; i < contentMultipart.getCount(); i++) {
            relatedMultipart.addBodyPart(contentMultipart.getBodyPart(i));
        }

        // 将related容器作为第一个部分添加到root
        MimeBodyPart relatedPart = new MimeBodyPart();
        relatedPart.setContent(relatedMultipart);
        rootMultipart.addBodyPart(relatedPart);

        // 添加所有普通附件（从multipart获取）
        for (int i = 0; i < multipart.getCount(); i++) {
            rootMultipart.addBodyPart(multipart.getBodyPart(i));
        }

        return rootMultipart;
    }

    /**
     * 获取默认邮件会话<br>
     * 如果为全局单例的会话，则全局只允许一个邮件帐号，否则每次发送邮件会新建一个新的会话
     *
     * @return 邮件会话 {@link Session}
     */
    private Session getSession() {

        Properties proxyProperties = ProxyService.getProxyProperties(mailAccount.getHost(), "smtp");
        if (proxyProperties != null) {
            proxyProperties.forEach((key, value) -> {
                this.mailAccount.setCustomProperty(String.valueOf(key), value);
            });
        }

        final Session session = MailUtil.getSession(this.mailAccount, this.useGlobalSession);

        if (null != this.debugOutput) {
            session.setDebugOut(debugOutput);
        }

        return session;
    }
    // --------------------------------------------------------------- Private method end
}
