package com.huake.erp.system.dao;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysOrderClause;
import com.huake.erp.model.system.vo.req.SysOrderClauseReqVo;
import com.huake.erp.model.system.vo.resp.SysOrderClausePageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单条款信息表(SysOrderClause)表数据库访问层
 *
 * @author kimi
 * @since 2022-11-24
 */
@Mapper
public interface SysOrderClauseMapper extends JhBaseMapper<SysOrderClause> {


    /**
     * 分页查询
     *
     * @param page             分页对象
     * @param orderClauseReqVo 筛选条件
     * @return 查询结果
     */
    Page<SysOrderClausePageVo> getClauseList(Page<SysOrderClausePageVo> page,
                                             @Param("orderClause") SysOrderClauseReqVo orderClauseReqVo);

    /**
     * 查询列表
     *
     * @param orderClauseReqVo 筛选条件
     * @return 查询结果
     */
    List<SysOrderClausePageVo> getClauseList(@Param("orderClause") SysOrderClauseReqVo orderClauseReqVo);

    /**
     * 查询单条
     *
     * @param clauseId 主键
     * @return 查询结果
     */
    SysOrderClausePageVo getClauseOne(@Param("clauseId") Long clauseId, @Param("orgId") Long orgId);

    /**
     * 逻辑删除
     *
     * @param idList 主键集合
     * @return 影响行数
     */
    int delete(@Param("orderClauseIds") List<Long> idList);

}

