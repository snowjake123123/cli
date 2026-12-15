package com.huake.erp.message.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.message.vo.DelayedMessagePush;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-19
 */
@Mapper
public interface DelayedMessagePushMapper extends BaseMapper<DelayedMessagePush> {

    @InterceptorIgnore(tenantLine = "true")
    List<DelayedMessagePush> selectPendingMessages(@Param("now") Date now);

    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateStatusAndRetry(@Param("messages") List<DelayedMessagePush> messages);
}
