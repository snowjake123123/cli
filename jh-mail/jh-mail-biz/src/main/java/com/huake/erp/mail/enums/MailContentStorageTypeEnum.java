package com.huake.erp.mail.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 邮件正文存储类型枚举
 *
 * @author 杨海生
 * @since 2026-01-21
 */
@Getter
@AllArgsConstructor
public enum MailContentStorageTypeEnum {

    /**
     * 数据库存储
     */
    DB(0, "数据库存储"),

    /**
     * OSS存储
     */
    OSS(1, "OSS存储");

    @EnumValue
    private final Integer code;
    private final String desc;

    /**
     * 判断是否为 OSS 存储
     */
    public static boolean isOss(Integer storageType) {
        return OSS.code.equals(storageType);
    }

    /**
     * 判断是否为 OSS 存储（枚举版本）
     */
    public static boolean isOss(MailContentStorageTypeEnum storageType) {
        return OSS.equals(storageType);
    }

    /**
     * 判断是否为 DB 存储
     */
    public static boolean isDb(Integer storageType) {
        return storageType == null || DB.code.equals(storageType);
    }

    /**
     * 根据code获取枚举
     */
    public static MailContentStorageTypeEnum getByCode(Integer code) {
        if (code == null) {
            return DB;
        }
        for (MailContentStorageTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return DB;
    }
}
