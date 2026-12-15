package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsTransferInProductDetail;
import com.huake.erp.wms.vo.resp.WmsTransferInSourceLinePlacementQtyVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 库存调拨入库单产品仓位数量详情表(WmsTransferInProductDetail)表数据库访问层
 *
 * @author sunxk
 * @since 2023-05-24
 */
@Mapper
public interface WmsTransferInProductDetailMapper extends BaseMapper<WmsTransferInProductDetail> {


    /**
     * 库存调拨入库单产品仓库仓位出库数量设置
     *
     * @param orderId 库存调拨入库单id
     * @param skuPdId 产品id
     * @return {@link WmsTransferInProductDetail} 落位明细列表
     */
    List<WmsTransferInProductDetail> getInProductDetails(@Param("orderId") Long orderId,
                                                         @Param("skuPdId") Long skuPdId);

    /**
     * 查询一个来源货源明细的落位草稿（含仓位、区域、货架信息）
     *
     * @param orderId               调拨入库单 ID
     * @param sourceTransferDetailId 来源调拨出库货源明细 ID
     * @return 落位草稿列表
     */
    List<WmsTransferInProductDetail> getPlacementsBySourceDetail(@Param("orderId") Long orderId,
            @Param("sourceTransferDetailId") Long sourceTransferDetailId);

    /**
     * 按调拨入库单 + 来源货源键删除落位草稿
     *
     * @param orderId       调拨入库单 ID
     * @param sourceLineKey 来源调拨出库货源稳定键
     * @return 删除行数
     */
    int deleteByInOrderIdAndSourceLineKey(@Param("orderId") Long orderId,
            @Param("sourceLineKey") String sourceLineKey);

    /**
     * 按调拨入库单 + 来源货源键集合批量删除落位草稿（SKU 维度按作用域批次对覆盖保存用）
     *
     * @param orderId        调拨入库单 ID
     * @param sourceLineKeys 来源调拨出库货源稳定键集合
     * @return 删除行数
     */
    int deleteByInOrderIdAndSourceLineKeys(@Param("orderId") Long orderId,
            @Param("sourceLineKeys") List<String> sourceLineKeys);

    /**
     * 查询调拨入库单全部落位草稿
     *
     * @param orderId 调拨入库单 ID
     * @return 落位草稿列表
     */
    List<WmsTransferInProductDetail> queryPlacementsByInOrderId(@Param("orderId") Long orderId);

    /**
     * 调拨入库单落位数量按来源货源键汇总
     *
     * @param orderId 调拨入库单 ID
     * @return 来源键落位合计
     */
    List<WmsTransferInSourceLinePlacementQtyVo> sumPlacementQtyBySourceLine(@Param("orderId") Long orderId);


    /**
     * 跨租户删除调拨入库单的落位草稿（TX-100 迁移重建专用：重建出库明细后旧草稿失效）。
     *
     * @param orderIds 调拨入库单 ID 集合
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int deletePlacementsByOrderIds(@Param("orderIds") java.util.List<Long> orderIds);
}
