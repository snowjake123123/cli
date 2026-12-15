package com.huake.erp.wms.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.service.WmsPackingAllocationService;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.wms.service.WmsPackingFunnelService;
import com.huake.erp.wms.vo.req.WmsPackingAllocationDetailReqVo;
import com.huake.erp.wms.vo.req.WmsPackingAllocationOptionPageReqVo;
import com.huake.erp.wms.vo.req.WmsPackingAllocationSaveReqVo;
import com.huake.erp.wms.vo.req.WmsPackingUpdateReq;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationCheckRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationOptionRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationResultRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationSaveRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingDetailResp;
import com.huake.erp.wms.vo.resp.WmsPackingLabelingResp;
import com.huake.erp.wms.vo.resp.WmsPackingMarkVo;
import com.huake.erp.wms.vo.resp.WmsPackingPageVo;
import com.huake.erp.wms.vo.resp.WmsPackingProductBaseResp;
import com.huake.erp.wms.vo.resp.WmsPackingProductsAndParcelsResp;
import com.huake.erp.wms.vo.search.WmsPackingQueryReq;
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
import java.util.List;


/**
 * 拣配包装单控制层
 *
 * @author jiangzc
 * @since 2023-04-28
 */

@RestController
@Api(tags = "拣配包装单信息管理")
@RequestMapping(ApiUrlConstant.WMS + "packing")
public class WmsPackingBaseController {


    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private WmsPackingFunnelService wmsPackingFunnelService;
    @Resource
    private WmsPackingAllocationService wmsPackingAllocationService;

    /**
     * 获取是否开启质检
     *
     * @return true开启false否
     */
    @ApiOperation("获取是否开启质检")
    @PostMapping("/getOutQualityParams")
    public BaseResult<Boolean> getOutQualityParams() {
        return BaseResult.ofSuccess(wmsPackingBaseService.getOutQualityParams());
    }

    /**
     * 查询未完成拣配包装单分页列表
     *
     * @param queryReq 筛选条件
     * @return 查询结果
     */
    @PostMapping("/page")
    @ApiOperation(value = "查询拣配包装单分页列表")
    public BaseResult<Page<WmsPackingPageVo>> getList(@RequestBody WmsPackingQueryReq queryReq) {
        return wmsPackingBaseService.getWmsPackingPageList(queryReq);
    }
    /**
     * 根据拣配包装单id获取相关包裹信息（产品和包裹）
     *
     * @param packingId 拣配包装单id
     * @return 产品信息列表
     */
    @ApiOperation("根据拣配包装单id获取相关包裹信息（产品和包裹）")
    @PostMapping("/products/{id}")
    public BaseResult<WmsPackingProductsAndParcelsResp> findProductsAndParcels(@PathVariable("id") Long packingId) {
        return wmsPackingBaseService.findProductsAndParcelGroups(packingId);
    }

    /**
     * 根据包裹id获取相关产品信息列表
     *
     * @param parcelGroupId 拣配包装单id
     * @return 产品信息列表
     */
    @ApiOperation("根据包裹id获取相关产品信息列表")
    @PostMapping("/parcels/products/{id}")
    public BaseResult<List<WmsPackingProductBaseResp>> findProductByParcelGroupId(@PathVariable("id") Long parcelGroupId) {
        return wmsPackingBaseService.findProductByParcelGroupId(parcelGroupId);
    }

    /**
     * 唛头信息列表
     *
     * @param packingId 拣配包装单id
     * @return 源制单人列表
     */
    @ApiOperation("唛头信息列表")
    @GetMapping("/marks/{id}")
    public BaseResult<List<WmsPackingMarkVo>> marks(@PathVariable("id") Long packingId) {
        return wmsPackingBaseService.marks(packingId);
    }

    /**
     * 获取拣配包装单详情
     *
     * @param packingId 拣配包装单id
     * @return 获取拣配包装单对象
     */
    @ApiOperation("获取拣配包装单详情")
    @GetMapping("detail/{id}")
    public BaseResult<WmsPackingDetailResp> detail(@PathVariable("id") Long packingId) {
        return wmsPackingBaseService.detail(packingId);
    }

    /**
     * 获取拣配包装单箱体标签
     *
     * @param packingId 拣配包装单id
     * @return 拣配包装单箱体打印反参列表
     */
    @ApiOperation("获取拣配包装单箱体标签")
    @GetMapping("labeling/{id}")
    public BaseResult<List<WmsPackingLabelingResp>> labeling(@PathVariable("id") Long packingId) {
        return wmsPackingBaseService.labeling(packingId);
    }

    /**
     * 修改拣配包装单
     *
     * @param updateReq 拣配包装单修改入参
     * @return 是否成功
     */
    @ApiOperation("修改拣配包装单")
    @PostMapping("update")
    @SysLog(value = "修改拣配包装单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@RequestBody WmsPackingUpdateReq updateReq) {
        return wmsPackingBaseService.updatePackingInfo(updateReq);
    }

    /**
     * 提交拣配包装单
     *
     * @param updateReq 拣配包装单修改入参
     * @return 是否成功
     */
    @ApiOperation("提交")
    @PostMapping("submit")
    @SysLog(value = "提交拣配包装单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody WmsPackingUpdateReq updateReq) {
        return wmsPackingBaseService.submit(updateReq);
    }

    @ApiOperation("提交前校验拣配包装单分配数量")
    @PostMapping("allocation/check")
    public BaseResult<WmsPackingAllocationCheckRespVo> checkAllocation(
            @RequestParam("packingId") Long packingId) {
        return wmsPackingBaseService.checkAllocation(packingId);
    }

    /**
     * 送检
     *
     * @param updateReq 送检入参
     * @return 是否成功
     */
    @ApiOperation("送检")
    @PostMapping("inspection")
    @SysLog(value = "送检", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> inspection(@RequestBody WmsPackingUpdateReq updateReq) {
        return wmsPackingBaseService.inspection(updateReq);
    }

    /**
     * 查看仓库仓位
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐 allocation/detail），
     * 每页签 `allocationItems` 承载该 SKU 的仓库仓位批次明细。</p>
     *
     * @param packingId        拣配包装单 id
     * @param packingProductId 拣配包装产品行 id
     * @return 仓库仓位分配概览
     */
    @ApiOperation("查看仓库仓位")
    @PostMapping("warehouse")
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(
            @RequestParam("packingId") Long packingId,
            @RequestParam("packingProductId") Long packingProductId) {
        return wmsPackingBaseService.queryPdInfoFromPosition(packingId, packingProductId);
    }

    /**
     * 拣配包装仓库仓位分配弹窗数据源（产品行维度，一次返回全部 SKU 页签明细）。
     *
     * @param request 产品行定位请求
     * @return 分配详情
     */
    @ApiOperation("查询拣配包装产品行分配详情（含全部 SKU 页签明细）")
    @PostMapping("allocation/detail")
    public BaseResult<WmsPackingAllocationResultRespVo> allocationDetail(
            @Validated @RequestBody WmsPackingAllocationDetailReqVo request) {
        return BaseResult.ofSuccess(wmsPackingAllocationService.detail(request));
    }

    @ApiOperation("分页查询拣配包装当前 SKU 手工分配级联选项（仓库/仓位/系统批次/外部批次）")
    @PostMapping("allocation/options/page")
    public BaseResult<Page<WmsPackingAllocationOptionRespVo>> allocationOptionPage(
            @Validated @RequestBody WmsPackingAllocationOptionPageReqVo request) {
        return BaseResult.ofSuccess(wmsPackingAllocationService.optionPage(request));
    }

    @ApiOperation("按 WMS 策略重新推荐拣配包装产品行全部 SKU 分配")
    @PostMapping("allocation/recommend")
    public BaseResult<WmsPackingAllocationResultRespVo> recommend(
            @Validated @RequestBody WmsPackingAllocationDetailReqVo request) {
        return BaseResult.ofSuccess(wmsPackingAllocationService.recommend(request));
    }

    @ApiOperation("保存拣配包装产品行手工分配（一次保存全部 SKU 页签）")
    @PostMapping("allocation/save")
    public BaseResult<WmsPackingAllocationSaveRespVo> saveAllocation(
            @Validated @RequestBody WmsPackingAllocationSaveReqVo request) {
        return BaseResult.ofSuccess(wmsPackingAllocationService.save(request));
    }

    @ApiOperation("跟单人列表")
    @PostMapping("funnel/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody WmsPackingQueryReq queryReq) {
        return wmsPackingFunnelService.follower(queryReq);
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @ApiOperation("制单人列表")
    @PostMapping("funnel/prepared")
    public BaseResult<Page<SysUser>> prepared(@RequestBody WmsPackingQueryReq queryReq) {
        return wmsPackingFunnelService.prepared(queryReq);
    }

    @ApiOperation("创建人列表")
    @PostMapping("funnel/creators")
    public BaseResult<Page<SysUser>> creators(@RequestBody WmsPackingQueryReq queryReq) {
        return wmsPackingFunnelService.creators(queryReq);
    }

    /**
     * 源制单人列表
     *
     * @return 源制单人列表
     */
    @ApiOperation("销售订单制单人漏斗")
    @PostMapping("funnel/salePrepared")
    public BaseResult<Page<DownListVo>> salePrepared(@RequestBody WmsPackingQueryReq queryReq) {
        return wmsPackingFunnelService.salePrepared(queryReq);
    }

    /**
     * 源制单人列表
     *
     * @return 源制单人列表
     */
    @ApiOperation("源制单人列表")
    @PostMapping("funnel/source_creators")
    public BaseResult<Page<SysUser>> sourceCreators(@RequestBody WmsPackingQueryReq queryReq) {
        return wmsPackingFunnelService.sourceCreators(queryReq);
    }

    @ApiOperation("承运商列表")
    @PostMapping("funnel/carriers")
    public BaseResult<Page<DownListVo>> carriers(@RequestBody WmsPackingQueryReq queryReq) {
        return wmsPackingFunnelService.carriers(queryReq);
    }

}


