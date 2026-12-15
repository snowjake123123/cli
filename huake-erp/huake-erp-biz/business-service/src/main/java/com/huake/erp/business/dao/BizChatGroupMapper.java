package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizChatGroup;
import org.apache.ibatis.annotations.Mapper;

/**
 * 销售询价单聊天组群表(BizChatGroup)表数据库访问层
 *
 * @author sunxk
 * @since 2023-03-25
 */
@Mapper
public interface BizChatGroupMapper extends BaseMapper<BizChatGroup> {

    /**
     * 通过ID查询单条数据
     *
     * @param groupId 主键
     * @return 实例对象
     */
    BizChatGroup queryById(Long groupId);


}

