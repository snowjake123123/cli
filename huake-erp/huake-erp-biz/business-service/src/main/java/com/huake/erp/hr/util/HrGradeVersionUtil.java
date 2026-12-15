package com.huake.erp.hr.util;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 职级版本号工具类
 *
 * @author lwk
 * @since 2026-06-23
 */
public final class HrGradeVersionUtil {

    private HrGradeVersionUtil() {
    }

    /**
     * 生成版本号
     * 格式：v{主版本}.{次版本}-{发布日期}
     * 递增规则：每次发布，次版本号+1
     * 进位规则：次版本号>9时，主版本号+1，次版本号归零
     *
     * @param currentVersion 当前版本号
     * @return 新版本号
     */
    public static String generateVersionCode(String versionPrefix, String currentVersion) {
        String today = new SimpleDateFormat("yyyyMMdd").format(new Date());
        if (currentVersion == null) {
            return versionPrefix + "1.0-" + today;
        }
        String[] parts = currentVersion.split("-");
        String versionPart = parts[0];
        String[] versionNums = versionPart.substring(1).split("\\.");
        int major = Integer.parseInt(versionNums[0]);
        int minor = Integer.parseInt(versionNums[1]);

        minor++;
        if (minor > 9) {
            major++;
            minor = 0;
        }

        return versionPrefix + major + "." + minor + "-" + today;
    }
}
