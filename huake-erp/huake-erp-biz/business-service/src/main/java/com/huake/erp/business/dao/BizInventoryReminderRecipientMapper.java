package com.huake.erp.business.dao;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizInventoryReminderRecipient;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageReqVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 入库提醒单仓库接收人表
 *
 * @author
 * @since 2025-04-18
 **/

@Mapper
public interface BizInventoryReminderRecipientMapper extends BaseMapper<BizInventoryReminderRecipient> {

    /**
     * 批量插入或更新接收人信息
     *
     * @param list 接收人列表
     * @return 影响行数
     */
    int batchInsertOrUpdate(@Param("list") List<BizInventoryReminderRecipient> list);

    /**
     * 仓库接收人list
     *
     * @param reqVo 查询参数包装类
     * @return 入库提醒单列表
     */
    List<BizInventoryReminderOrderPageRespVo> selectGroupByRecipient(@Param("reqVo") BizInventoryReminderOrderPageReqVo reqVo);

    /**
     * 根据ID列表物理删除记录
     *
     * @param ids noticeIds ID列表
     * @return 影响行数
     */
    int deleteBatchIdsOrNoticeIds(@Param("ids") List<Long> ids, @Param("noticeIds") List<Long> noticeIds);
}
