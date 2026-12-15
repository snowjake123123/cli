package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.api.dto.SkuBatchSyncItemDto;
import com.huake.erp.wms.entity.WmsInvBase;
import com.huake.erp.wms.entity.WmsInvIbdRecord;
import com.huake.erp.wms.entity.WmsInvObdRecord;
import com.huake.erp.wms.vo.req.WmsEntrySupplyInfoVo;
import com.huake.erp.wms.vo.req.WmsInvDetailReqVo;
import com.huake.erp.wms.vo.req.WmsInvQueryRecordReq;
import com.huake.erp.wms.vo.req.WmsInvQueryReq;
import com.huake.erp.wms.vo.req.WmsInvStatsParam;
import com.huake.erp.wms.vo.req.WmsMobileInvQueryRecordReq;
import com.huake.erp.wms.vo.req.WmsMobileWhsPageReq;
import com.huake.erp.wms.vo.resp.WmsInvIbdQuantityRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileWhsPageVo;
import com.huake.erp.wms.vo.resp.cal.WmsInvCalVo;
import com.huake.erp.wms.vo.resp.cal.WmsInvIbdCalVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvDetailRespVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvIbdRecordVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvQueryVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvRecordVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvStatsCount;
import com.huake.erp.wms.vo.resp.inv.WmsMobileInvPageVo;
import com.huake.erp.wms.vo.resp.inv.WmsMobileInvRecordVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 库存表(WmsInvBase)表数据库访问层
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Mapper
public interface WmsInvBaseMapper extends BaseMapper<WmsInvBase> {

    /**
     * 临时组装当前组织全部存量产品 SKU 快照；上线后删除。
     *
     * @param orgId 组织 ID
     * @param lastSkuPdId 上一批最大 SKU ID
     * @param limit 批量上限
     * @return WMS SKU 同步明细
     */
    List<SkuBatchSyncItemDto> temporarySelectProductSkuBatchItems(@Param("orgId") Long orgId,
                                                                   @Param("lastSkuPdId") Long lastSkuPdId,
                                                                   @Param("limit") Integer limit);

    /**
     * 查询库存余额
     *
     * @param req  入参
     * @param page 分页
     * @return 库存余额
     */
    Page<WmsInvQueryVo> queryInvList(@Param("req") WmsInvQueryReq req,
                                     Page<WmsInvQueryVo> page);

    /**
     * 查询SKU在标准仓的可用库存
     *
     * @param skuPdIds skuPdId集合
     * @param orgId    组织id
     * @return 可用库存列表
     */
    List<WmsInvStatsCount> querySkuPdAvlCountInStandardWarehouses(@Param("skuPdIds") Collection<Long> skuPdIds,
                                                                  @Param("orgId") Long orgId);

    /**
     * 统计产品的数量
     *
     * @param paramList 统计参数
     * @param whsTypes  仓库类型 1-标准 2-赠品 3-次品 详见WarehouseTypeEnum
     * @return list
     */
    List<WmsInvStatsCount> statsSkuPdCount(@Param("paramList") List<WmsInvStatsParam> paramList,
                                           @Param("whsTypes") List<Integer> whsTypes);

    /**
     * 查询库存
     *
     * @param list 查询参数
     * @return list
     */
    List<WmsInvBase> queryList(@Param("list") List<WmsInvBase> list);

    /**
     * 查询库存ID
     *
     * @param req 查询参数
     * @return 库存ID
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> queryInvIdList(@Param("req") WmsInvQueryRecordReq req);

    /**
     * 查询操作记录
     *
     * @param req  查询参数
     * @param page 分页参数
     * @return WmsInvRecordVo
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<WmsInvRecordVo> queryRecords(@Param("req") WmsInvQueryRecordReq req,
                                      Page<WmsInvRecordVo> page);

    /**
     * 查询有效入库记录：未作废、未冻结，未完全出库
     *
     * @param invIdList 库存ID列表
     * @return WmsInvIbdRecordVo
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvIbdRecordVo> queryIbdList(@Param("invIdList") List<Long> invIdList);

    /**
     * 根据 仓库id及产品Id查询出入库记录信息
     *
     * @param req
     * @param page
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<WmsMobileInvRecordVo> queryMobileRecords(@Param("req") WmsMobileInvQueryRecordReq req,
                                                  Page<WmsMobileInvRecordVo> page);

    Page<WmsMobileInvPageVo> queryMobileInvList(@Param("keyword") String keyword,
                                                @Param("orgId") Long orgId, Page<WmsMobileInvPageVo> page);

    Page<WmsMobileWhsPageVo> queryMobileWhsList(@Param("req") WmsMobileWhsPageReq req, Page<WmsMobileWhsPageVo> page);

    BigDecimal queryAvlCount(@Param("req") WmsInvQueryReq req);

    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvBase> selectAllInv();

    /**
     * 查询查询库存中未全部出库的入库记录（不包含专项入库）
     */
    List<WmsInvIbdCalVo> queryIbdBySkuPdIds(@Param("skuPdIds") Collection<Long> skuPdIds,
                                            @Param("whsTypes") List<Integer> whsTypes);

    List<WmsInvIbdCalVo> queryBindIbdList(@Param("orderId") Long orderId);

    List<WmsEntrySupplyInfoVo> queryIbdEntry(@Param("ibdIds") Set<Long> ibdIds,
                                             @Param("type") Integer value);


    List<WmsInvCalVo> selectCalParamByOrderIds(@Param("orderIds") List<Long> orderIds);


    List<WmsInvIbdRecordVo> querySaleFrzIbdList(@Param("outboundIds") Set<Long> outboundIds);

    List<WmsInvIbdRecord> getAllIbdsByEntryIds(@Param("entryIds") List<Long> entryIds);

    List<WmsInvIbdRecordVo> getUnUseIbdsByEntryIds(@Param("entryIds") List<Long> entryIds);

    List<WmsInvObdRecord> queryObdRecordByOutboundIds(@Param("outboundIds") List<Long> outboundIds);

    Page<WmsInvDetailRespVo> queryInvDetail(@Param("req") WmsInvDetailReqVo req, Page<WmsInvDetailRespVo> tPage);

    Page<WmsInvDetailRespVo> queryFrzDetail(@Param("req") WmsInvDetailReqVo req, Page<WmsInvDetailRespVo> tPage);

    List<SysUserListVo> queryInvDetailPrepared(@Param("req") WmsInvDetailReqVo req);

    List<SysUserListVo> queryFrzDetailPrepared(@Param("req") WmsInvDetailReqVo req);

    List<WmsInvStatsCount> queryProductStockInAllWarehouses(@Param("pdIds") List<Long> pdIds, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvStatsCount> queryProductStockInWarehouses(@Param("pdIds") List<Long> pdIds,
                                                         @Param("warehouseIds") List<Long> warehouseIds,
                                                         @Param("orgId") Long orgId);

    List<WmsInvObdRecord> queryObdCount(@Param("orderId") Long orderId);

    List<WmsInvIbdQuantityRespVo> getObtainStorageTimeBySaleId(@Param("saleId") Long saleId);
}

