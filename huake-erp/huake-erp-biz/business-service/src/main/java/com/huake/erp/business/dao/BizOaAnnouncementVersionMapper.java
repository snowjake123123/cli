package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizOaAnnouncementVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通知公告发布版本快照数据访问层。
 */
@Mapper
public interface BizOaAnnouncementVersionMapper extends BaseMapper<BizOaAnnouncementVersion> {

    @InterceptorIgnore(tenantLine = "true")
    int insertIgnore(BizOaAnnouncementVersion version);

    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteByAnnouncementIds(@Param("ids") List<Long> ids);
}
