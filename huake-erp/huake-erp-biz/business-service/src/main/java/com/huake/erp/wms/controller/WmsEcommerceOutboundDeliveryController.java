package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizEcommerceOutboundEditReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOutboundPageReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOutboundWarehouseReqVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundDetailRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.wms.service.WmsEcommerceOutboundDeliveryService;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 电商出库单控制层
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS + "ecommerce/outbound")
@Api(tags = "电商出库单")
public class WmsEcommerceOutboundDeliveryController {

    @Resource
    private WmsEcommerceOutboundDeliveryService wmsEcommerceOutboundDeliveryService;

    /**
     * 电商出库单分页
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    @ApiOperation("电商出库单-分页")
    @PostMapping("/page")
    public BaseResult<Page<BizEcommerceOutboundPageRespVo>> page(@RequestBody BizEcommerceOutboundPageReqVo reqVo) {
        return wmsEcommerceOutboundDeliveryService.page(reqVo);
    }

    /**
     * 电商出库单制单人漏斗
     *
     * @param reqVo 查询条件
     * @return 制单人分页
     */
    @ApiOperation("电商出库单-制单人漏斗")
    @PostMapping("/funnel/prepared")
    public BaseResult<Page<UserIdName>> funnelPrepared(@RequestBody BizEcommerceOutboundPageReqVo reqVo) {
        return wmsEcommerceOutboundDeliveryService.funnelPrepared(reqVo);
    }

    /**
     * 电商出库单源制单人漏斗
     *
     * @param reqVo 查询条件
     * @return 源制单人分页
     */
    @ApiOperation("电商出库单-源制单人漏斗")
    @PostMapping("/funnel/sourcePrepared")
    public BaseResult<Page<UserIdName>> funnelSourcePrepared(@RequestBody BizEcommerceOutboundPageReqVo reqVo) {
        return wmsEcommerceOutboundDeliveryService.funnelSourcePrepared(reqVo);
    }

    /**
     * 电商出库单详情
     *
     * @param billId 单据id
     * @return 详情
     */
    @ApiOperation("电商出库单-详情")
    @GetMapping("/detail/{billId}")
    public BaseResult<BizEcommerceOutboundDetailRespVo> detail(@PathVariable("billId") Long billId) {
        return wmsEcommerceOutboundDeliveryService.detail(billId);
    }

    /**
     * 电商出库单产品仓库仓位信息
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐拣配包装 allocation/detail），
     * 每页签 `allocationItems` 承载该 SKU 的明细行。</p>
     *
     * @param reqVo 查询入参
     * @return 仓库仓位信息
     */
    @ApiOperation("电商出库单-查看产品仓库仓位信息")
    @PostMapping("/warehouse")
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> warehouse(@Validated @RequestBody BizEcommerceOutboundWarehouseReqVo reqVo) {
        return wmsEcommerceOutboundDeliveryService.queryPdInfoFromPosition(reqVo.getBillId(), reqVo.getOutboundProductId());
    }

    /**
     * 电商出库单编辑
     *
     * @param reqVo 编辑入参
     * @return 处理结果
     */
    @ApiOperation("电商出库单-编辑")
    @PostMapping("/edit")
    public BaseResult<Object> edit(@RequestBody @Validated BizEcommerceOutboundEditReqVo reqVo) {
        return wmsEcommerceOutboundDeliveryService.edit(reqVo);
    }

    /**
     * 电商出库单提交
     *
     * @param reqVo 提交入参
     * @return 处理结果
     */
    @ApiOperation("电商出库单-提交")
    @PostMapping("/submit")
    @SysLog(value = "电商出库单-提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody @Validated BizEcommerceOutboundEditReqVo reqVo) {
        return wmsEcommerceOutboundDeliveryService.submit(reqVo);
    }

    /**
     * 电商出库单取消提交(只能单个取消)
     *
     * @param billId 电商出库单id
     * @return 取消提交结果
     */
    @ApiOperation("电商出库单取消提交")
    @PostMapping("/cancel/submit")
    @SysLog(value = "电商出库单取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@RequestBody Long billId) {
        return wmsEcommerceOutboundDeliveryService.cancelSubmit(billId);
    }
}
