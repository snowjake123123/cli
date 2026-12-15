package com.huake.erp.message.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.message.entity.MessageRecord;
import com.huake.erp.message.vo.MessageRecordVo;
import com.huake.erp.message.vo.MessageStatisticsVo;
import com.huake.erp.model.base.vo.KeywordVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 消息记录(MessageRecord)表数据库访问层
 *
 * @author sunxk
 * @since 2023-03-29
 */
@Mapper
public interface MessageRecordMapper extends BaseMapper<MessageRecord> {

    /**
     * 通过ID查询单条数据
     *
     * @param recordId 主键
     * @return 实例对象
     */
    MessageRecord queryById(@Param("recordId") Long recordId);

    /**
     * 根据消息id和用户id查询消息记录
     *
     * @param messageId 消息id
     * @param userId    用户id
     * @return 消息信息
     */
    MessageRecord queryByMessageId(@Param("messageId") Long messageId, @Param("userId") Long userId);

    /**
     * 查询分页数据
     *
     * @param condition 查询条件
     * @param page      分页对象
     * @return 对象列表
     */
    Page<MessageRecord> getPage(Page<MessageRecord> page, @Param("condition") MessageRecordVo condition);


    /**
     * 我授权范围内的未读消息概览
     *
     * @param keywordVo 查询条件
     * @return #{@link MessageStatisticsVo}
     */
    MessageStatisticsVo getMyStatistics(@Param("condition") KeywordVo keywordVo, @Param("userId") Long userId);


    /**
     * 删除消息
     *
     * @param recordIds recordId
     * @return int
     */
    int deleteMessageRecord(@Param("recordIds") List<Long> recordIds);

    /**
     * 清空回收站
     *
     * @return 删除是否成功
     */
    int emptyRecycle(@Param("userId") Long userId);


    /**
     * 未读消息数
     *
     * @param userId 当前登录人id
     * @param orgId  当前登录人组织id
     * @return 未读消息数
     */
    int getMyUnread(@Param("userId") Long userId, @Param("orgId") Long orgId);
}

