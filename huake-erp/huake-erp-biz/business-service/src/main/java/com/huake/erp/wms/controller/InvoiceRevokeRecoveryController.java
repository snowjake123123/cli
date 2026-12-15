package com.huake.erp.wms.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.InvoiceRevokeRecoveryService;
import com.huake.erp.wms.vo.req.InvoiceRevokeRecoveryReq;
import com.huake.erp.wms.vo.resp.InvoiceRevokeRecoveryResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * Token认证保护的出运计划作废恢复入口，重建按原Saga归属执行，不限制调用人的单据范围。
 *
 * @author kimi0614
 * @since 2026-10-18
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS + "invoice/revoke-recovery")
@Api(tags = "出运计划作废恢复")
public class InvoiceRevokeRecoveryController {

    @Resource
    private InvoiceRevokeRecoveryService recoveryService;

    /**
     * 只读预览原Saga或重建Saga的库存、成本、收尾状态。
     *
     * @param request 根单据与SagaID
     * @return 分阶段状态
     */
    @PostMapping("preview")
    @ApiOperation("只读预览作废恢复进度")
    public BaseResult<InvoiceRevokeRecoveryResp> preview(@Valid @RequestBody InvoiceRevokeRecoveryReq request) {
        return BaseResult.ofSuccess(recoveryService.preview(request));
    }

    /**
     * 仅对本地零事实且WMS明确拒绝的原三步骤作废登记新的四步骤Saga，使用原实例的业务归属。
     *
     * @param request 原根单据与SagaID
     * @return 新SagaID；登记成功不代表库存和成本已经完成
     */
    @PostMapping("rebuild")
    @ApiOperation("重建零事实失败作废计划")
    public BaseResult<Long> rebuild(@Valid @RequestBody InvoiceRevokeRecoveryReq request) {
        return BaseResult.ofSuccess(recoveryService.rebuild(request));
    }
}
