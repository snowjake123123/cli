package com.huake.erp.wms.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.app.WmsOutboundDeliveryBaseAppService;
import com.huake.erp.wms.vo.req.WmsOutboundQueryParcelsAppReqVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvInfoRespVo;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPdParcelsResp;
import com.huake.erp.wms.vo.search.WmsOutboundDeliverySearchVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 出库单基础信息表(WmsOutboundDeliveryBase)表控制层
 *
 * @author sunxk
 * @since 2023-05-04
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS_APP + "outbound/")
@Api(tags = "出库单移动端")
public class WmsOutboundAppController {

    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;
    @Resource
    private WmsOutboundDeliveryBaseAppService wmsOutboundDeliveryBaseAppService;

    /**
     * 出库单分页列表查询
     *
     * @param deliverySearchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "出库单分页列表查询")
    public BaseResult<Page<WmsOutboundDeliveryBase>> getPage(
            @RequestBody WmsOutboundDeliverySearchVo deliverySearchVo) {
        return this.outboundDeliveryBaseService.getOutboundPage(deliverySearchVo);
    }

    /**
     * 根据产品信息查询对应的包裹信息
     *
     * @param billId           出库单id
     * @param packingProductId 产品行id，可空
     * @return 获取拣配包装单对象
     */
    @ApiOperation("根据产品信息查询对应的包裹信息")
    @GetMapping("parcels")
    public BaseResult<List<WmsMobilePackingPdParcelsResp>> parcels(@RequestParam("billId") Long billId,
                                                                   @RequestParam(value = "packingProductId", required = false) Long packingProductId) {
        return wmsOutboundDeliveryBaseAppService.parcels(billId, packingProductId);
    }

    /**
     * 查看出库单产品的仓库仓位信息（含批次），返参为移动端"产品 SKU 卡 → 仓位 → 批次卡片"结构。
     *
     * @param reqVo 查询条件：出库单id + 产品id集合
     * @return 每个有分配明细的 SKU 的产品卡列表
     */
    @ApiOperation("查看出库单产品的仓库仓位信息（含批次）")
    @PostMapping("invInfos")
    public BaseResult<List<WmsMobileInvInfoRespVo>> invInfos(
            @Valid @RequestBody WmsOutboundQueryParcelsAppReqVo reqVo) {
        return wmsOutboundDeliveryBaseAppService.invInfos(reqVo.getBillId(), reqVo.getPdIds());
    }

}

