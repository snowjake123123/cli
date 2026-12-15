package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizChatMessage;
import com.huake.erp.business.vo.resp.BizChatMessageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 聊天记录表(BizChatMessage)表数据库访问层
 *
 * @author sunxk
 * @since 2023-03-27
 */
@Mapper
public interface BizChatMessageMapper extends BaseMapper<BizChatMessage> {


    /**
     * 查询分页数据
     *
     * @param billId 业务单据id
     * @return 对象列表
     */
    List<BizChatMessageVo> getList(@Param("billId") Long billId,
                                   @Param("includeRecalled") boolean includeRecalled);

    BizChatMessage selectIncludingRecalled(@Param("messageId") Long messageId);

    int recallMessage(@Param("messageId") Long messageId,
                      @Param("recalledBy") Long recalledBy);

}

