package com.huake.erp.business.controller.trace;

import com.huake.erp.business.entity.BizOrderChangeRecord;
import com.huake.erp.business.service.trace.BizDomesticOrderTraceService;
import com.huake.erp.business.vo.resp.trace.BizCollectionRecordTraceVo;
import com.huake.erp.business.vo.resp.trace.BizPaymentRecordTraceVo;
import com.huake.erp.business.vo.resp.trace.BizProductEntryTraceCardVo;
import com.huake.erp.business.vo.resp.trace.BizProductInvoiceOutboundVo;
import com.huake.erp.business.vo.resp.trace.BizSaleAfterTraceVo;
import com.huake.erp.business.vo.resp.trace.BizSalesOrderTraceStageVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 内销订单跟踪
 *
 * @author xiaokang
 * @since 2025-03-05
 */
@Api(tags = "内销订单跟踪")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "domestic/trace")
public class BizDomesticOrderTraceController {

    @Resource
    private BizDomesticOrderTraceService domesticOrderTraceService;


    /**
     * 内销订单各阶段状态跟踪
     *
     * @param orderId 内销订单id
     * @return {@link BaseResult }<{@link BizSalesOrderTraceStageVo }>
     */
    @ApiOperation("内销订单各阶段状态跟踪")
    @GetMapping("/stage/{orderId}")
    public BaseResult<BizSalesOrderTraceStageVo> traceStage(@PathVariable("orderId") Long orderId) {
        return domesticOrderTraceService.traceStage(orderId);
    }


    /**
     * 内销订单跟踪记录
     *
     * @param orderId 内销订单id
     * @return {@link BaseResult }<{@link BizOrderChangeRecord }>
     */
    @ApiOperation("内销订单跟踪记录")
    @GetMapping("/record/{orderId}")
    public BaseResult<List<BizOrderChangeRecord>> traceRecord(@PathVariable("orderId") Long orderId) {
        return domesticOrderTraceService.traceRecord(orderId);
    }


    /**
     * 内销订单备货记录
     *
     * @param orderId 内销订单id
     * @return {@link BaseResult }<{@link BizProductEntryTraceCardVo }>
     */
    @ApiOperation("内销订单备货记录")
    @GetMapping("/warehousing/{orderId}")
    public BaseResult<List<BizProductEntryTraceCardVo>> warehousingRecord(@PathVariable("orderId") Long orderId) {
        return BaseResult.ofSuccess(domesticOrderTraceService.warehousingRecord(orderId));
    }


    /**
     * 内销订单发货记录
     *
     * @param orderId 内销订单id
     * @return {@link BaseResult }<{@link BizProductInvoiceOutboundVo }>
     */
    @ApiOperation("出口订单发货记录")
    @GetMapping("/invoice/{orderId}")
    public BaseResult<BizProductInvoiceOutboundVo> invoiceOutboundRecord(@PathVariable("orderId") Long orderId) {
        return BaseResult.ofSuccess(domesticOrderTraceService.invoiceOutboundRecord(orderId));
    }



    /**
     * 内销订单收款记录
     *
     * @param orderId 内销订单id
     * @return {@link BaseResult }<{@link BizCollectionRecordTraceVo }>
     */
    @ApiOperation("内销订单收款记录")
    @GetMapping("/collection/{orderId}")
    public BaseResult<BizCollectionRecordTraceVo> collectionRecord(@PathVariable("orderId") Long orderId) {
        return BaseResult.ofSuccess(domesticOrderTraceService.collectionRecord(orderId));
    }

    /**
     * 内销订单发票记录
     *
     * @param orderId 内销订单id
     * @return {@link BaseResult }<{@link BizPaymentRecordTraceVo }>
     */
    @ApiOperation("内销订单发票记录")
    @GetMapping("/payment/{orderId}")
    public BaseResult<BizPaymentRecordTraceVo> paymentRecord(@PathVariable("orderId") Long orderId) {
        return BaseResult.ofSuccess(domesticOrderTraceService.paymentRecord(orderId));
    }

    /**
     * 内销订单售后记录
     *
     * @param orderId 内销订单id
     * @return {@link BaseResult }<{@link BizPaymentRecordTraceVo }>
     */
    @ApiOperation("内销订单售后记录")
    @GetMapping("/aftersales/{orderId}")
    public BaseResult<BizSaleAfterTraceVo> afterSalesRecord(@PathVariable("orderId") Long orderId) {
        return BaseResult.ofSuccess(domesticOrderTraceService.afterSalesRecord(orderId));
    }
}
