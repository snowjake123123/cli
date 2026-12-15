package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.vo.resp.PdHsInfoVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * 产品详细信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Mapper
public interface PdInfoDetailMapper extends BaseMapper<PdInfoDetail> {
    @Override
    @InterceptorIgnore(tenantLine = "true")
    List<PdInfoDetail> selectBatchIds(@Param("coll") Collection<? extends Serializable> idList);

    @InterceptorIgnore(tenantLine = "true")
    PdInfoDetail getById(@Param("pdId") Long pdId);

    /**
     * 批量修改产品海关信息
     *
     * @param pdInfoDetail 产品字段
     * @param pdIds        产品ids
     * @return int
     */
    int batchUpdateHsCode(@Param("info") PdInfoDetail pdInfoDetail, @Param("pdIds") List<Long> pdIds);


    /**
     * 通过海关编码ID查询产品详情
     *
     * @param hsIds 海关编码ids
     * @return #{@link PdInfoDetail}
     */
    List<PdInfoDetail> getPdInfoDetailByHsIds(@Param("hsIds") List<Long> hsIds);


    /**
     * 查询产品海关信息
     *
     * @param pdId 产品ID
     * @return 海关信息
     */
    PdHsInfoVo getPdHsInfo(@Param("pdId") Long pdId);

    List<PdHsInfoVo> getPdHsInfoList(@Param("pdIds") List<Long> pdIds);

    @InterceptorIgnore(tenantLine = "true")
    List<PdInfoDetail> getPdInfoDetailByPdIds(@Param("pdIds") List<Long> pdIds);
}
