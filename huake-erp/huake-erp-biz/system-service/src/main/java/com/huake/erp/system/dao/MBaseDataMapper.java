package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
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
public interface MBaseDataMapper extends JhBaseMapper<MBaseData> {

    /**
     * 查询数据列表
     *
     * @param baseDataReqVo 筛选条件
     * @return 查询结果
     */
    List<MBaseData> getBaseDataList(@Param("baseData") SysBaseDataReqVo baseDataReqVo);

    Page<MBaseData> getPageBaseDataForOrder(@Param("baseData") SysPortBaseDataReqVo baseDataReqVo, Page<SysBaseDataPageVo> page);

    /**
     * 查询数据列表
     *
     * @param baseDataReqVo 筛选条件
     * @return 查询结果
     */
    Page<MBaseData> getBaseDataList(Page<SysBaseDataPageVo> page, @Param("baseData") SysBaseDataReqVo baseDataReqVo);

    /**
     * 查询单条数据
     *
     * @param baseDataId 主键
     * @return 查询结果
     */
    MBaseData getBaseDataById(@Param("baseDataId") Long baseDataId);

    /**
     * 批量查询
     *
     * @param ids ids
     * @return #{@link SysBaseDataPageVo}
     */
    List<MBaseData> getBaseDataByIds(@Param("baseDataIds") Collection<Long> ids);


    /**
     * 根据业务类型以及状态获取内置信息
     *
     * @param reqVo 查询条件
     * @return 内置资料数据
     */
    List<MBaseData> selectBuildInInformation(@Param("req") SysBaseDataReqVo reqVo);


}
