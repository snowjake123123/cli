package com.huake.erp.i18n.file;

import com.alibaba.excel.EasyExcel;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.model.base.msg.ErrorCodeChecker;
import org.apache.commons.compress.utils.Lists;
import org.junit.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * 获取中英文信息对照表
 *
 * @author heyangyang
 * @since 2025-10-10
 */

public class ShowMessageInfoTest {

    // 配置你要读取的 properties 文件路径（classpath 下）
    private static final List<String> PROPERTY_ZH_FILES = Arrays.asList(
            "i18n/business/crm.properties",
            "i18n/business/sys.properties",
            "i18n/bill_type.properties",
            "i18n/common.properties",
            "i18n/messages.properties"
    );

    // 配置你要读取的 properties 文件路径（classpath 下）
//    private static final List<String> PROPERTY_EN_FILES = Arrays.asList(
//            "i18n/business/crm_en.properties",
//            "i18n/business/sys_en.properties",
//            "i18n/bill_type_en.properties",
//            "i18n/common_en.properties",
//            "i18n/messages_en.properties"
//    );


    /**
     * 读取内容
     *
     * @throws IOException 读取文件异常
     */
    @Test
    public void showInfo() throws IOException {

        List<String> zhFiles = Lists.newArrayList();
        zhFiles.addAll(PROPERTY_ZH_FILES);
        for (String basename : ErrorCodeChecker.messageBasenames()) {
            String path = basename + ".properties";
            if (!zhFiles.contains(path)) {
                zhFiles.add(path);
            }
        }
        List<String> PROPERTY_EN_FILES = Lists.newArrayList();
        for (String zhPath : zhFiles) {
            String[] split = zhPath.split("\\.");
            String enName = split[0] + "_en.";
            PROPERTY_EN_FILES.add(enName + split[1]);
        }

        JSONArray fillData = new JSONArray();
        for (int i = 0; i < zhFiles.size(); i++) {
            String zhPath = zhFiles.get(i);
            String enPath = PROPERTY_EN_FILES.get(i);

            Map<String, String> zhPropertiesMap = readAllProperties(zhPath);
            Map<String, String> enPropertiesMap = readAllProperties(enPath);
            for (Map.Entry<String, String> entry : zhPropertiesMap.entrySet()) {
                String key = entry.getKey();
                String zhValue = entry.getValue();
                String enValue = enPropertiesMap.get(key);
                JSONObject object = new JSONObject();
                object.put("code", key);
                object.put("zh", zhValue);
                object.put("en", enValue);
                fillData.add(object);
//                System.out.println("key=" + key + " zhValue=" + zhValue + " enValue=" + enValue);
            }
        }

        // 修改模板文件路径为正确的classpath路径
        String templateFileName = "templates/properties_info.xlsx";
        String outputFileName = "/1111111111111" + System.currentTimeMillis() + ".xlsx";

        // 执行填充写入
        ClassPathResource templateResource = new ClassPathResource(templateFileName);
        EasyExcel.write(outputFileName)
                .withTemplate(templateResource.getInputStream())
                .sheet()
                .doFill(fillData);

    }


    /**
     * 读取classpath下指定properties文件的所有内容
     *
     * @param filePath 文件路径（如：i18n/user_zh.properties）
     * @return 所有键值对（key=配置键，value=配置值）
     */
    public static Map<String, String> readAllProperties(String filePath) throws IOException {
        // 加载classpath下的资源文件
        ClassPathResource resource = new ClassPathResource(filePath);
        // 按UTF-8编码读取（避免中文乱码）
        try (InputStreamReader reader = new InputStreamReader(
                resource.getInputStream(), StandardCharsets.UTF_8)) {

            Properties properties = new Properties();
            properties.load(reader); // 加载所有内容

            // 转换为Map（Properties继承Hashtable，需手动转换）
            Map<String, String> result = new HashMap<>();
            for (String key : properties.stringPropertyNames()) {
                result.put(key, properties.getProperty(key));
            }
            return result;
        }
    }
}
