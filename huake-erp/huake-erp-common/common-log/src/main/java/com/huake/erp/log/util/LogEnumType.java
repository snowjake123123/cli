package com.huake.erp.log.util;

import lombok.Getter;

/**
 * 日志类型枚举
 *
 * @author Liuzy
 * @since 2022-12-29
 */
@Getter
public enum LogEnumType {

    /**
     * 增加数据操作
     */
    INSERT("INSERT", "增加数据"),
    /**
     * 修改数据
     */
    UPDATE("UPDATE", "修改数据"),
    ERROR("ERROR", "错误日志"),
    DEL("DEL", "删除数据"),
    LOGIN("LOGIN", "登录"),
    DOWNLOAD("DOWNLOAD", "下载数据"),
    /**
     * 查询数据
     */
    QUERY("QUERY", "查询数据"),
    UPSERT("UPSERT", "新增或修改数据");


    private final String type;
    private final String description;

    LogEnumType(String type, String description) {
        this.type = type;
        this.description = description;
    }

}
