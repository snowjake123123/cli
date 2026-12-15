package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.dao.BpOrderRecordsMapper;
import com.huake.erp.bp.vo.req.BpSupplierRecordVo;
import com.huake.erp.bp.vo.resp.PdSupplierDealOrderRecords;
import com.huake.erp.bp.vo.resp.PdSupplierDealProductRecords;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.vo.resp.BizPurchaseOrderProductRespVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 供货商单据记录逻辑处理层
 *
 * @author jiangzc
 * @since 2023-04-17
 */
@Service
@Slf4j
public class BpOrderRecordsService {

    @Resource
    private BpOrderRecordsMapper orderRecordsMapper;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;

    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    /**
     * 供货商销售记录(按订单)
     *
     * @param recordVo 供货商相关记录查询入参
     * @return 供货商销售记录
     */
    public BaseResult<Page<PdSupplierDealOrderRecords>> getDealRecordListWithOrder(BpSupplierRecordVo recordVo) {
        if (ObjectUtil.isNotNull(recordVo.getOrderTimeEnd())) {
            recordVo.setOrderTimeEnd(DateUtil.endOfDay(recordVo.getOrderTimeEnd()));
        }
        Page<PdSupplierDealOrderRecords> page = new Page<>(recordVo.getPageNum(), recordVo.getPageSize());
        return BaseResult.ofSuccess(orderRecordsMapper.getDealRecordListWithOrder(recordVo, page));
    }

    /**
     * 供货商销售记录本位币总金额(按订单)
     *
     * @param recordVo 供货商相关记录查询入参
     * @return 供货商销售记录本位币总金额
     */
    public BaseResult<String> getDealRecordListWithOrderTotalAmount(BpSupplierRecordVo recordVo) {
        if (ObjectUtil.isNotNull(recordVo.getOrderTimeEnd())) {
            recordVo.setOrderTimeEnd(DateUtil.endOfDay(recordVo.getOrderTimeEnd()));
        }
        BigDecimal totalAmount = orderRecordsMapper.getDealRecordListWithOrderTotalAmount(recordVo);
        return BaseResult.ofSuccess(settingAmountFormat(ObjectUtil.defaultIfNull(totalAmount, BigDecimal.ZERO))
                .toPlainString());
    }

    /**
     * 供货商销售记录（按产品）
     *
     * @param recordVo 供货商相关记录查询入参
     * @return 供货商销售记录（按产品）
     */
    public BaseResult<Page<BizPurchaseOrderProductRespVo>> getDealRecordListWithProduct(BpSupplierRecordVo recordVo) {
        Page<PdSupplierDealProductRecords> page = new Page<>(recordVo.getPageNum(), recordVo.getPageSize());
        //查询该供货商所有满足要求的采购订单
        List<Integer> status = CollUtil.newArrayList(BizOrderStatusEnum.EXECUTE.getValue(),
                BizOrderStatusEnum.COMPLETED.getValue());
        List<BizPurchaseOrderBase> purchaseOrders = purchaseOrderService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                        .select(BizPurchaseOrderBase::getOrderId)
                        .eq(BizPurchaseOrderBase::getSupplierId, recordVo.getSupplierId())
                        .in(BizPurchaseOrderBase::getOrderStatus, status));
        List<Long> orderIds = purchaseOrders.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        if (CollUtil.isNotEmpty(orderIds)) {
            Page<BizPurchaseOrderProductRespVo> dealRecordListWithProduct = orderRecordsMapper.getDealRecordListWithProduct(recordVo, orderIds, page);
            if (dealRecordListWithProduct.getRecords().isEmpty()) {
                return BaseResult.ofSuccess(dealRecordListWithProduct);
            }
            // 设置产品主图
            pdImgAlbumRelationService.setPdMainImgPathByPdIds(dealRecordListWithProduct.getRecords(), BizPurchaseOrderProductRespVo::getPdId, "pdMainPath");
            return BaseResult.ofSuccess(dealRecordListWithProduct);
        } else {
            return BaseResult.ofSuccess(new Page<>(recordVo.getPageNum(), recordVo.getPageSize()));
        }
    }

    /**
     * 根据采购订单id获取相关产品信息列表
     *
     * @param id     采购订单id
     * @param pageVO 分页参数
     * @return 产品信息列表
     */
    public BaseResult<Page<BizPurchaseOrderProductRespVo>> findProductByOrderId(Long id, PageVO pageVO) {
        return purchaseOrderProductService.findProductByOrderId(id, pageVO);
    }
}
