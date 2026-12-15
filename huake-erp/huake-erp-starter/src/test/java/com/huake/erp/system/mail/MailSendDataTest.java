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

/**
 * mail 数据测试
 *
 * @author heyangyang
 * @since 2024-02-20
 */
@Slf4j
public class MailSendDataTest {


    @Test
    public void test() throws IOException {

        long accountId = 1793819508578045954L;

        long orgId = 1770367944667602944L;

        long tenantId = 1770367944017485824L;

        String sendInfoSql = "INSERT INTO `mail_info`(`mail_id`, `account_id`, `message_id`, `uid`, `subject`, `from_address`, " +
                "`ip_address`, `receive_address`, `cc_address`, `bcc_address`, `send_date`, `replay_to`, `mail_size`, `priority`, " +
                "`is_seen`, `has_read`, `is_recycle`, `is_deal`, `send_status`, `is_deprecated`, `remarks`, " +
                "`red_flag`, `is_receipt_sign`, `has_attachment`, `is_draft`, `is_timed`, `delete_flag`, `create_by`, " +
                "`create_time`, `update_by`, `update_time`, `org_id`, `tenant_id`) " +
                "VALUES (%s, " + accountId + ", '<821032416.1.1708493531573@sunxk>', 34, '%s测试邮件，请忽略！', 'gitlab@ideerso.com', ''," +
                " 'chandao@ideerso.com', '', '', '%s', '', '858 B', '普通', 1, 0, 0, 0, 0, '', 0, 0, 0, 0, 0, 0, 0, 1760172864746348546," +
                " '2024-02-21 13:32:23', 1760172864746348546, '2024-02-21 13:32:23', " + orgId + ", " + tenantId + ");";


        String sendContentSql = "INSERT INTO `mail_content`(`mail_id`, `account_id`, `uid`, `content`, `delete_flag`, `org_id`, `tenant_id`) " +
                "VALUES (%s, " + accountId + ", '1595303722', '导入数据%S', 0, " + orgId + ", " + tenantId + ");";

        // 插入语句
        StringBuilder builder = new StringBuilder();

        String sendInfoDelSql = "delete from mail_info where mail_id = %s;";
        String sendContactDelSql = "delete from mail_content where mail_id = %s;";
        // 删除语句
        StringBuilder deleteBuilder = new StringBuilder();

        int size = 60000;
        int aa = 2;
        for (int i = aa; i <= aa; i++) {
            String dateFormat = DateUtil.format(new Date(), DatePattern.NORM_DATETIME_PATTERN);
            FileWriter fileWriter = new FileWriter("D:\\home\\mail_send" + accountId + ".sql", true);
            FileWriter fileWriterDel = new FileWriter("D:\\home\\mail_send_del" + accountId + ".sql", true);
            for (int y = 0; y < size; y++) {
                long infoId = IdWorker.getId();

                builder.append(String.format(sendInfoSql, infoId, RandomUtil.randomNumbers(6), dateFormat)).append(StringPool.NEWLINE);
                builder.append(String.format(sendContentSql, infoId, y + 1)).append(StringPool.NEWLINE);

                deleteBuilder.append(String.format(sendInfoDelSql, infoId)).append(StringPool.NEWLINE);
                deleteBuilder.append(String.format(sendContactDelSql, infoId)).append(StringPool.NEWLINE);
            }
            fileWriter.append(builder.toString());
            fileWriter.close();

            fileWriterDel.append(deleteBuilder.toString());
            fileWriterDel.close();
        }
    }


}
