package com.huake.erp.wms.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.product.vo.req.PdReqVo;
import com.huake.erp.product.vo.resp.ProductSkuListResp;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOtherOutPositionSel;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import com.huake.erp.wms.service.WmsOtherInventorySupportService;
import com.huake.erp.wms.service.WmsOtherOutOrderService;
import com.huake.erp.wms.vo.req.WmsOtherOutOrderVo;
import com.huake.erp.wms.vo.search.WmsOtherReqVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 手机端：其他出库单控制层
 *
 * @author kimi
 * @since 2024-03-26
 **/
@RestController
@Api(tags = "手机端：其他出库单管理")
@RequestMapping(ApiUrlConstant.WMS_APP + "other/outbound")
public class WmsMobileOtherOutboundController {
    /**
     * 服务对象
     */
    @Resource
    private WmsOtherInventorySupportService wmsOtherInventorySupportService;
    @Resource
    private WmsOtherOutOrderService wmsOtherOutOrderService;

    /**
     * 根据仓库id和产品id获取该产品在仓库的仓位详细数量信息（分页）
     *
     * @param warehouseId 仓库id
     * @param pdId 产品id
     * @param orderRelatedId 产品行id，可空，携带时行内 count 回填该行已保存的本次出库数量
     * @return 仓位明细列表
     */
    @PostMapping("/findPds/countDetails")
    @ApiOperation(value = "根据仓库id和产品id获取该产品在仓库的仓位详细数量信息")
    public BaseResult<List<WmsOtherOutPositionSel>> findSkuPdCountDetails(@RequestParam("warehouseId") Long warehouseId,
                                                                          @RequestParam("pdId") Long pdId,
                                                                          @RequestParam(value = "orderRelatedId", required = false) Long orderRelatedId) {
        return wmsOtherInventorySupportService.findCountDetails(warehouseId, pdId, orderRelatedId);
    }

    /**
     * 列表查询
     *
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "查询其他出库单基础信息表列表")
    public BaseResult<Page<WmsOtherOutOrder>> getWmsOtherBaseList(@RequestBody WmsOtherReqVo reqVo) {
        reqVo.setBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        return wmsOtherOutOrderService.getOrderPage(reqVo);
    }

    @PostMapping("product/detail")
    @ApiOperation(value = "其他出库单产品信息详情")
    @SysLog(value = "其他出库单产品信息详情", logType = LogEnumType.QUERY)
    public BaseResult<WmsOtherOutProduct> productDetail(@RequestParam("id") Long id) {
        return wmsOtherOutOrderService.productDetail(id);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("/detail/{id}")
    @ApiOperation(value = "查询其他出库单基础信息表详情")
    public BaseResult<WmsOtherOutOrderVo> getWmsOtherBaseById(@PathVariable Long id) {
        return wmsOtherOutOrderService.getDetail(id);
    }

    /**
     * 根据仓库id获取该仓库所有产品信息（分页）
     *
     * @param reqVo 产品查询条件
     * @return 产品信息
     */
    @PostMapping("/findPds")
    @ApiOperation(value = "根据仓库id获取该仓库所有产品信息")
    public BaseResult<Page<ProductSkuListResp>> findPds(@RequestBody PdReqVo reqVo) {
        return wmsOtherInventorySupportService.findProducts(reqVo, true);
    }

    /**
     * 新增数据
     *
     * @param wmsOtherBaseVo 实体
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增其他出库单基础信息表")
    @SysLog(value = "新增其他出库单基础信息表", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Valid @RequestBody WmsOtherOutOrderVo wmsOtherBaseVo) {
        wmsOtherBaseVo.getOtherBase().setBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        return wmsOtherOutOrderService.insertOne(wmsOtherBaseVo);
    }

    /**
     * 编辑数据
     *
     * @param wmsOtherBaseVo 实体
     * @return 编辑结果
     */
    @PostMapping("update")
    @ApiOperation(value = "保存其他出库单基础信息表")
    @SysLog(value = "保存其他出库单基础信息表", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@Validated({UpdateGroup.class}) @RequestBody WmsOtherOutOrderVo wmsOtherBaseVo) {
        return wmsOtherOutOrderService.update(wmsOtherBaseVo);
    }

    /**
     * 提交其他出入库单(只能单个提交审核)
     *
     * @param otherVo 其他出入库单提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("提交其他出库单")
    @PostMapping("/submit")
    @SysLog(value = "提交其他出库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@Validated({SubmitGroup.class, UpdateGroup.class})
                                     @RequestBody WmsOtherOutOrderVo otherVo) {
        otherVo.getOtherBase().setBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        return wmsOtherOutOrderService.submit(otherVo);
    }

}

