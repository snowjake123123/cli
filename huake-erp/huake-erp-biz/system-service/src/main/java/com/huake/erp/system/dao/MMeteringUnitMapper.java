package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.buildin.MMeteringUnit;
import com.huake.erp.model.system.vo.req.SysMeteringUnitReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 计量单位信息表(SysMeteringUnit)表数据库访问层
 *
 * @author kimi
 * @since 2022-11-22
 */
@Mapper
public interface MMeteringUnitMapper extends JhBaseMapper<MMeteringUnit> {

    /**
     * 通过ID查询单条数据
     *
     * @param unitId 主键
     * @return 实例对象
     */
    MMeteringUnit selectMeteringUnitById(@Param("unitId") Long unitId);

    /**
     * 分页查询
     *
     * @param sysMeteringUnit 查询条件
     * @param page            分页对象
     * @return 对象列表
     */
    Page<MMeteringUnit> selectMeteringUnitList(@Param("meteringUnit") SysMeteringUnitReqVo sysMeteringUnit,
                                               Page<MMeteringUnit> page);

    /**
     * 列表
     *
     * @param sysMeteringUnit 查询条件
     * @return 对象列表
     */
    List<MMeteringUnit> selectMeteringUnitList(@Param("meteringUnit") SysMeteringUnitReqVo sysMeteringUnit);

    /**
     * 内置资料判重
     *
     * @param meteringUnit 计量单位
     * @return 重复行
     */
    long selectBuildIn(@Param("meteringUnit") MMeteringUnit meteringUnit);

}

