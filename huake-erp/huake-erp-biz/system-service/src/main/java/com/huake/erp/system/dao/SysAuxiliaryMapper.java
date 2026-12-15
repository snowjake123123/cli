package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysAuxiliary;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import com.huake.erp.model.system.vo.req.SysAuxiliaryVo;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 辅助资料-数据访问层
 *
 * @author kimi
 * @since 2022-12-20
 */
@Mapper
public interface SysAuxiliaryMapper extends JhBaseMapper<SysAuxiliary> {
    /**
     * 查询数据列表
     *
     * @param auxiliaryReqVo 筛选条件
     * @return 查询结果
     */
    List<SysAuxiliaryPageVo> getAuxiliaryList(@Param("auxiliary") SysAuxiliaryReqVo auxiliaryReqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<SysAuxiliaryPageVo> getAuxiliaryList(@Param("auxiliary") SysAuxiliaryReqVo auxiliaryReqVo, @Param("orgId") Long orgId);

    /**
     * 查询数据列表
     *
     * @param auxiliaryReqVo 筛选条件
     * @return 查询结果
     */
    Page<SysAuxiliaryPageVo> getAuxiliaryList(@Param("auxiliary") SysAuxiliaryReqVo auxiliaryReqVo, @Param("page") Page<SysAuxiliaryPageVo> page);

    /**
     * 查询单条数据
     *
     * @param id    主键
     * @param orgId 当前组织id
     * @return 查询结果
     */
    SysAuxiliaryPageVo getAuxiliaryById(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 内酯籽料判重
     *
     * @param auxiliary 辅助资料
     * @return 重复行
     */
    long selectBuildIn(@Param("auxiliary") SysAuxiliaryVo auxiliary);

    Integer getMaxSort(@Param("orgId") Long orgId, @Param("type") String type);

    List<SysAuxiliary> selectAllAuxiliaryByIds(@Param("ids") Collection<Long> ids);
}
