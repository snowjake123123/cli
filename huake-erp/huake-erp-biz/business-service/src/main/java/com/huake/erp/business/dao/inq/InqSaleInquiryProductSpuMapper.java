package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.vo.req.BizProductHistoricalPriceReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryProductQueryVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductPageReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductDetailRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryQuotationImportExportListVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductNumberDataRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductPageRespVo;
import com.huake.erp.business.vo.resp.inq.InquiryProductHistoricalPricePageVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 销售询价单询价产品SPU信息表(InqSaleInquiryProductSpu)表实体类(InqSaleInquiryProductSpu)表数据库访问层
 *
 * @author kimi
 * @since 2026-01-07
 */
@Mapper
public interface InqSaleInquiryProductSpuMapper extends JhBaseMapper<InqSaleInquiryProductSpu> {

    Page<InqPurInquiryProductDetailRespVo> queryPurInquiryProducts(Page<InqPurInquiryProductDetailRespVo> page,
                                                                   @Param("req") InqPurInquiryProductQueryVo req);

    List<InqPurInquiryProductDetailRespVo> queryPurInquiryProducts(@Param("req") InqPurInquiryProductQueryVo req);

    Page<InqPurInquiryProductDetailRespVo> assignPdList(@Param("req") InqPurInquiryPersonReqVo reqVo,
                                                        Page<InqPurInquiryProductDetailRespVo> objectPage);

    List<String> filterPd(@Param("req") InqPurInquiryPersonReqVo reqVo);

    /**
     * 历史价查询（销售询价单+出口订单+内销订单）
     *
     * @param page  分页模型
     * @param reqVo 条件对象
     * @return 历史价列表
     */
    Page<InquiryProductHistoricalPricePageVo> queryHistoricalPrice(Page<InquiryProductHistoricalPricePageVo> page, @Param("reqVo") BizProductHistoricalPriceReqVo reqVo);

    /**
     * 历史价查询（销售询价单+出口订单+内销订单）
     *
     * @param reqVo 条件对象
     * @return 历史价列表
     */
    List<InquiryProductHistoricalPricePageVo> queryHistoricalPrice(@Param("reqVo") BizProductHistoricalPriceReqVo reqVo);

    /**
     * 检查当前询价单中是否存在重复产品
     *
     * @param purInquiryId 采购询价单ID
     * @param excludeId    排除的产品ID
     * @param pdCnName     产品名称
     * @param specsCnName  产品规格
     * @param pdCnModel    产品型号
     * @return 重复产品数量
     */
    int countDuplicateProduct(@Param("purInquiryId") Long purInquiryId,
                              @Param("excludeId") Long excludeId,
                              @Param("pdCnName") String pdCnName,
                              @Param("specsCnName") String specsCnName,
                              @Param("pdCnModel") String pdCnModel);

    /**
     * 销售询价单询价产品分页查询
     *
     * @param page  分页模型
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<InqSaleInquiryProductPageRespVo> pageSalInquiry(@Param("page") Page<InqSaleInquiryProductPageRespVo> page,
                                                         @Param("reqVo") InqSaleInquiryProductPageReqVo reqVo);

    /**
     * 获取询价单卡片数量
     *
     * @param inqSaleInquiryId 询价单id
     * @return 卡片数量
     */
    List<InqSaleInquiryProductNumberDataRespVo> getCardNum(@Param("inqSaleInquiryId") Long inqSaleInquiryId);

    /**
     * 获取询价单详情数据
     *
     * @param inquiryProductId 询价单产品id
     * @return 询价单详情数据
     */
    InqSaleInquiryProductPageRespVo getDetailDataByProductId(@Param("inquiryProductId") Long inquiryProductId);

    /**
     * 历史价-制单人漏斗
     *
     * @param page  分页模型
     * @param reqVo 条件对象
     * @return 制单人分页列表
     */
    Page<SysUserListVo> funnelHistoricalPrepared(Page<SysUserListVo> page, @Param("reqVo") BizProductHistoricalPriceReqVo reqVo);

    InqSaleInquiryProductSpu queryDetailById(@Param("inquiryProductId") Long inquiryProductId);

    /**
     * 校验询价单是否存在金额
     *
     * @param inquiryId 询价单ID
     * @return boolean
     */
    Integer existsAmount(@Param("inquiryId") Long inquiryId);

    /**
     * 根据询价单ID列表获取询价单产品SPU列表
     *
     * @param inquiryVo 查询条件
     * @return 询价单产品SPU列表
     */
    List<InqSaleInquiryProductSpu> getInqSaleInquiryProductSpuListByInqSaleInquiryVo(@Param("inquiryVo") InqSaleInquiryVo inquiryVo);

    List<InqPurInquiryQuotationImportExportListVo> queryPdAndQuotation(@Param("inquiryProductIds") Set<Long> inquiryProductIds,
                                                                       @Param("seePdAndQuotationUserIds") Set<Long> seePdAndQuotationUserIds,
                                                                       @Param("inquiryId") Long inquiryId,
                                                                       @Param("isNeedFilterInvalid") boolean isNeedFilterInvalid);

    Set<Long> queryInquiryProductByUserIds(@Param("userIds") Set<Long> userIds,
                                           @Param("inquiryId") Long inquiryId,
                                           @Param("orgId") Long orgId);

    int updateInfoColumnsBatch(@Param("productMap") Map<Long, InqSaleInquiryProductSpu> productMap);
}

