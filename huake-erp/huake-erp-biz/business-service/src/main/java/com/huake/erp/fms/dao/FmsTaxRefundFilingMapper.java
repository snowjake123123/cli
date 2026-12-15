package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.vo.req.FilingPageReqVo;
import com.huake.erp.fms.filing.vo.resp.FilingPageRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 退税备案库主表数据访问层。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Mapper
public interface FmsTaxRefundFilingMapper extends JhBaseMapper<FmsTaxRefundFiling> {

    /**
     * 退税备案库列表分页（18 列 + 创建人并集/登记时间），
     * 按 owner_id 锚定数据权限；出口日期/申报日期/合同协议号/申报批次等实时关联取数不落库，
     * 备案进度与逾期标记动态计算——overdueDays 为逾期线<b>总天数</b>
     * （时间计算标准：1周=7天/1月=30天，service 层换算，SQL 内仅 INTERVAL #{overdueDays} DAY）；
     * orgId 用于实时取数派生表的组织过滤（销售单号/申报批次/首笔到账/进度聚合）。
     */
    @DataScope(tableAlias = "f", tableColumn = "owner_id")
    Page<FilingPageRespVo> selectFilingPage(Page<FilingPageRespVo> page,
                                            @Param("req") FilingPageReqVo req,
                                            @Param("overdueDays") Integer overdueDays,
                                            @Param("orgId") Long orgId,
                                            @Param("materialStatusFilters") Map<Integer, List<Integer>> materialStatusFilters);

    /**
     * 按主键查询备案库主表行：@DataScope 按 owner_id 锚定数据权限——越权与不存在统一表现为查无，
     * 详情接口据此拒绝（列表可见范围 = 详情可见范围）。
     */
    FmsTaxRefundFiling selectFilingById(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 按报关单号查询备案库主表行（详情接口 customsNo 入口），数据权限口径同 {@link #selectFilingById}。
     */
    FmsTaxRefundFiling selectFilingByCustomsNo(@Param("customsNo") String customsNo, @Param("orgId") Long orgId);
}
