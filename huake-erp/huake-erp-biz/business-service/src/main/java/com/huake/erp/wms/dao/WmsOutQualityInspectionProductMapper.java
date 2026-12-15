package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionProductPageVo;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionProductSelVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionProductDetailVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出库检验单产品表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Mapper
public interface WmsOutQualityInspectionProductMapper extends BaseMapper<WmsOutQualityInspectionProduct> {

    /**
     * 分页查询出库检验单商品信息
     *
     * @param page   分页
     * @param pageVo 查询数据
     * @return 分页的出库检验单产品信息
     */
    Page<WmsOutQualityInspectionProductDetailVo> page(@Param("page") Page<WmsOutQualityInspectionProductDetailVo> page,
                                                      @Param("record") WmsOutQualityInspectionProductPageVo pageVo);

    /**
     * 查询出库检验单商品信息
     *
     * @param pageVo 查询数据
     */
    List<WmsOutQualityInspectionProductDetailVo> list(@Param("record") WmsOutQualityInspectionProductPageVo pageVo);

    /**
     * 根据出库检验单主键id集合获取产品信息
     *
     * @param selVo 出库检验单id集合
     * @return 产品信息
     */
    List<WmsOutQualityInspectionProductDetailVo> getVoByInspectionIds(@Param("record") WmsOutQualityInspectionProductSelVo selVo);
}
