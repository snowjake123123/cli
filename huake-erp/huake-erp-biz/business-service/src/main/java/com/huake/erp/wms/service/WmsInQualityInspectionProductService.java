package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.service.PmOutsourcingEntryProductService;
import com.huake.erp.pm.service.PmProductionEntryProductService;
import com.huake.erp.wms.dao.WmsInQualityInspectionProductMapper;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsInQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.vo.resp.WmsIbdPdVo;
import com.huake.erp.wms.vo.resp.quality.WmsInQualityInspectionProductVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 入库检验单产品表(WmsInQualityInspectionProduct)表服务实现类
 *
 * @author sunxk
 * @since 2023-04-03
 */
@Slf4j
@Service
public class WmsInQualityInspectionProductService
        extends ServiceImpl<WmsInQualityInspectionProductMapper, WmsInQualityInspectionProduct> {

    @Resource
    private WmsEntryProductService entryProductService;
    @Resource
    private PmProductionEntryProductService productionEntryProductService;
    @Resource
    private PmOutsourcingEntryProductService outsourcingEntryProductService;
    @Resource
    private WmsSaleReturnEntryProductService saleReturnEntryProductService;


    /**
     * 通过入库检验单id查询关联的产品信息
     *
     * @param inspectionId 入库检验单id
     * @return #{@link WmsInQualityInspectionProduct}
     */
    public List<WmsInQualityInspectionProductVo> getProductByInspectionId(Long inspectionId) {
        return baseMapper.getProductByInspectionId(inspectionId);
    }

    /**
     * 按真实检验产品行分页查询。
     *
     * @param page 分页参数
     * @param inspectionId 检验单ID
     * @return 检验产品分页
     */
    public Page<WmsInQualityInspectionProductVo> pageProductsByInspectionId(
            Page<WmsInQualityInspectionProductVo> page, Long inspectionId) {
        return baseMapper.pageProductsByInspectionId(page, inspectionId);
    }

    /**
     * 按产品和SKU分组分页查询聚合锚点。
     *
     * @param page 分页参数
     * @param inspectionId 检验单ID
     * @return SKU分组分页
     */
    public Page<WmsInQualityInspectionProductVo> pageSkuGroupsByInspectionId(
            Page<WmsInQualityInspectionProductVo> page, Long inspectionId) {
        return baseMapper.pageSkuGroupsByInspectionId(page, inspectionId);
    }

    /**
     * 查询当前页SKU组内真实检验行。
     *
     * @param inspectionId 检验单ID
     * @param groups 当前页SKU分组
     * @return 当前页SKU组内真实检验行
     */
    public List<WmsInQualityInspectionProductVo> getProductsBySkuGroups(
            Long inspectionId, List<WmsInQualityInspectionProductVo> groups) {
        return CollUtil.isEmpty(groups) ? List.of() : baseMapper.getProductsBySkuGroups(inspectionId, groups);
    }

    /**
     * 通过入库检验单id查询关联的产品信息
     *
     * @param inspectionId 入库检验单id
     * @return #{@link WmsInQualityInspectionProduct}
     */
    public List<WmsInQualityInspectionProduct> getProduct(Long inspectionId) {
        return baseMapper.getProduct(inspectionId);
    }


    /**
     * 查询订单关联的产品
     *
     * @param sourceBillType 源订单类型
     * @param sourceBillId   源订单类型id
     * @return #{@link BizPurchaseOrderProductRespVo}
     */
    public List<WmsIbdPdVo> getOrderRelProducts(Integer sourceBillType, Long sourceBillId) {
        // 处理入库检验单产品信息 采购订单和退货申请单需要分别处理
        List<WmsIbdPdVo> products = Lists.newArrayList();
        if (BizSourceBillTypeEnum.ENTRY_SHEET.getValue().equals(sourceBillType)) {
            // 查询入库关联的产品信息
            products = entryProductService.getProductByOrderId(sourceBillId).stream().map(WmsEntryProduct::buildEntryPd).toList();
            if (CollUtil.isEmpty(products)) {
                throw new ServiceException(WmsErrorCode.E44329);
            }
        }
        if (BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue().equals(sourceBillType)) {
            // 退货申请单
            products = productionEntryProductService.getPdList(sourceBillId).stream().map(PmProductionEntryProduct::buildEntryPd).toList();
            if (CollUtil.isEmpty(products)) {
                throw new ServiceException(WmsErrorCode.E44330);
            }
        }
        if (BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue().equals(sourceBillType)) {
            // 退货申请单
            products = outsourcingEntryProductService.getPdList(sourceBillId).stream().map(PmOutsourcingEntryProduct::buildEntryPd).toList();
            if (CollUtil.isEmpty(products)) {
                throw new ServiceException(WmsErrorCode.E44331);
            }
        }
        if (BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue().equals(sourceBillType)) {
            // 查询入库关联的产品信息
            products = saleReturnEntryProductService.getProductByOrderId(sourceBillId).stream().map(WmsSaleReturnEntryProduct::buildEntryPd).toList();
            if (CollUtil.isEmpty(products)) {
                throw new ServiceException(WmsErrorCode.E44477);
            }
        }
        return products;
    }

}

