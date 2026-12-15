package com.huake.erp.system.redis;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.text.CharPool;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import io.netty.util.CharsetUtil;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;

import java.util.Arrays;

/**
 * TODO
 *
 * @author Liuzy
 * @since 2023-07-27
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@RunWith(SpringRunner.class)
@ActiveProfiles(value = "local")
public class RedisTest {
    String key = "common:sys_dict:sys_normal_disable";
    String key2 = "common:sys_dict:sys_job_status";

    @Test
    public void RedisS() {
        var str = RedisUtil.strGet(key2);
        System.out.println(str);
    }

    public static void main(String[] args) {
        String fileName = "1754934637369184258_2020-4-14　Vortex flowmeterspecificationsheet.pdf";
        System.out.println(formatFileName(fileName));
        // 字节数
        System.out.println(CharSequenceUtil.byteLength(fileName, CharsetUtil.UTF_8));
        // 字符数
        System.out.println(CharSequenceUtil.length(fileName));

        System.out.println(FileUtil.getSuffix(fileName));
        System.out.println(FileNameUtil.getSuffix(fileName));

        System.out.println(test(10, fileName));

        if (CharSequenceUtil.isNotEmpty(fileName) && CharSequenceUtil.length(fileName) > 8) {
            fileName = CharSequenceUtil.sub(fileName, 0, 8) + "...";
        }
        System.out.println(fileName);
    }


    private static String test(int n, String fileName) {
        byte[] bytes = fileName.getBytes(CharsetUtil.UTF_8);
        byte[] truncatedBytes = Arrays.copyOfRange(bytes, 0, n);
        String truncatedstring = new String(truncatedBytes);
        if (truncatedstring.contains("�")) {
            n--;
            return test(n, fileName);
        }
        return truncatedstring;
    }


    public static String formatFileName(String originalFilename) {
        // 获取文件后缀名
        String suffix = FileUtil.getSuffix(originalFilename);
        // 获取文件名长度
        int fileNameLength = originalFilename.length();
        // 去除文件名中的空格
        originalFilename = originalFilename.replace(" ", "");
//        originalFilename = originalFilename.replace("\\s", "");
//        originalFilename = originalFilename.replace("\r|\n", " ");
//        originalFilename = originalFilename.replace("\\r|\\n", "");
//        originalFilename = originalFilename.replace("[\\\\/:*?\"<>|]", "");
        originalFilename = originalFilename.replaceAll("[\\u00a0*|\\t*|　*| *| *|//s*]*", "");

        originalFilename = CharSequenceUtil.replaceChars(originalFilename, "\n\r", "");
        originalFilename = FileNameUtil.cleanInvalid(originalFilename);
        // 如果文件名长度超过默认文件名长度
        if (fileNameLength > 100) {
            // 去除文件名中的后缀名
            originalFilename = originalFilename.replace(CharPool.DOT + suffix, "");
            // 保留默认文件名长度，并添加后缀名
            originalFilename = originalFilename.substring(0, 100) + CharPool.DOT + suffix;
        }
        return originalFilename;
    }
}
