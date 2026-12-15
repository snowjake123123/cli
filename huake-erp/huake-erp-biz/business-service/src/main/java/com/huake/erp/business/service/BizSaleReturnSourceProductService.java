package com.huake.erp.business.service;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.dao.BizSaleReturnSourceProductMapper;
import com.huake.erp.business.vo.req.BizAfterSalesSelectProductReq;
import com.huake.erp.business.vo.resp.BizSaleReturnSourceProductResp;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 销售退货源出库产品查询服务。
 *
 * @author kimi
 * @since 2026-08-14
 */
@Service
public class BizSaleReturnSourceProductService {

    @Resource
    private BizSaleReturnSourceProductMapper bizSaleReturnSourceProductMapper;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    public BaseResult<Page<BizSaleReturnSourceProductResp>> pageForSelect(BizAfterSalesSelectProductReq req) {
        Page<BizSaleReturnSourceProductResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<BizSaleReturnSourceProductResp> result = bizSaleReturnSourceProductMapper.pageForSelect(req, page);
        List<BizSaleReturnSourceProductResp> records = result.getRecords();
        records.forEach(product -> {
            if (Objects.nonNull(product.getSellByDate()) && Objects.nonNull(product.getOutboundDate())) {
                product.setWarrantyDeadline(DateUtil.offsetDay(product.getOutboundDate(), product.getSellByDate()));
            }
        });
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(
                records, BizSaleReturnSourceProductResp::getPdId, "pdMainPath");
        return BaseResult.ofSuccess(result);
    }
}
