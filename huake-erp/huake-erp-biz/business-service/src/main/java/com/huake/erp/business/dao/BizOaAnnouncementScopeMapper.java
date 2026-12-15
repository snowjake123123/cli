package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizOaAnnouncementScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政-通知公告发布范围明细 数据访问层
 *
 * @author huake
 * @since 2026-08-17
 */
@Mapper
public interface BizOaAnnouncementScopeMapper extends BaseMapper<BizOaAnnouncementScope> {

    /**
     * 物理删除某批公告的范围明细（回收站满期清理，绕过逻辑删除）
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteByAnnouncementIds(@Param("ids") List<Long> ids);

    /**
     * 查询指定公告版本的范围快照，供定时任务使用。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizOaAnnouncementScope> selectByAnnouncementVersion(@Param("announcementId") Long announcementId,
                                                             @Param("publishVersion") Integer publishVersion);

    /**
     * 批量写入范围快照，供定时任务使用。
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchInsertSnapshot(@Param("list") List<BizOaAnnouncementScope> list);
}
