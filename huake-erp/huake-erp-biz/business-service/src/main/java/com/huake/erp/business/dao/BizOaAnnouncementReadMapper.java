package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizOaAnnouncementRead;
import com.huake.erp.business.vo.resp.BizOaAnnouncementReadSummaryRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政-通知公告接收人/已读记录 数据访问层
 *
 * @author huake
 * @since 2026-08-17
 */
@Mapper
public interface BizOaAnnouncementReadMapper extends BaseMapper<BizOaAnnouncementRead> {

    /**
     * 批量插入接收人记录
     *
     * @param list 接收人列表
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchInsert(@Param("list") List<BizOaAnnouncementRead> list);

    /**
     * 查询公告指定发布版本的已读、未读人数。
     */
    BizOaAnnouncementReadSummaryRespVo readSummary(@Param("announcementId") Long announcementId,
                                                   @Param("publishVersion") Integer publishVersion);

    /**
     * 物理删除某批公告的所有版本接收人/已读记录（回收站满期清理，绕过逻辑删除）
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteByAnnouncementIds(@Param("ids") List<Long> ids);
}
