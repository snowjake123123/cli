package com.huake.erp.wms.controller.app;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.app.WmsMobilePackingBaseService;
import com.huake.erp.wms.vo.req.WmsMobileDoPackingReqVo;
import com.huake.erp.wms.vo.req.WmsMobileQueryParcelsReqVo;
import com.huake.erp.wms.vo.req.WmsPackingUpdateReq;
import com.huake.erp.wms.vo.resp.WmsMobileInvInfoRespVo;
import com.huake.erp.wms.vo.resp.WmsMobilePackingDetailResp;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPageVo;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPdParcelsResp;
import com.huake.erp.wms.vo.resp.WmsPackingMarkVo;
import com.huake.erp.wms.vo.search.WmsPackingQueryReq;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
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
 * 手机端-拣配包装单控制层
 *
 * @author jiangzc
 * @since 2024-01-23
 */

@RestController
@Api(tags = "手机端-拣配包装单信息管理")
@RequestMapping(ApiUrlConstant.WMS_APP + "packing")
public class WmsMobilePackingBaseController {


    @Resource
    private WmsMobilePackingBaseService mobilePackingBaseService;

    /**
     * 查询拣配包装单分页列表
     *
     * @param req 筛选条件
     * @return 查询结果
     */
    @PostMapping("/page")
    @ApiOperation(value = "查询拣配包装单分页列表")
    public BaseResult<Page<WmsMobilePackingPageVo>> page(@RequestBody WmsPackingQueryReq req) {
        return mobilePackingBaseService.mobilePageList(req);
    }

    /**
     * 获取拣配包装单详情
     *
     * @param packingId 拣配包装单id
     * @return 获取拣配包装单对象
     */
    @ApiOperation("获取拣配包装单详情")
    @GetMapping("detail/{id}")
    public BaseResult<WmsMobilePackingDetailResp> detail(@PathVariable("id") Long packingId) {
        return mobilePackingBaseService.detail(packingId);
    }

    /**
     * 唛头信息列表
     *
     * @param packingId 拣配包装单id
     * @return 源制单人列表
     */
    @ApiOperation("获取唛头信息列表")
    @GetMapping("/marks/{id}")
    public BaseResult<List<WmsPackingMarkVo>> marks(@PathVariable("id") Long packingId) {
        return mobilePackingBaseService.marks(packingId);
    }

    /**
     * 送检
     *
     * @param updateReq 修改入参
     * @return 是否成功
     */
    @ApiOperation("送检")
    @PostMapping("inspection")
    @SysLog(value = "送检", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> inspection(@RequestBody WmsPackingUpdateReq updateReq) {
        return mobilePackingBaseService.inspection(updateReq);
    }


    /**
     * 根据产品信息查询对应的包裹信息
     *
     * @param packingId        拣配包装单id
     * @param packingProductId 产品行id，可空
     * @return 获取拣配包装单对象
     */
    @ApiOperation("根据产品信息查询对应的包裹信息")
    @GetMapping("parcels")
    public BaseResult<List<WmsMobilePackingPdParcelsResp>> parcels(@RequestParam("packingId") Long packingId,
                                                                   @RequestParam(value = "packingProductId", required = false) Long packingProductId) {
        return mobilePackingBaseService.parcels(packingId, packingProductId);
    }

    /**
     * 查看拣配包装单产品的仓库仓位信息（含批次），返参为移动端"产品 SKU 卡 → 仓位 → 批次卡片"结构。
     *
     * @param reqVo 查询条件：拣配包装单id + 产品id集合
     * @return 每个有分配明细的 SKU 的产品卡列表
     */
    @ApiOperation("查看拣配包装单产品的仓库仓位信息（含批次）")
    @PostMapping("invInfos")
    public BaseResult<List<WmsMobileInvInfoRespVo>> invInfos(
            @Valid @RequestBody WmsMobileQueryParcelsReqVo reqVo) {
        return mobilePackingBaseService.invInfos(reqVo.getPackingId(), reqVo.getPdIds());
    }

    /**
     * 生成包裹
     *
     * @param parcel 拣配包装单id
     * @return 生成包裹
     */
    @ApiOperation("生成包裹")
    @PostMapping("/packing")
    @SysLog(value = "生成包裹", logType = LogEnumType.UPDATE)
    @Deprecated(since = "2.0", forRemoval = true)
    public BaseResult<Object> packing(@RequestBody WmsMobileDoPackingReqVo parcel) {
        return mobilePackingBaseService.packing(parcel);
    }

    /**
     * 删除包裹
     *
     * @param parcelId 包裹Id
     * @return 删除包裹
     */
    @ApiOperation("删除包裹")
    @PostMapping("/parcel/del")
    @SysLog(value = "删除包裹", logType = LogEnumType.DEL)
    public BaseResult<Object> delParcel(@RequestBody Long parcelId) {
        return mobilePackingBaseService.delParcel(parcelId);
    }

    /**
     * 保存拣配包装单
     *
     * @param updateReq 保存拣配包装单
     * @return 是否成功
     */
    @ApiOperation("保存拣配包装单")
    @PostMapping("update")
    @SysLog(value = "保存拣配包装单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@RequestBody WmsPackingUpdateReq updateReq) {
        return mobilePackingBaseService.updatePackingInfo(updateReq);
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
        return mobilePackingBaseService.submit(updateReq);
    }
}


