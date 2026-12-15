package com.huake.erp.bp.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.service.BpOrderRecordsService;
import com.huake.erp.bp.vo.req.BpSupplierRecordVo;
import com.huake.erp.bp.vo.resp.PdSupplierDealOrderRecords;
import com.huake.erp.business.vo.resp.BizPurchaseOrderProductRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 供货商单据记录
 *
 * @author jiangzc
 * @since 2023-04-17
 */
@RestController
@RequestMapping(ApiUrlConstant.BP + "supplier/OrderRecords")
@Api(tags = "供货商单据记录")
public class BpOrderRecordsController {

    @Resource
    private BpOrderRecordsService orderRecordsService;

    /**
     * 供货商成交记录(按订单)
     *
     * @param recordVo 供货商相关记录查询入参
     * @return 供货商销售记录
     */
    @ApiOperation("供货商成交记录(按订单)")
    @PostMapping("page/saleByOrder")
    public BaseResult<Page<PdSupplierDealOrderRecords>> getDealRecordListWithOrder(
            @Validated @RequestBody BpSupplierRecordVo recordVo) {
        return orderRecordsService.getDealRecordListWithOrder(recordVo);
    }

    /**
     * 供货商成交记录本位币总金额(按订单)
     *
     * @param recordVo 供货商相关记录查询入参
     * @return 供货商成交记录本位币总金额
     */
    @ApiOperation("供货商成交记录本位币总金额(按订单)")
    @PostMapping("page/saleByOrder/totalAmount")
    public BaseResult<String> getDealRecordListWithOrderTotalAmount(
            @Validated @RequestBody BpSupplierRecordVo recordVo) {
        return orderRecordsService.getDealRecordListWithOrderTotalAmount(recordVo);
    }

    /**
     * 根据采购订单id获取相关产品信息列表
     *
     * @param id     采购订单id
     * @param pageVO 分页参数
     * @return 产品信息列表
     */
    @ApiOperation("根据采购订单id获取相关产品信息列表")
    @PostMapping("/products/{id}")
    public BaseResult<Page<BizPurchaseOrderProductRespVo>> findProductByOrderId(@PathVariable("id") Long id,
                                                                                @RequestBody PageVO pageVO) {
        return orderRecordsService.findProductByOrderId(id, pageVO);
    }

    /**
     * 供货商成交记录（按产品）
     *
     * @param recordVo 供货商相关记录查询入参
     * @return 供货商成交记录（按产品）
     */
    @ApiOperation("供货商成交记录（按产品）")
    @PostMapping("page/saleByProduct")
    public BaseResult<Page<BizPurchaseOrderProductRespVo>> getDealRecordListWithProduct(
            @Validated @RequestBody BpSupplierRecordVo recordVo) {
        return orderRecordsService.getDealRecordListWithProduct(recordVo);
    }
}
