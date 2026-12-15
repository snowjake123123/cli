package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsDeclaration;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsFunnelReqVo;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsPageReqVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsFunnelOptionVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsPageRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 货物报关单表头数据访问层。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Mapper
public interface FmsTaxRefundCustomsGoodsDeclarationMapper extends JhBaseMapper<FmsTaxRefundCustomsGoodsDeclaration> {

    /**
     * 货物报关单列表分页（26 列 + 创建人/创建时间），按 create_by 锚定角色数据权限（PRD 数据权限表，开发文档 6.9）。
     */
    @DataScope(tableAlias = "g", tableColumn = "create_by")
    Page<FmsTaxRefundCustomsGoodsPageRespVo> selectGoodsPage(Page<FmsTaxRefundCustomsGoodsPageRespVo> page, @Param("req") FmsTaxRefundCustomsGoodsPageReqVo req);

    /**
     * 动态漏斗选项去重分页查询（7 个表头列漏斗共用：成交方式/运输方式/监管方式/贸易国/申报单位/境内收发货人/境外收发货人）：
     * funnelColumn 为 service 层硬编码传入的表头列名（防注入），按 pageNum/pageSize 物理分页；
     * 返回 id/value 结构（空选项为 id="-99"、value=null，字典翻译在 service 层做）。
     */
    @DataScope(tableAlias = "g", tableColumn = "create_by")
    Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> selectFunnel(Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> page,
                                                              @Param("req") FmsTaxRefundCustomsGoodsFunnelReqVo req,
                                                              @Param("funnelColumn") String funnelColumn);

    /**
     * 币别漏斗选项分页（商品行币制，按币别基础资料ID分组去重）：id=currency_id（m_base_data.base_data_id），value=币别文本。
     */
    @DataScope(tableAlias = "g", tableColumn = "create_by")
    Page<DownListVo> selectFunnelCurrency(Page<DownListVo> page, @Param("req") FmsTaxRefundCustomsGoodsFunnelReqVo req);
}
