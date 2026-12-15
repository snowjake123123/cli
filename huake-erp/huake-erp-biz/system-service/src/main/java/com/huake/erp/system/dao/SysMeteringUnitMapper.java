package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysMeteringUnit;
import com.huake.erp.model.system.vo.req.SysMeteringUnitReqVo;
import com.huake.erp.model.system.vo.req.SysMeteringUnitVo;
import com.huake.erp.model.system.vo.resp.SysMeteringUnitPageVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 计量单位信息表(SysMeteringUnit)表数据库访问层
 *
 * @author kimi
 * @since 2022-11-22
 */
@Mapper
public interface SysMeteringUnitMapper extends JhBaseMapper<SysMeteringUnit> {

    /**
     * 通过ID查询单条数据
     *
     * @param unitId 主键
     * @return 实例对象
     */
    SysMeteringUnitPageVo selectMeteringUnitById(@Param("unitId") Long unitId,
                                                 @Param("tenantId") Long tenantId);

    /**
     * 分页查询
     *
     * @param sysMeteringUnit 查询条件
     * @param page            分页对象
     * @return 对象列表
     */
    Page<SysMeteringUnitPageVo> selectMeteringUnitList(@Param("meteringUnit") SysMeteringUnitReqVo sysMeteringUnit,
                                                       Page<SysMeteringUnitPageVo> page);

    /**
     * 列表
     *
     * @param sysMeteringUnit 查询条件
     * @return 对象列表
     */
    List<SysMeteringUnitPageVo> selectMeteringUnitList(@Param("meteringUnit") SysMeteringUnitReqVo sysMeteringUnit);

    /**
     * 内置资料判重
     *
     * @param meteringUnit 计量单位
     * @return 重复行
     */
    long selectBuildIn(@Param("meteringUnit") SysMeteringUnitVo meteringUnit);

    @MapKey("unit_id")
    Map<Long, Map<Long, String>> selectUnitCnNameMapByIds(@Param("unitIds") Set<Long> unitIds,
                                                          @Param("orgId") Long orgId);

    @MapKey("unit_id")
    Map<Long, Map<Long, String>> selectUnitCnNameMap(@Param("orgId") Long orgId);

    Integer getMaxSort(@Param("orgId") Long orgId);
}

