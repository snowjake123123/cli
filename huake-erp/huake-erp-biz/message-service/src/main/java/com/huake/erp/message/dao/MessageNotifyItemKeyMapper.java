package com.huake.erp.message.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.message.entity.MessageNotifyItemKey;
import org.apache.ibatis.annotations.Mapper;

/**
 * 消息通知配置项与消息Key映射数据库访问层（平台表，忽略租户插件）
 *
 * @author kian
 * @since 2026-10-27
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MessageNotifyItemKeyMapper extends BaseMapper<MessageNotifyItemKey> {
}
