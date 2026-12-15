package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizChatMember;
import org.apache.ibatis.annotations.Mapper;

/**
 * 聊天组群成员表(BizChatMember)表数据库访问层
 *
 * @author sunxk
 * @since 2023-03-25
 */
@Mapper
public interface BizChatMemberMapper extends BaseMapper<BizChatMember> {

}

