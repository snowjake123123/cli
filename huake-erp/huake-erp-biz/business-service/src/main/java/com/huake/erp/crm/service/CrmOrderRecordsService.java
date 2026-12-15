package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.dao.BizSaleInquiryProductMapper;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.service.BizSaleQuotationProductService;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryRecordReqVo;
import com.huake.erp.business.vo.resp.BizConsultProductPageVo;
import com.huake.erp.business.vo.resp.BizQuoteProductPageVo;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetPageVO;
import com.huake.erp.business.vo.resp.BizSaleOrderProductPageVo;
import com.huake.erp.business.vo.resp.BizSalePageExtVo;
import com.huake.erp.business.vo.resp.BizSalePageVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetPageExtVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetPageVo;
import com.huake.erp.business.vo.resp.SaleClassifyWithProductPageVo;
import com.huake.erp.business.vo.resp.SaleProductInfoPageVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRecordVo;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmOrderRecordsMapper;
import com.huake.erp.crm.vo.req.CrmAfterSalesRecordReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerRecordProductSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerRecordSelVo;
import com.huake.erp.crm.vo.req.CrmOrderProductSelVo;
import com.huake.erp.crm.vo.req.CrmShipmentRecordReqVo;
import com.huake.erp.crm.vo.resp.CrmAfterSalesRecordRespVo;
import com.huake.erp.crm.vo.resp.CrmShipmentRecordRespVo;
import com.huake.erp.fms.service.FmsCollectionService;
import com.huake.erp.fms.service.FmsOutputInvoiceService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.SortTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 客户单据记录逻辑处理层
 *
 * @author kimi
 * @since 2023-04-12
 **/
@Service
public class CrmOrderRecordsService {

    @Resource
    private CrmOrderRecordsMapper baseMapper;
    @Resource
    private BizSaleQuotationProductService saleQuotationProductService;
    @Resource
    private BizSaleInquiryProductMapper saleInquiryProductMapper;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private FmsCollectionService fmsCollectionService;
    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;
    @Resource
    private WmsDeclarationDocumentsService declarationDocumentsService;

    /**
     * 查询销售记录产品信息
     *
     * @param selVo 入参
     * @return 查询结果
     */
    public Page<BizSaleOrderProductPageVo> getSaleProductList(CrmOrderProductSelVo selVo) {
        Page<BizSaleOrderProductPageVo> productPage = new Page<>(selVo.getPageNum(), selVo.getPageSize());
        if (Objects.equals(selVo.getOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            productPage = baseMapper.getProductByDomesticOrderId(selVo.getOrderId(), productPage);
        } else if (Objects.equals(selVo.getOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            productPage = baseMapper.getProductByExportOrderId(selVo.getOrderId(), productPage);
        } else if (Objects.equals(selVo.getOrderType(), BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue())
                || Objects.equals(selVo.getOrderType(), BizSourceBillTypeEnum.ONLINE_ORDER.getValue())) {
            productPage = baseMapper.getProductByEcommerceOrderId(selVo.getOrderId(), productPage);
        } else if (Objects.equals(selVo.getOrderType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            productPage = baseMapper.getProductByAfterSalesOrderId(selVo.getOrderId(), productPage);
        }
        List<BizSaleOrderProductPageVo> records = productPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return productPage;
        }
        List<Long> pdIds = records.stream().map(BizSaleOrderProductPageVo::getPdId).toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (BizSaleOrderProductPageVo product : records) {
            product.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
        }
        productPage.setRecords(records);
        return productPage;
    }

    /**
     * 查询报价产品信息
     *
     * @param selVo 入参
     * @return 查询结果
     */
    public BaseResult<Page<BizSaleQuotationProduct>> getQuoteProductList(CrmOrderProductSelVo selVo) {
        PageVO page = new PageVO();
        BeanUtils.copyProperties(selVo, page);
        return saleQuotationProductService.findListByQuotationId(selVo.getOrderId(), page);
    }

    /**
     * 查询询价记录产品信息
     *
     * @param selVo 入参
     * @return 查询结果
     */
    public BaseResult<Page<BizSaleInquiryProduct>> getConsultProductList(CrmOrderProductSelVo selVo) {
        List<BizSaleInquiryProduct> saleInquiryProducts = saleInquiryProductMapper
                .selectList(new LambdaQueryWrapper<BizSaleInquiryProduct>()
                        .eq(BizSaleInquiryProduct::getInquiryId, selVo.getOrderId()));
        // 设置产品主图信息
        List<Long> pdIds = saleInquiryProducts.stream().map(BizSaleInquiryProduct::getPdId).toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (BizSaleInquiryProduct product : saleInquiryProducts) {
            product.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
        }
        return BaseResult.ofSuccess(PageUtil.getPage(saleInquiryProducts, selVo.getPageNum(), selVo.getPageSize()));
    }

    /**
     * 查询询价记录
     *
     * @param recordSelVo 查询入参
     * @return 查询结果
     */
    public BaseResult<Page<BizSaleInquirySheetPageVO>> getConsultList(CrmCustomerRecordSelVo recordSelVo) {
        Page<BizSaleInquirySheetPageVO> page = new Page<>(recordSelVo.getPageNum(), recordSelVo.getPageSize());
        Page<BizSaleInquirySheetPageVO> iPage = baseMapper.getConsultList(page, recordSelVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 客户档案-销售询价记录(新)-按订单
     *
     * @param customerId 客户ID
     * @param reqVo      客户询价记录入参
     * @return 客户询价记录
     */
    public BaseResult<Page<InqSaleInquiryRecordVo>> getInquiryByOrder(Long customerId, InqSaleInquiryRecordReqVo reqVo) {
        reqVo.setCustomerId(customerId);
        if (ObjectUtil.isNotNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<InqSaleInquiryRecordVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<InqSaleInquiryRecordVo> iPage = baseMapper.getInquiryByOrder(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }


    /**
     * 客户档案-销售询价记录(新)-按产品
     *
     * @param customerId 客户id
     * @param reqVo      客户询价记录入参
     * @return 客户询价记录
     */
    public BaseResult<Page<BizConsultProductPageVo>> getInquiryByPd(Long customerId, CrmCustomerRecordSelVo reqVo) {
        reqVo.setCustomerId(customerId);
        if (ObjectUtil.isNotNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<BizConsultProductPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<BizConsultProductPageVo> iPage = baseMapper.getInquiryByPd(page, reqVo);
        // 设置产品主图信息
        List<BizConsultProductPageVo> records = iPage.getRecords();
        List<Long> pdIds = records.stream().map(BizConsultProductPageVo::getPdId).toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (BizConsultProductPageVo product : records) {
            product.setFilePath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
        }
        page.setRecords(records);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 查询销售记录
     *
     * @param recordSelVo 查询入参
     * @return 查询结果
     */
    public BaseResult<BizSalePageExtVo> getSaleList(CrmCustomerRecordSelVo recordSelVo) {
        if (ObjectUtil.isNotNull(recordSelVo.getEndTime())) {
            recordSelVo.setEndTime(DateUtil.endOfDay(recordSelVo.getEndTime()));
        }
        if (ObjectUtil.isNotNull(recordSelVo.getSortMark())) {
            recordSelVo.setSortMark(SortTypeEnum.getDescByCode(Integer.valueOf(recordSelVo.getSortMark())));
        }
        Page<BizSalePageVo> iPage = baseMapper.getSaleOrderList(new Page<>(recordSelVo.getPageNum(), recordSelVo.getPageSize()), recordSelVo);
        List<BizSalePageVo> records = iPage.getRecords();
        BigDecimal totalBaseCurrencyAmount = baseMapper.getSaleOrderTotalBaseCurrencyAmount(recordSelVo);
        if (Objects.isNull(totalBaseCurrencyAmount)) {
            totalBaseCurrencyAmount = BigDecimal.ZERO;
        }

        // 返回数据填充
        handlerResponseData(records);

        BizSalePageExtVo extVo = new BizSalePageExtVo();
        extVo.setCurrent(iPage.getCurrent());
        extVo.setSize(iPage.getSize());
        extVo.setTotalBaseCurrencyAmount(settingAmountFormat(totalBaseCurrencyAmount));
        extVo.setRecords(records);
        extVo.setTotal(iPage.getTotal());
        return BaseResult.ofSuccess(extVo);
    }

    /**
     * 查询报价记录
     *
     * @param recordSelVo 查询入参
     * @return 查询结果
     */
    public BaseResult<BizSaleQuotationSheetPageExtVo> getQuoteList(CrmCustomerRecordSelVo recordSelVo) {
        Page<BizSaleQuotationSheetPageVo> iPage = baseMapper
                .getQuoteList(new Page<>(recordSelVo.getPageNum(), recordSelVo.getPageSize()), recordSelVo);
        // 获取总本位币金额
        BigDecimal totalBaseCurrencyAmount = baseMapper.getTotalBaseCurrencyAmount(recordSelVo.getCustomerId());
        BizSaleQuotationSheetPageExtVo extVo = new BizSaleQuotationSheetPageExtVo();
        List<BizSaleQuotationSheetPageVo> records = iPage.getRecords();
        records.forEach(r -> {
            r.setBaseCurrencyAmount(settingAmountFormat(r.getBaseCurrencyAmount()));
            r.setTotalOrderAmount(settingAmountFormat(r.getTotalOrderAmount()));
        });
        extVo.setRecords(records);
        extVo.setSize(iPage.getSize());
        extVo.setCurrent(iPage.getCurrent());
        extVo.setTotal(iPage.getTotal());
        extVo.setTotalBaseCurrencyAmount(settingAmountFormat(totalBaseCurrencyAmount));
        return BaseResult.ofSuccess(extVo);
    }

    /**
     * 客户销售记录（按产品）
     *
     * @param recordSelVo 客户销售记录入参
     * @return 客户销售记录（按产品）
     */
    public BaseResult<Page<SaleClassifyWithProductPageVo>> getSaleListClassifyWithProduct(
            CrmCustomerRecordSelVo recordSelVo) {
        Page<SaleClassifyWithProductPageVo> data = baseMapper
                .getSaleListClassifyWithProduct(new Page<>(recordSelVo.getPageNum(), recordSelVo.getPageSize()),
                        recordSelVo);
        // 设置产品主图信息
        List<SaleClassifyWithProductPageVo> records = data.getRecords().stream().filter(Objects::nonNull).toList();
        List<Long> pdIds = records.stream().map(SaleClassifyWithProductPageVo::getPdId).toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (SaleClassifyWithProductPageVo product : records) {
            product.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
        }
        data.setRecords(records);
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<String> getSaleListClassifyTotalAmountWithProduct(CrmCustomerRecordSelVo recordSelVo) {
        BigDecimal totalAmountWithProduct = baseMapper.getSaleListClassifyTotalAmountWithProduct(recordSelVo);
        return BaseResult.ofSuccess(totalAmountWithProduct == null ? settingAmountFormat(BigDecimal.ZERO).toPlainString() : settingAmountFormat(totalAmountWithProduct).toPlainString());
    }

    /**
     * 根据客户以及产品查询客户购买过的产品信息
     *
     * @param recordSelVo 查询入参
     * @return 分页查询购买过的产品信息
     */
    public BaseResult<Page<SaleProductInfoPageVo>> getSaleProductInfoPage(CrmCustomerRecordProductSelVo recordSelVo) {
        Page<SaleProductInfoPageVo> page = new Page<>(recordSelVo.getPageNum(), recordSelVo.getPageSize());
        Page<SaleProductInfoPageVo> result = baseMapper.getSaleProductInfoPage(page, recordSelVo);

        // 处理数据 页面显示本位币金额 加个
        if (CollUtil.isNotEmpty(result.getRecords())) {
            for (SaleProductInfoPageVo record : result.getRecords()) {
                if (Objects.nonNull(record.getOrderAmount()) && Objects.nonNull(record.getBaseCurrencyOrderAmount())
                        && record.getBaseCurrencyOrderAmount().compareTo(BigDecimal.ZERO) > 0 && record.getOrderAmount().compareTo(BigDecimal.ZERO) > 0) {
                    record.setUnitPrice(record.getBaseCurrencyOrderAmount().multiply(record.getUnitPrice()).divide(record.getOrderAmount(), 2, RoundingMode.HALF_UP));
                }
                record.setOrderAmount(record.getBaseCurrencyOrderAmount());
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询询价记录按产品
     *
     * @param recordSelVo 查询入参
     * @return 查询结果
     */
    public BaseResult<Page<BizConsultProductPageVo>> getConsultListByPd(CrmCustomerRecordSelVo recordSelVo) {
        Page<BizConsultProductPageVo> page = new Page<>(recordSelVo.getPageNum(), recordSelVo.getPageSize());
        Page<BizConsultProductPageVo> data = baseMapper.getConsultListBypd(page, recordSelVo);
        List<BizConsultProductPageVo> records = data.getRecords();
        records = records.stream().filter(Objects::nonNull).toList();
        // 设置产品主图信息
        List<Long> pdIds = records.stream().map(BizConsultProductPageVo::getPdId).toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (BizConsultProductPageVo product : records) {
            product.setFilePath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
        }
        data.setRecords(records);
        return BaseResult.ofSuccess(data);
    }

    /**
     * 查询报价记录按产品
     *
     * @param recordSelVo 查询入参
     * @return 查询结果
     */
    public BaseResult<Page<BizQuoteProductPageVo>> getQuoteListBypd(CrmCustomerRecordSelVo recordSelVo) {
        Page<BizQuoteProductPageVo> quoteListBypd = baseMapper
                .getQuoteListByPd(new Page<>(recordSelVo.getPageNum(), recordSelVo.getPageSize()), recordSelVo);
        List<BizQuoteProductPageVo> records = quoteListBypd.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            Collection<BizQuoteProductPageVo> values = records.stream()
                    .collect(Collectors.toMap(BizQuoteProductPageVo::getPdId, Function.identity(),
                            (p1, p2) -> p1.getQuoteDate().getTime() > p2.getQuoteDate().getTime() ? p1 : p2)).values();
            records = CollUtil.newArrayList(values);
            // 设置产品主图信息
            List<Long> pdIds = records.stream().map(BizQuoteProductPageVo::getPdId).toList();
            Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
            for (BizQuoteProductPageVo product : records) {
                product.setProductImg(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
            }
            quoteListBypd.setRecords(records);
        }
        return BaseResult.ofSuccess(quoteListBypd);
    }

    /**
     * 出运记录
     *
     * @param reqVo 请求参数
     * @return 出运记录列表
     */
    public BaseResult<Page<CrmShipmentRecordRespVo>> listShipmentRecord(CrmShipmentRecordReqVo reqVo) {
        Page<CrmShipmentRecordRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        if (ObjectUtil.isNotNull(reqVo.getSortMark())) {
            reqVo.setSortMark(SortTypeEnum.getDescByCode(Integer.valueOf(reqVo.getSortMark())));
        }
        Page<CrmShipmentRecordRespVo> iPage = baseMapper.listShipmentRecord(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 售后记录
     *
     * @param reqVo 请求参数
     * @return 售后记录列表
     */
    public BaseResult<Page<CrmAfterSalesRecordRespVo>> listAfterSalesRecord(CrmAfterSalesRecordReqVo reqVo) {
        Page<CrmAfterSalesRecordRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        if (ObjectUtil.isNotNull(reqVo.getSortMark())) {
            reqVo.setSortMark(SortTypeEnum.getDescByCode(Integer.valueOf(reqVo.getSortMark())));
        }
        Page<CrmAfterSalesRecordRespVo> iPage = baseMapper.listAfterSalesRecord(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 处理响应数据
     *
     * @param records 销售记录列表
     */
    private void handlerResponseData(List<BizSalePageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        records.forEach(r -> {
            r.setBaseCurrencyAmount(settingAmountFormat(r.getBaseCurrencyAmount()));
            r.setTotalOrderAmount(settingAmountFormat(r.getTotalOrderAmount()));
        });

        List<Long> orderIdList = records.stream().map(BizSalePageVo::getOrderId).toList();

        List<Long> collectionOrderIdList = fmsCollectionService.queryByOrderIdList(orderIdList);

        List<Long> outputInvoiceIdList = fmsOutputInvoiceService.queryByOrderIdList(orderIdList);

        List<Long> declarationDocumentsIdList = declarationDocumentsService.queryByOrderIdList(orderIdList);

        records.forEach(r -> {
            r.setBaseCurrencyAmount(settingAmountFormat(r.getBaseCurrencyAmount()));
            r.setTotalOrderAmount(settingAmountFormat(r.getTotalOrderAmount()));
            r.setHasDocumentsRecord(declarationDocumentsIdList.contains(r.getOrderId()));
            r.setHasCollectionRecord(collectionOrderIdList.contains(r.getOrderId()));
            r.setHasInvoiceRecord(outputInvoiceIdList.contains(r.getOrderId()));
        });

    }
}
