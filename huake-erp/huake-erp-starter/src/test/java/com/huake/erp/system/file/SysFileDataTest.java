package com.huake.erp.system.file;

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
 * @author xiaokang
 * @since 2024-07-25
 */
@Slf4j
public class SysFileDataTest {


    @Test
    public void test() throws IOException {


        long orgId = 1762389874142502912L;

        long tenantId = 1762389873983119360L;


        String fileSql = "INSERT INTO `sys_file`(`file_id`, `file_source_type`, `file_source`, `md5_code`, `file_size`, " +
                "`file_ext`, `file_path`, `file_storage_path`, `delete_flag`, `create_by`, `create_time`, `delete_by`, `delete_time`) " +
                "VALUES (%s, 'OSS', 0, '50fed4fa1d549de35fb0749fd9322267', '4.8KB', 'jpg', " +
                "'https://jiuhuo-dev.oss-cn-beijing.aliyuncs.com/1760164244302020608/1760164245476425728/PUBLIC_DOCUMENTS/50fed4fa1d549de35fb0749fd9322267.jpg', " +
                "'1760164244302020608/1760164245476425728/PUBLIC_DOCUMENTS/50fed4fa1d549de35fb0749fd9322267.jpg', 0, 1760183011642626049, '2024-07-30 00:00:00'," +
                " NULL, NULL);";


        String fileRelSql = "INSERT INTO `sys_file_related`(`id`, `file_id`, `obj_type`, `obj_id`, `obj_file_name`, `delete_flag`, `tenant_id`, `org_id`, `create_time`, " +
                "`biz_type`, `aux_id`, `aux_name`, `remarks`, `is_main`) " +
                "VALUES (%s, %s, 133, 1813864684986404866, '001.jpg', 0, " + tenantId + "," + orgId + ", '2024-07-30 00:00:00', NULL, NULL, NULL, NULL, NULL);";


        // 插入语句
        StringBuilder builder = new StringBuilder();

        int size = 500000;
        int aa = 1;
        for (int i = aa; i <= aa; i++) {
            FileWriter fileWriter = new FileWriter("D:\\home\\sys_file" + DateUtil.format(new Date(), DatePattern.CHINESE_DATE_TIME_PATTERN) + ".sql", true);
            for (int y = 0; y < size; y++) {
                long fileId = IdWorker.getId();
                long relId = IdWorker.getId();

                builder.append(String.format(fileSql, fileId)).append(StringPool.NEWLINE);
                builder.append(String.format(fileRelSql, relId, fileId)).append(StringPool.NEWLINE);
            }
            fileWriter.append(builder.toString());
            fileWriter.close();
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
