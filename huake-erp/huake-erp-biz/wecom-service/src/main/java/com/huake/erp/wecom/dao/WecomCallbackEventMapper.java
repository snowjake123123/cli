package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomCallbackEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
/**
 * 企微回调事件数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
public interface WecomCallbackEventMapper extends JhBaseMapper<WecomCallbackEvent> {

    /**
     * 保存企微回调事件；调用方仅捕获DuplicateKeyException处理企微重复推送。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertCallbackEvent(@Param("event") WecomCallbackEvent event);
}
