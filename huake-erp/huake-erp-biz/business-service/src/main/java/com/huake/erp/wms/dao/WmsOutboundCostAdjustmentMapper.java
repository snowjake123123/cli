package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsOutboundCostAdjustment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 出库展示成本审计及完整业务行来源查询。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Mapper
public interface WmsOutboundCostAdjustmentMapper extends BaseMapper<WmsOutboundCostAdjustment> {

    /**
     * 以页内旧 OBD 主键批量寻找销售出库单，返回缺失或异类关系供调用方诊断。
     *
     * @param outboundIds 页内全部旧 OBD 主键
     * @return 旧出库与单据关系
     */
    List<Map<String, Object>> selectBillsByLegacyOutbounds(@Param("outboundIds") List<Long> outboundIds);

    /**
     * 查询指定出库单的全部 SKU 来源，不按当前成本页裁剪。
     *
     * @param billIds 出库单主键
     * @return 业务字段及身份、元数据
     */
    List<Map<String, Object>> selectDocumentSources(@Param("billIds") List<Long> billIds);

    /**
     * 查询出库单的全部有效旧 OBD，保留缺失库存身份供计划拒绝。
     *
     * @param billIds 出库单主键
     * @return 原出库及关联身份
     */
    List<Map<String, Object>> selectLegacyOutbounds(@Param("billIds") List<Long> billIds);

    /**
     * 按稳定业务键读取既有审计，逻辑删除也不能被当成可以覆盖。
     *
     * @param keys 业务幂等键
     * @return 已保存审计
     */
    List<WmsOutboundCostAdjustment> selectByKeys(@Param("keys") List<String> keys);

    /**
     * 以完整原价格、数量和改价版本更新展示字段，不写库存成本。
     *
     * @param before 读取的业务前像
     * @param after 请求的业务后像
     * @return 匹配行数，只允许一行
     */
    int updateDisplayCost(@Param("before") Map<String, Object> before,
                          @Param("after") Map<String, Object> after);
}
