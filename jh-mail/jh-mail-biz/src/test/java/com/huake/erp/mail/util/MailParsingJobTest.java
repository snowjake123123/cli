package com.huake.erp.mail.util;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.sun.mail.imap.IMAPFolder;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import javax.mail.Message;
import javax.mail.Session;
import javax.mail.internet.MimeMessage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 从邮件服务器获取原始邮件，写入本地 .eml 文件，再读取并按 eml 解析验证
 *
 * @author 杨海生
 * @since 2025-9-8
 */
@Slf4j
class MailParsingJobTest {

    private static final String DEFAULT_FOLDER = "INBOX";
    private static final String OUTPUT_DIR = System.getProperty("user.dir") + "/target/test-eml";
    private static final String FILE_SUFFIX_EML = ".eml";

    @SneakyThrows
    @Test
    void fetchWriteReadParseEml() {
        MailConnectUtil.MailConnection connection = null;
        try {
            // 1) 连接邮件服务器并选取最新一封邮件
            connection = MailConnectUtil.createMailConnection(DEFAULT_FOLDER);
            IMAPFolder folder = connection.getFolder();
            int totalCount = folder.getMessageCount();
            Assertions.assertTrue(totalCount > 0, "INBOX 当前没有可用邮件");

            Message latestMsg = folder.getMessage(totalCount);

            // 构造最小解析所需的授权信息（用于服务端解析路径）
            MailAuthInfo authInfo = new MailAuthInfo();
            authInfo.setAccountId(IdWorker.getId());
            authInfo.setFolderFullName(DEFAULT_FOLDER);
            authInfo.setUser("test@example.com");
            authInfo.setFolderId(IdWorker.getId());
            authInfo.setFolderType(1);

            // 2) 使用服务端 Message 解析，得到基准值
            List<MailAllFieldVo> serverParsed = MailParsingJob.syncParseMsg(authInfo, folder, List.of(latestMsg));
            Assertions.assertEquals(1, serverParsed.size(), "服务端解析应返回 1 条结果");
            MailAllFieldVo serverVo = serverParsed.get(0);

            // 3) 写入本地 .eml 文件
            File dir = FileUtil.mkdir(OUTPUT_DIR);
            String emlName = "mail-" + IdUtil.fastSimpleUUID() + FILE_SUFFIX_EML;
            File emlFile = new File(dir, emlName);
            try (FileOutputStream fos = new FileOutputStream(emlFile)) {
                latestMsg.writeTo(fos);
            }
            log.info("已写出 EML 文件: {}", emlFile.getAbsolutePath());
            Assertions.assertTrue(emlFile.exists() && emlFile.length() > 0, ".eml 文件应成功写出并且不为空");

            // 4) 读取 .eml 并走新重载的 syncParseMsg（EML 解析入口复用）
            Properties props = new Properties();
            Session session = Session.getInstance(props);
            List<MailAllFieldVo> emlParsed;
            try (FileInputStream fis = new FileInputStream(emlFile)) {
                MimeMessage emlMsg = new MimeMessage(session, fis);
                emlParsed = MailParsingJob.syncParseMsg(authInfo, emlMsg);
            }
            Assertions.assertEquals(1, emlParsed.size(), "EML 解析应返回 1 条结果");
            MailAllFieldVo emlVo = emlParsed.get(0);

            // 5) 比较关键字段，确保 EML 解析与服务端解析一致（尽量全面）
            compareVo(serverVo, emlVo);
        } finally {
            if (connection != null) {
                connection.close();
            }
        }
    }

    @SneakyThrows
    @Test
    void fetchWriteReadParseEml1() {
//        MailConnectUtil.MailConnection connection = null;
        try {
            // 1) 连接邮件服务器并选取最新一封邮件
//            connection = MailConnectUtil.createMailConnection(DEFAULT_FOLDER);
//            IMAPFolder folder = connection.getFolder();
//            int totalCount = folder.getMessageCount();
//            Assertions.assertTrue(totalCount > 0, "INBOX 当前没有可用邮件");
//
//            Message latestMsg = folder.getMessage(totalCount);

            // 构造最小解析所需的授权信息（用于服务端解析路径）
            MailAuthInfo authInfo = new MailAuthInfo();
            authInfo.setAccountId(IdWorker.getId());
            authInfo.setFolderFullName(DEFAULT_FOLDER);
            authInfo.setUser("test@example.com");
            authInfo.setFolderId(IdWorker.getId());
            authInfo.setFolderType(1);

            // 2) 使用服务端 Message 解析，得到基准值
//            List<MailAllFieldVo> serverParsed = MailParsingJob.syncParseMsg(authInfo, folder, List.of(latestMsg));
//            Assertions.assertEquals(1, serverParsed.size(), "服务端解析应返回 1 条结果");
//            MailAllFieldVo serverVo = serverParsed.get(0);

            // 3) 写入本地 .eml 文件
//            File dir = FileUtil.mkdir(OUTPUT_DIR);
//            String emlName = "mail-" + IdUtil.fastSimpleUUID() + FILE_SUFFIX_EML;
//            File emlFile = new File("E:\\work\\eml\\Re.eml");
            File emlFile = new File("E:\\work\\大邮件发送\\测试内嵌图片.eml");
//            try (FileOutputStream fos = new FileOutputStream(emlFile)) {
//                latestMsg.writeTo(fos);
//            }
//            log.info("已写出 EML 文件: {}", emlFile.getAbsolutePath());
//            Assertions.assertTrue(emlFile.exists() && emlFile.length() > 0, ".eml 文件应成功写出并且不为空");

            // 4) 读取 .eml 并走新重载的 syncParseMsg（EML 解析入口复用）
            Properties props = new Properties();
            Session session = Session.getInstance(props);
            List<MailAllFieldVo> emlParsed;
            try (FileInputStream fis = new FileInputStream(emlFile)) {
                MimeMessage emlMsg = new MimeMessage(session, fis);
                emlParsed = MailParsingJob.syncParseMsg(authInfo, emlMsg);
                System.out.println("content:" + emlMsg.getContent());
            }
            Assertions.assertEquals(1, emlParsed.size(), "EML 解析应返回 1 条结果");
            MailAllFieldVo emlVo = emlParsed.get(0);

            // 5) 比较关键字段，确保 EML 解析与服务端解析一致（尽量全面）
//            compareVo(serverVo, emlVo);
            System.out.println(JSONUtil.toJsonPrettyStr(emlVo));

        } finally {
//            if (connection != null) {
//                connection.close();
//            }
        }
    }


    private void compareVo(MailAllFieldVo a, MailAllFieldVo b) {
        // 账户/文件夹/基础标识
        Assertions.assertEquals(a.getMessageId(), b.getMessageId(), "Message-ID 应一致");

        // 标题/地址/日期/优先级/回执
        Assertions.assertEquals(a.getSubject(), b.getSubject(), "主题应一致");
        Assertions.assertEquals(a.getFromAddress(), b.getFromAddress(), "发件人地址应一致");
        Assertions.assertEquals(a.getFromPerson(), b.getFromPerson(), "发件人昵称应一致");
        //Expected :1292258400 <1292258400@qq.com>
        //Actual   :1292258400@qq.com
        Assertions.assertEquals(a.getReceiveAddress(), b.getReceiveAddress(), "收件人应一致");
        Assertions.assertEquals(a.getCcAddress(), b.getCcAddress(), "抄送人应一致");
        Assertions.assertEquals(a.getBccAddress(), b.getBccAddress(), "密送人应一致");
        Assertions.assertEquals(a.getReplayTo(), b.getReplayTo(), "回复地址应一致");
        Assertions.assertEquals(a.getReferences(), b.getReferences(), "References 应一致");
        Assertions.assertEquals(a.getPriority(), b.getPriority(), "优先级应一致");
        Assertions.assertEquals(a.getIsReceiptSign(), b.getIsReceiptSign(), "是否需要回执应一致");

        // 时间与正文
        Assertions.assertEquals(a.getSendDate(), b.getSendDate(), "发送时间应一致");
        Assertions.assertEquals(a.getContent(), b.getContent(), "正文应一致");

        // 其它稳定字段
        Assertions.assertEquals(a.getIpAddress(), b.getIpAddress(), "IP 地址应一致");
        Assertions.assertEquals(a.getHasAttachment(), b.getHasAttachment(), "附件存在标识应一致");
        Assertions.assertEquals(a.getHasCidAttachment(), b.getHasCidAttachment(), "内联附件标识应一致");

        // 补充遗漏的字段对比
        // 注意：邮件大小可能不一致，因为IMAP和EML解析的大小计算方式不同
        // IMAP包含服务器元数据，EML只包含文件内容，所以跳过大小对比
        // Assertions.assertEquals(a.getMailSize(), b.getMailSize(), "邮件大小应一致");
        Assertions.assertEquals(a.getUniqueKey(), b.getUniqueKey(), "邮件唯一标识符应一致");

        // 附件明细（数量 + 文件名集合）
        final int TUPLE_IDX_OBJ_TYPE = 2;
        final int TUPLE_IDX_FILE_NAME = 3;
        long aAttachCount = a.getTuples().stream()
                .filter(t -> FileObjTypeEnum.MAIL_ATTACHMENT.getObjType().equals(t.get(TUPLE_IDX_OBJ_TYPE)))
                .count();
        long bAttachCount = b.getTuples().stream()
                .filter(t -> FileObjTypeEnum.MAIL_ATTACHMENT.getObjType().equals(t.get(TUPLE_IDX_OBJ_TYPE)))
                .count();
        Assertions.assertEquals(aAttachCount, bAttachCount, "附件数量应一致");

        Set<String> aAttachNames = a.getTuples().stream()
                .filter(t -> FileObjTypeEnum.MAIL_ATTACHMENT.getObjType().equals(t.get(TUPLE_IDX_OBJ_TYPE)))
                .map(t -> (String) t.get(TUPLE_IDX_FILE_NAME))
                .collect(Collectors.toSet());
        Set<String> bAttachNames = b.getTuples().stream()
                .filter(t -> FileObjTypeEnum.MAIL_ATTACHMENT.getObjType().equals(t.get(TUPLE_IDX_OBJ_TYPE)))
                .map(t -> (String) t.get(TUPLE_IDX_FILE_NAME))
                .collect(Collectors.toSet());
        Assertions.assertEquals(aAttachNames, bAttachNames, "附件文件名集合应一致");

        // 内联图片映射数量
        Assertions.assertEquals(
                a.getCidAttachment() == null ? 0 : a.getCidAttachment().size(),
                b.getCidAttachment() == null ? 0 : b.getCidAttachment().size(),
                "内联图片数量应一致");

        // 规避比较：uid/isSeen/mailSize/tuples（易受环境影响或本地 EML 不具备 Flags）
    }

}
