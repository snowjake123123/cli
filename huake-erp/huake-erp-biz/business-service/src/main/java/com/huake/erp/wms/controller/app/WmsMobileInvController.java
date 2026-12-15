package com.huake.erp.wms.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.app.WmsMobileInvAppService;
import com.huake.erp.wms.vo.req.WmsMobileInvBatchReqVo;
import com.huake.erp.wms.vo.req.WmsMobileInvListReqVo;
import com.huake.erp.wms.vo.req.WmsMobileInvRecordReqVo;
import com.huake.erp.wms.vo.req.WmsMobileInvWarehouseReqVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvBatchInfoRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvListRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvRecordRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvWarehouseRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 手机端库存余额控制层
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@RestController
@Api(tags = "手机端：库存余额管理")
@RequestMapping(ApiUrlConstant.WMS_APP + "inv")
@Validated
public class WmsMobileInvController {

    /**
     * 服务对象
     */
    @Resource
    private WmsMobileInvAppService wmsMobileInvAppService;

    /**
     * 库存余额产品分页（仅现存大于 0 的 SKU）。
     *
     * @param reqVo 查询条件
     * @return 产品分页
     */
    @PostMapping("list")
    @ApiOperation(value = "库存余额产品分页")
    public BaseResult<Page<WmsMobileInvListRespVo>> list(@RequestBody WmsMobileInvListReqVo reqVo) {
        return wmsMobileInvAppService.list(reqVo);
    }

    /**
     * 库存余额仓库明细分页。
     *
     * @param reqVo 查询条件
     * @return 仓库明细分页
     */
    @PostMapping("warehouses")
    @ApiOperation(value = "库存余额仓库明细分页")
    public BaseResult<Page<WmsMobileInvWarehouseRespVo>> warehouses(
            @Valid @RequestBody WmsMobileInvWarehouseReqVo reqVo) {
        return wmsMobileInvAppService.warehouses(reqVo);
    }

    /**
     * 库存余额出入库记录分页（含批次字段与批次筛选）。
     *
     * @param reqVo 查询条件
     * @return 出入库记录分页
     */
    @PostMapping("records")
    @ApiOperation(value = "库存余额出入库记录分页")
    public BaseResult<Page<WmsMobileInvRecordRespVo>> records(
            @Valid @RequestBody WmsMobileInvRecordReqVo reqVo) {
        return wmsMobileInvAppService.records(reqVo);
    }

    /**
     * 库存余额批次信息：头部产品信息 + 批次卡片列表。
     *
     * @param reqVo 查询条件
     * @return 批次信息页
     */
    @PostMapping("batches")
    @ApiOperation(value = "库存余额批次信息")
    public BaseResult<WmsMobileInvBatchInfoRespVo> batches(
            @Valid @RequestBody WmsMobileInvBatchReqVo reqVo) {
        return wmsMobileInvAppService.batches(reqVo);
    }
}
