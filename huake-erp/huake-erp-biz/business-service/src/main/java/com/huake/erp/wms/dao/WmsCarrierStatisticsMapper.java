package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.wms.vo.req.WmsCarrierStatisticsReqVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsFunnelRespVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsSummaryRespVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsTotalsRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 承运商报表的权限范围、结算单聚合及分页查询。
 *
 * @author lwk
 * @since 2026-11-03
 */
@Mapper
public interface WmsCarrierStatisticsMapper {

    /**
     * 按承运商分页汇总结算单。
     *
     * @param page 数据库分页
     * @param req 查询条件
     * @return 承运商汇总分页
     */
    @AccessControl
    Page<WmsCarrierStatisticsSummaryRespVo> summaryPage(Page<WmsCarrierStatisticsSummaryRespVo> page,
                                                    @Param("req") WmsCarrierStatisticsReqVo req);

    /**
     * 汇总当前全部筛选结果，供汇总卡片和表格合计共用。
     *
     * @param req 查询条件
     * @return 全量合计
     */
    @AccessControl
    WmsCarrierStatisticsTotalsRespVo totals(@Param("req") WmsCarrierStatisticsReqVo req);

    /**
     * 按一张结算单一行查询承运商明细。
     *
     * @param page 数据库分页
     * @param req 继承列表条件的明细查询
     * @return 物流结算单分页
     */
    @AccessControl
    Page<WmsCarrierStatisticsDetailRespVo> detailPage(Page<WmsCarrierStatisticsDetailRespVo> page,
                                                  @Param("req") WmsCarrierStatisticsReqVo req);

    /**
     * 按详情分组、普通查询条件及相同权限查询动态漏斗，忽略全部列筛选。
     *
     * @param page 数据库分页
     * @param req 普通条件与已校验的漏斗类型
     * @return 去重、已选置顶的漏斗分页
     */
    @AccessControl
    Page<WmsCarrierStatisticsFunnelRespVo> funnelPage(Page<WmsCarrierStatisticsFunnelRespVo> page,
                                                  @Param("req") WmsCarrierStatisticsReqVo req);
}
