package com.huake.erp.common.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.handler.TableNameHandler;
import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 修改记录动态表名处理器
 *
 * @author kimi
 * @since 2023-02-21
 **/
@Component
@Slf4j
public class MybatisEditRecordTableNameHandler implements TableNameHandler {
    /**
     * 需要分的表
     */
    private static final List<String> EDIT_RECORD_TABLE = Lists.newArrayList("contact_record", "edit_record");
    /**
     * 前缀，每个请求线程维护一个数据，避免多线程数据冲突。所以使用ThreadLocal
     */
    private static final ThreadLocal<String> PREFIX = new ThreadLocal<>();


    /**
     * @param prefix 设置请求线程的前缀
     */
    public static void setTablePrefix(String prefix) {
        PREFIX.set(prefix);
    }


    /**
     * 设置数据库前缀 前提是同一实例的不同schema
     *
     * @param prefix
     */
    public static void setPrefixWithSchema(String prefix) {
        if (CharSequenceUtil.isNotBlank(prefix)) {
            prefix = prefix.replace(".", "`");
            if (!prefix.startsWith("`")) {
                prefix = "`" + prefix;
            }
            if (!prefix.endsWith("`")) {
                prefix = prefix + "`";
            }
            PREFIX.set(prefix + ".");
        }
    }

    @Override
    public String dynamicTableName(String sql, String tableName) {
        // 获取前缀
        try {
            String prefix = PREFIX.get();
            if (CharSequenceUtil.isBlank(prefix)) {
                return tableName;
            }
            // 判断前缀非空及过滤操作表名
            if (CollUtil.contains(EDIT_RECORD_TABLE, tableName)) {
                // 拼接表名
                return prefix + tableName;
            }
            //放行
            return prefix + tableName;
        } finally {
            // 清空本次设定的前缀
            PREFIX.remove();
        }
    }
}
