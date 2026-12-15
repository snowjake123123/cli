package com.huake.erp.business.controller.trace;

import com.huake.erp.business.entity.BizOrderChangeRecord;
import com.huake.erp.business.service.trace.BizPurchaseOrderTraceService;
import com.huake.erp.business.vo.resp.trace.BizPurchaseTraceStageVo;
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
 * 采购订单跟踪
 *
 * @author xiaokang
 * @since 2025-03-05
 */
@Api(tags = "采购订单跟踪")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "purchase/trace")
public class BizPurchaseTraceController {

    @Resource
    private BizPurchaseOrderTraceService purchaseOrderTraceService;


    /**
     * 采购订单跟踪记录
     *
     * @param purchaseId 采购订单id
     * @return {@link BaseResult }<{@link BizOrderChangeRecord }>
     */
    @ApiOperation("采购订单跟踪记录")
    @GetMapping("/record/{purchaseId}")
    public BaseResult<List<BizOrderChangeRecord>> traceRecord(@PathVariable("purchaseId") Long purchaseId) {
        return purchaseOrderTraceService.traceRecord(purchaseId);
    }


    /**
     * 采购订单各阶段状态跟踪
     *
     * @param purchaseId 采购订单id
     * @return {@link BaseResult }<{@link BizPurchaseTraceStageVo }>
     */
    @ApiOperation("采购订单各阶段状态跟踪")
    @GetMapping("/stage/{purchaseId}")
    public BaseResult<BizPurchaseTraceStageVo> traceStage(@PathVariable("purchaseId") Long purchaseId) {
        return purchaseOrderTraceService.traceStage(purchaseId);
    }

}
