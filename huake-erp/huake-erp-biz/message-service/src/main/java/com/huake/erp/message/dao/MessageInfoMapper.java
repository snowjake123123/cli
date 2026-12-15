package com.huake.erp.message.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.message.entity.MessageInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 消息内容表(MessageInfo)表数据库访问层
 *
 * @author sunxk
 * @since 2023-03-29
 */
@Mapper
public interface MessageInfoMapper extends JhBaseMapper<MessageInfo> {

    /**
     * 查询推送的消息消息
     *
     * @param messageInfo 消息
     * @return 推送消息
     */
    List<MessageInfo> selectPushMessage(@Param("messageInfo") MessageInfo messageInfo);
}

