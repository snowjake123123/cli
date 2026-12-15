package com.huake.erp.business.service.supply;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizAfterSalesOrderProductMapper;
import com.huake.erp.business.entity.BizAfterSalesOrderProduct;
import com.huake.erp.business.vo.req.BizAfterSalesOrderProductPageVo;
import com.huake.erp.business.vo.req.BizAfterSalesSpuItemReq;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 售后服务单- 产品信息表(BizSupplyReturnProduct)表服务实现类
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Service("bizAfterSalesOrderProductService")
public class BizAfterSalesOrderProductService extends ServiceImpl<BizAfterSalesOrderProductMapper, BizAfterSalesOrderProduct> {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    public void handleSpuAndSkuProducts(Long id, List<BizAfterSalesSpuItemReq> spuItemList) {


    }

    public List<BizAfterSalesOrderProduct> listByBillId(Long id) {
        return baseMapper.listByBillId(id);
    }

    public void deleteAllByBill(List<Long> idList) {
        baseMapper.delete(new LambdaQueryWrapper<BizAfterSalesOrderProduct>()
                .in(BizAfterSalesOrderProduct::getBillId, idList));
    }

    public BaseResult<Page<BizAfterSalesOrderProduct>> pageByBill(Long billId, PageVO pageVO) {
        Page<BizAfterSalesOrderProduct> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        BizAfterSalesOrderProductPageVo productPageVo = new BizAfterSalesOrderProductPageVo();
        BeanUtil.copyProperties(pageVO, productPageVo);
        productPageVo.setBillId(billId);
        Page<BizAfterSalesOrderProduct> productPage = baseMapper.pageByBill(page, productPageVo);
        // 设置产品主图
        List<BizAfterSalesOrderProduct> records = productPage.getRecords();
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, BizAfterSalesOrderProduct::getPdId, "pdMainPath");
        productPage.setRecords(records);
        return BaseResult.ofSuccess(productPage);
    }

}

