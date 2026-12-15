package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsOutboundDeliveryWarehouseService;
import com.huake.erp.wms.vo.req.WmsOutboundDeliveryEditVo;
import com.huake.erp.wms.vo.req.WmsOutboundDeliveryWarehouseQueryReqVo;
import com.huake.erp.wms.vo.req.WmsOutboundSkuUnitPriceVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliveryVo;
import com.huake.erp.wms.vo.resp.WmsOutboundFollowerRespVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductVo;
import com.huake.erp.wms.vo.search.WmsOutboundDeliverySearchVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 出库单基础信息表(WmsOutboundDeliveryBase)表控制层
 *
 * @author sunxk
 * @since 2023-05-04
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS + "outbound/")
@Api(tags = "出库单")
@Slf4j
public class WmsOutboundDeliveryBaseController {

    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;
    @Resource
    private WmsOutboundDeliveryWarehouseService wmsOutboundDeliveryWarehouseService;

    /**
     * 出库单制单人
     *
     * @param deliverySearchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("funnel/creators")
    @ApiOperation(value = "出库单创建人")
    public BaseResult<Page<SysUserListVo>> funnelCreator(@RequestBody WmsOutboundDeliverySearchVo deliverySearchVo) {
        return this.outboundDeliveryBaseService.funnelCreators(deliverySearchVo);
    }

    /**
     * 出库单制单人
     *
     * @param deliverySearchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("funnel/prepared")
    @ApiOperation(value = "出库单制单人")
    public BaseResult<Page<SysUserListVo>> funnelPrepared(@RequestBody WmsOutboundDeliverySearchVo deliverySearchVo) {
        return this.outboundDeliveryBaseService.funnelPrepared(deliverySearchVo);
    }
    /**
     * 出库单-销售制单人
     *
     * @return 查询结果
     */
    @PostMapping("funnel/sale/creators")
    @ApiOperation(value = "出库单-销售制单人")
    public BaseResult<Page<SysUserListVo>> getSaleCreators(@RequestBody WmsOutboundDeliverySearchVo deliverySearchVo) {
        return this.outboundDeliveryBaseService.getSaleCreators(deliverySearchVo);
    }

    /**
     * 出库单分页列表查询
     *
     * @param deliverySearchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "出库单分页列表查询")
    @SysLog(value = "出库单分页列表查询", logType = LogEnumType.UPDATE)
    public BaseResult<Page<WmsOutboundDeliveryBase>> getPage(
            @RequestBody WmsOutboundDeliverySearchVo deliverySearchVo) {
        return this.outboundDeliveryBaseService.getOutboundPage(deliverySearchVo);
    }

    /**
     * 出库单分页列表查询(无数据权限)
     *
     * @param deliverySearchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("pageNoPermission")
    @ApiOperation(value = "出库单分页列表查询(无数据权限)")
    public BaseResult<Page<WmsOutboundFollowerRespVo>> getPageNoPermission(
            @RequestBody WmsOutboundDeliverySearchVo deliverySearchVo) {
        deliverySearchVo.setTargetBillType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
        return this.outboundDeliveryBaseService.getOutboundPageNoPermission(deliverySearchVo);
    }

    /**
     * 查询出库单详情
     *
     * @param billId 出库单id
     * @return 单条数据
     */
    @GetMapping("detail/{billId}")
    @ApiOperation(value = "查询出库单详情")
    public BaseResult<WmsOutboundDeliveryVo> getOutboundDetail(@PathVariable("billId") Long billId) {
        return this.outboundDeliveryBaseService.getOutboundDetail(billId);
    }

    /**
     * 出库单产品信息列表
     *
     * @param billId 出库单id
     */
    @GetMapping("product/{billId}")
    @ApiOperation(value = "出库单的所有产品信息列表")
    public BaseResult<List<WmsOutboundProductVo>> getOutboundPdList(@PathVariable("billId") Long billId) {
        return this.outboundDeliveryBaseService.getOutboundPdList(billId);
    }


    /**
     * 编辑出库单
     *
     * @param billId 出库单id
     * @param editVo 出库单编辑VO
     * @return 查询结果
     */
    @PostMapping("update/{billId}")
    @ApiOperation(value = "编辑出库单")
    @SysLog(value = "编辑出库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateOutboundDelivery(@PathVariable("billId") Long billId,
                                                     @RequestBody WmsOutboundDeliveryEditVo editVo) {
        return outboundDeliveryBaseService.updateOutboundDelivery(billId, editVo);
    }


    /**
     * 出库单提交审核
     *
     * @param billId 出库单id
     * @param editVo 出库单编辑VO
     * @return 编辑结果
     */
    @PostMapping(value = "submit/{billId}")
    @ApiOperation(value = "出库单提交审核")
    @SysLog(value = "出库单提交审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(
            @PathVariable("billId") Long billId,
            @Validated @RequestBody WmsOutboundDeliveryEditVo editVo) {
        log.info("outbound submit controller...,params：{}", editVo);
        return outboundDeliveryBaseService.submit(billId, editVo);
    }


    /**
     * 出库单取消提交(只能单个取消)
     *
     * @param billId 出库单id
     * @return 取消提交结果
     */
    @ApiOperation("出库单取消提交")
    @PostMapping("/cancel/submit/{billId}")
    @SysLog(value = "出库单取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("billId") Long billId) {
        return outboundDeliveryBaseService.cancelSubmit(billId);
    }

    /**
     * 出库单生成物流结算单(开发用)
     *
     * @param billId 出库单id
     * @return 生成结果
     */
    @ApiOperation("出库单生成物流结算单(开发用)")
    @PostMapping("/outboundToSettlementByTest/{billId}")
    @SysLog(value = "出库单生成物流结算单(开发用)", logType = LogEnumType.UPDATE)
    public BaseResult<Object> outboundToSettlementByTest(@PathVariable("billId") Long billId) {
        return outboundDeliveryBaseService.outboundToSettlementByTest(billId);
    }

    /**
     * 查看产品仓库仓位信息
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐拣配包装 allocation/detail），
     * 每页签 `allocationItems` 承载该 SKU 的明细行。</p>
     *
     * @param reqVo 查询条件（出库单 ID + 产品主键 ID）
     * @return 仓库仓位信息
     */
    @ApiOperation("查看产品仓库仓位信息")
    @PostMapping("warehouse")
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(
            @Validated @RequestBody WmsOutboundDeliveryWarehouseQueryReqVo reqVo) {
        return wmsOutboundDeliveryWarehouseService.queryPdInfoFromPosition(reqVo.getBillId(), reqVo.getPackingProductId());
    }

    /**
     * 修改出库成本单价，赠品数量，赠品成本单价
     *
     * @param editVo 出库单SKU编辑VO
     * @return 查询结果
     */
    @PostMapping("updateSkuUnitPrice")
    @ApiOperation(value = "修改出库成本单价，赠品数量，赠品成本单价")
    public BaseResult<Object> updateSkuUnitPrice(@RequestBody WmsOutboundSkuUnitPriceVo editVo) {
        return outboundDeliveryBaseService.updateSkuUnitPrice(editVo);
    }

    /**
     * 跟单人列表
     *
     * @param deliverySearchVo 筛选条件
     * @return 查询结果
     */
    @ApiOperation("跟单人列表")
    @PostMapping("funnel/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody WmsOutboundDeliverySearchVo deliverySearchVo) {
        return outboundDeliveryBaseService.follower(deliverySearchVo);
    }
}

