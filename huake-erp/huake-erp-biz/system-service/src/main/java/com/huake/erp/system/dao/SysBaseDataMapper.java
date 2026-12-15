package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysBaseData;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.req.SysPortBaseDataReqVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 基础资料-数据访问层
 *
 * @author kimi
 * @since 2022-12-20
 */
@Mapper
public interface SysBaseDataMapper extends JhBaseMapper<SysBaseData> {
    /**
     * 查询数据列表
     *
     * @param baseDataReqVo 筛选条件
     * @return 查询结果
     */
    List<SysBaseDataPageVo> getBaseDataList(@Param("baseData") SysBaseDataReqVo baseDataReqVo);


    Page<SysBaseDataPageVo> getPageBaseDataForOrder(@Param("baseData") SysPortBaseDataReqVo baseDataReqVo,
                                                    Page<SysBaseDataPageVo> page);

    /**
     * 查询数据列表
     *
     * @param baseDataReqVo 筛选条件
     * @return 查询结果
     */
    Page<SysBaseDataPageVo> getBaseDataList(Page<SysBaseDataPageVo> page,
                                            @Param("baseData") SysBaseDataReqVo baseDataReqVo);

    /**
     * 查询单条数据
     *
     * @param baseDataId 主键
     * @param tenantId
     * @return 查询结果
     */
    SysBaseDataPageVo getBaseDataById(@Param("baseDataId") Long baseDataId, @Param("tenantId") Long tenantId);

    /**
     * 批量查询
     *
     * @param ids ids
     * @return #{@link SysBaseDataPageVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysBaseData> getAllBaseDataByIds(@Param("baseDataIds") Collection<Long> ids, @Param("tenantId") Long tenantId);

    /**
     * 批量查询
     *
     * @param id       id
     * @param tenantId 租户id
     * @return #{@link SysBaseDataPageVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    MBaseData selectBaseDataById(@Param("id") Long id, @Param("tenantId") Long tenantId);

    Integer getMaxSort(@Param("type") String baseDataType);
}
