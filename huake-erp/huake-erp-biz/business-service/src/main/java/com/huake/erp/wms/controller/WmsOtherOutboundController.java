package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.vo.req.PdReqVo;
import com.huake.erp.product.vo.resp.ProductSkuListResp;
import com.huake.erp.user.vo.resp.SysUserListVo;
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
 * 其他出库单控制层
 *
 * @author kimi
 * @since 2023-04-26
 */
@RestController
@Api(tags = "其他出库单管理")
@RequestMapping(ApiUrlConstant.WMS + "/other/outbound")
public class WmsOtherOutboundController {
    /**
     * 服务对象
     */
    @Resource
    private WmsOtherInventorySupportService wmsOtherInventorySupportService;
    @Resource
    private WmsOtherOutOrderService wmsOtherOutOrderService;

    @PostMapping("/funnel/prepared")
    @ApiOperation("制单人漏斗筛选")
    public BaseResult<Page<SysUserListVo>> funnelPrepared(@RequestBody WmsOtherReqVo reqVo) {
        reqVo.setBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        return wmsOtherOutOrderService.funnelPrepared(reqVo);
    }

    @PostMapping("/funnel/creator")
    @ApiOperation("创建人漏斗筛选")
    public BaseResult<Page<SysUserListVo>> funnelCreator(@RequestBody WmsOtherReqVo reqVo) {
        reqVo.setBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        return wmsOtherOutOrderService.funnelCreator(reqVo);
    }
    /**
     * 分页查询入库单的产品信息
     *
     * @param id 入库单id
     * @return 入库单产品信息分页列表
     */
    @ApiOperation("分页查询产品信息分页列表")
    @PostMapping("/productPage")
    public BaseResult<Page<WmsOtherOutProduct>> getProductPage(@RequestParam("id") Long id, @RequestBody PageVO pageVO) {
        return wmsOtherOutOrderService.getProductPage(id, pageVO);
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
     * 根据仓库id和产品id获取该产品在仓库的仓位详细数量信息（分页）
     *
     * @param warehouseId 仓库id
     * @param skuPdId SKU产品id
     * @param orderRelatedId 产品行id，可空，携带时行内 count 回填该行已保存的本次出库数量
     * @return 仓位明细列表
     */
    @PostMapping("/findPds/countDetails")
    @ApiOperation(value = "根据仓库id和产品id获取该产品在仓库的仓位详细数量信息")
    public BaseResult<List<WmsOtherOutPositionSel>> findSkuPdCountDetails(@RequestParam("warehouseId") Long warehouseId,
                                                                          @RequestParam("skuPdId") Long skuPdId,
                                                                          @RequestParam(value = "orderRelatedId", required = false) Long orderRelatedId) {
        return wmsOtherInventorySupportService.findCountDetails(warehouseId, skuPdId, orderRelatedId);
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
    @ApiOperation(value = "修改其他出库单基础信息表")
    @SysLog(value = "修改其他出库单基础信息表", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@Validated({UpdateGroup.class}) @RequestBody WmsOtherOutOrderVo wmsOtherBaseVo) {
        return wmsOtherOutOrderService.update(wmsOtherBaseVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除其他出库单基础信息表")
    @SysLog(value = "删除其他出库单基础信息表", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return wmsOtherOutOrderService.delete(idList);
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

    /**
     * 取消提交其他出入库单(只能单个取消)
     *
     * @param id 主键
     * @return 结果
     */
    @ApiOperation("取消提交其他出库单")
    @PostMapping("/countermandSubmit")
    @SysLog(value = "取消提交其他出库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> countermandSubmit(@RequestParam("id") Long id) {
        return wmsOtherOutOrderService.countermandSubmit(id);
    }
}

