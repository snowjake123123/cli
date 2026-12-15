package com.huake.erp.follower.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.follower.entity.FollowerConfigLog;
import com.huake.erp.follower.vo.req.FollowerConfigLogPageReqVo;
import com.huake.erp.follower.vo.resp.FollowerConfigLogRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 跟单配置变更日志Mapper接口
 *
 * @author system
 * @since 2026-04-10
 */
@Mapper
public interface FollowerConfigLogMapper extends BaseMapper<FollowerConfigLog> {

    /**
     * 根据配置ID查询日志列表
     *
     * @param configId 配置ID
     * @return 日志列表
     */
    List<FollowerConfigLog> selectByConfigId(@Param("configId") Long configId);

    /**
     * 分页查询配置修改记录
     *
     * @param page   分页参数
     * @param reqVo  查询条件
     * @param orgId  组织ID
     * @return 分页结果
     */
    IPage<FollowerConfigLogRespVo> pageLog(IPage<FollowerConfigLogRespVo> page,
                                            @Param("reqVo") FollowerConfigLogPageReqVo reqVo,
                                            @Param("orgId") Long orgId);

    IPage<FollowerConfigLogRespVo> pageSupplyLog(Page<FollowerConfigLogRespVo> page,
                                                 @Param("reqVo") FollowerConfigLogPageReqVo reqVo,
                                                 @Param("orgId") Long orgId);
}
