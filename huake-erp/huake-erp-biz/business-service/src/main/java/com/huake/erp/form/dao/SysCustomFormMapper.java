package com.huake.erp.form.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.form.entity.SysCustomForm;
import com.huake.erp.form.vo.req.SysCustomFormPageReqVo;
import com.huake.erp.form.vo.resp.SysCustomFormCreateByFunnelRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Set;
/**
 * 自定义表单设计数据访问层接口
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Mapper
public interface SysCustomFormMapper extends BaseMapper<SysCustomForm> {

    Page<SysCustomFormPageRespVo> page(@Param("page") Page<SysCustomFormPageRespVo> page,
                                       @Param("record") SysCustomFormPageReqVo reqVo,
                                       @Param("orgId") Long orgId,
                                       @Param("maintainerReachUserIds") Set<Long> maintainerReachUserIds);

    Page<SysCustomFormCreateByFunnelRespVo> createByFunnel(@Param("page") Page<SysCustomFormCreateByFunnelRespVo> page,
                                                           @Param("record") SysCustomFormPageReqVo reqVo,
                                                           @Param("orgId") Long orgId,
                                                           @Param("maintainerReachUserIds") Set<Long> maintainerReachUserIds);

    boolean isPanoramaPermission(@Param("id") Long id, @Param("orgId") Long orgId, @Param("record") SysCustomFormPageReqVo reqVo,
                                 @Param("maintainerReachUserIds") Set<Long> maintainerReachUserIds);
}
