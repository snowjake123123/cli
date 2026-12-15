package com.huake.erp.message.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.message.entity.MessageUserPreference;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户消息偏好数据库访问层
 *
 * @author kian
 * @since 2026-10-27
 */
@Mapper
public interface MessageUserPreferenceMapper extends BaseMapper<MessageUserPreference> {
}
