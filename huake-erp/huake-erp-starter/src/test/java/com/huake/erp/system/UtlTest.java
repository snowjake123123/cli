package com.huake.erp.system;

import lombok.Getter;
import lombok.Setter;
import org.junit.Test;

import java.io.Serializable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author heyangyang
 * @since 2025-10-13
 */

@Getter
@Setter
public class UtlTest implements Serializable {




    @Test
    public void test(){
        // 测试用例
        System.out.println(extractDomainAndPath("https://www.baidu.com/s?wd=test")); // 输出：baidu.com/s?wd=test
        System.out.println(extractDomainAndPath("http://example.com:8080/path"));    // 输出：example.com:8080/path
        System.out.println(extractDomainAndPath("ftp://www.abc.co.uk"));             // 输出：abc.co.uk
        System.out.println(extractDomainAndPath("192.168.1.1:3000/api"));            // 输出：192.168.1.1:3000/api
        System.out.println(extractDomainAndPath("https://www.linkedin.com/company/rinnel-global-projects-pty-ltd/?originalSubdomain=za"));            // 输出：192.168.1.1:3000/api


    }

    private static final String URL_REGEX = "^(?:(?:https?|ftp):\\/\\/)?(?:www\\.)?([\\w.-]+|\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3})(:\\d+)?(\\/.*)?";
    private static final Pattern PATTERN = Pattern.compile(URL_REGEX);

    public static String extractDomainAndPath(String url) {
        Matcher matcher = PATTERN.matcher(url);
        if (matcher.matches()) {
            // 拼接域名和后续路径（处理可能为空的路径）
            String domain = matcher.group(1);
            String port = matcher.group(2) != null ? matcher.group(2) : "";
            String path = matcher.group(3) != null ? matcher.group(3) : "";
            return domain + port + path;
        }
        return null; // 不匹配的URL返回null
    }

}
