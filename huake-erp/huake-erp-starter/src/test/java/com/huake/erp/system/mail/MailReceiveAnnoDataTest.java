package com.huake.erp.system.mail;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;

import java.io.FileWriter;
import java.io.IOException;
import java.util.Date;
import java.util.Random;

/**
 * mail 数据测试
 *
 * @author heyangyang
 * @since 2024-02-20
 */
@Slf4j
public class MailReceiveAnnoDataTest {


    @Test
    public void test() throws IOException {

        long accountId = 1793819508578045954L;

        long orgId = 1770367944667602944L;

        long tenantId = 1770367944017485824L;

        String receiveInfoSql = "INSERT INTO `mail_info`(`mail_id`, `account_id`, `message_id`, `uid`, `subject`," +
                " `from_person`, `from_address`, `ip_address`, `receive_address`, `cc_address`, `bcc_address`, `send_date`," +
                " `replay_to`, `is_replay`, `mail_size`, `priority`, `is_seen`, `seen_time`, `is_receipt_sign`, `is_receipt`, " +
                "`red_flag`, `has_attachment`, `delete_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `org_id`,  " +
                "`tenant_id`, `is_deal`, `is_recycle`, `is_deprecated`, `is_dispense`, `remarks`) " +
                "VALUES (%s, " + accountId + ", '<1515392450.5895544.1708420110174.JavaMail.mail@service.netease.com>', " +
                "'1595303733', '%s导入测试邮件' , " +
                "'网易邮件中心', 'mail@service.netease.com', '10.47.73.197', 'abelhe1200@163.com', '', '', " +
                "'%s', '', b'0', '60.72 KB', '普通', b'1', NULL, b'0', b'0', b'0', b'0', 0, " +
                "1722435344192937986, '%s', 1722435344192937986, '%s', " + orgId + ", " + tenantId + ", b'0', b'0', b'0', b'0', NULL);";

        String receiveContentSql = "INSERT INTO `mail_content`(`mail_id`, `account_id`, `uid`, `content`, `delete_flag`, `org_id`, `tenant_id`)" +
                " VALUES (%s, " + accountId + ", '1595303722', '导入数据%S', 0, " + orgId + ", " + tenantId + ");";

        // 插入语句
        StringBuilder builder = new StringBuilder();

        String receiveInfoDelSql = "delete from mail_info where mail_id = %s;";
        String receiveContactDelSql = "delete from mail_content where mail_id = %s;";
        // 删除语句
        StringBuilder deleteBuilder = new StringBuilder();

        int size = 50000;
        int aa = 2;
        for (int i = aa; i <= aa; i++) {
            String dateFormat = DateUtil.format(new Date(), DatePattern.NORM_DATETIME_PATTERN);
            FileWriter fileWriter = new FileWriter("D:\\home\\mail_receive" + accountId + ".sql", true);
            FileWriter fileWriterDel = new FileWriter("D:\\home\\mail_receive_del" + accountId + ".sql", true);
            for (int y = 0; y < size; y++) {
//                log.info("执行到第{}批次,第{}条数据了", i, y);
                long mailId = IdWorker.getId();

                builder.append(String.format(receiveInfoSql, mailId, RandomUtil.randomNumbers(6), dateFormat, dateFormat, dateFormat)).append(StringPool.NEWLINE);
                builder.append(String.format(receiveContentSql, mailId, y + 1)).append(StringPool.NEWLINE);

                deleteBuilder.append(String.format(receiveInfoDelSql, mailId)).append(StringPool.NEWLINE);
                deleteBuilder.append(String.format(receiveContactDelSql, mailId)).append(StringPool.NEWLINE);
            }
            fileWriter.append(builder.toString());
            fileWriter.close();

            fileWriterDel.append(deleteBuilder.toString());
            fileWriterDel.close();
            log.info("执行结束");
        }
    }


    public static void main(String[] args) {
        StringBuilder chineseName = new StringBuilder();
        // Unicode范围：4e00-9fa5 是中文字符的范围
        int unicodeStart = 0x4e00;
        int unicodeEnd = 0x9fa5;
        Random random = new Random();
        //参数控制生成名字的长度（2个字/3个字）
        for (int i = 0; i < random.nextInt(2) + 30; i++) {
            // 生成随机中文字符
            char randomChar = (char) (unicodeStart + random.nextInt(unicodeEnd - unicodeStart + 1));
            chineseName.append(randomChar);
        }

        System.out.println(chineseName);
        System.out.println(RandomUtil.randomChinese());
        System.out.println(RandomUtil.randomLong());
    }

}
