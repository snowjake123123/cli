package com.huake.erp.mail.util;

import java.util.Properties;

public class PropertiesUtil {

    public static Properties getMailProperties() {
        Properties properties = new Properties();
        Properties systemProperties = System.getProperties();

        systemProperties.stringPropertyNames().stream()
                .filter(key -> key.startsWith("mail.")) // 过滤条件
                .forEach(key -> {
                    // 将符合条件的放入新对象
                    properties.setProperty(key, systemProperties.getProperty(key));
                });

        return properties;
    }
}
