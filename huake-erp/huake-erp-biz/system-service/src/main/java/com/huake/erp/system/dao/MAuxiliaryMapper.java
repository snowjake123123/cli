package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 辅助资料-数据访问层
 *
 * @author kimi
 * @since 2022-12-20
 */
@Mapper
public interface MAuxiliaryMapper extends JhBaseMapper<MAuxiliary> {
    /**
     * 查询数据列表
     *
     * @param auxiliaryReqVo 筛选条件
     * @return 查询结果
     */
    List<MAuxiliary> getAuxiliaryList(@Param("auxiliary") SysAuxiliaryReqVo auxiliaryReqVo);

    /**
     * 查询数据列表
     *
     * @param auxiliaryReqVo 筛选条件
     * @return 查询结果
     */
    Page<MAuxiliary> getAuxiliaryList(@Param("auxiliary") SysAuxiliaryReqVo auxiliaryReqVo, Page<MAuxiliary> page);

    /**
     * 查询单条数据
     *
     * @param id 主键
     * @return 查询结果
     */
    MAuxiliary getAuxiliaryById(@Param("id") Long id);

    /**
     * 内酯籽料判重
     *
     * @param auxiliary 辅助资料
     * @return 重复行
     */
    long selectBuildIn(@Param("auxiliary") MAuxiliary auxiliary);
}
