package com.huake.erp.business.controller;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.business.enums.BizSalePermissionScopeEnum;
import com.huake.erp.business.service.BizProductionGeneralService;
import com.huake.erp.business.service.BizSupplyReturnBatchService;
import com.huake.erp.business.service.BizSupplyReturnProductService;
import com.huake.erp.business.service.BizSupplyReturnService;
import com.huake.erp.business.vo.req.BizProductionListGeneralReq;
import com.huake.erp.business.vo.req.BizProductionSelectProductReq;
import com.huake.erp.business.vo.req.BizSupplyReturnBatchQueryReq;
import com.huake.erp.business.vo.req.BizSupplyReturnListReq;
import com.huake.erp.business.vo.resp.BizProductionListGeneralResp;
import com.huake.erp.business.vo.resp.BizProductionReturnListResp;
import com.huake.erp.business.vo.resp.BizProductionReturnProductListVo;
import com.huake.erp.business.vo.resp.BizSupplyReturnAllocatedBatchVo;
import com.huake.erp.business.vo.resp.BizSupplyReturnBatchVo;
import com.huake.erp.business.vo.resp.BizSupplyReturnListResp;
import com.huake.erp.business.vo.resp.BizSupplyReturnVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 生产退货单(BizSupplyReturn)表控制层
 *
 * @author wangkai
 * @since 2023-06-10
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "return/production")
@Api(tags = "生产退货单")
public class BizProductionReturnController {
    /**
     * 服务对象
     */
    @Resource
    private BizSupplyReturnService bizSupplyReturnService;

    @Resource
    private BizSupplyReturnProductService bizSupplyReturnProductService;

    @Resource
    private BizSupplyReturnBatchService bizSupplyReturnBatchService;

    @Resource
    private BizProductionGeneralService bizProductionGeneralService;

    /**
     * 列表-分页查询
     *
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "列表-分页查询")
    public BaseResult<Page<BizProductionReturnListResp>> pageAll(@RequestBody @Valid BizSupplyReturnListReq req) {
        req.setKeywordProperties(CollUtil.toList(
                "billCode", "createName", "deptName",
                "contactName", "sourceBillCode", "sourceBillTypeName"));
        req.setBillType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue());
        Page<BizSupplyReturnListResp> generalPage = bizSupplyReturnService.pageAll(req);
        Page<BizProductionReturnListResp> rsPage = new Page<>();
        BeanUtil.copyProperties(generalPage, rsPage, "records");
        if (CollUtil.isNotEmpty(generalPage.getRecords())) {
            rsPage.setRecords(BeanUtil.copyToList(generalPage.getRecords(),
                    BizProductionReturnListResp.class));
        }
        return BaseResult.ofSuccess(rsPage);
    }

    /**
     * 产品信息-分页查询
     *
     * @return 查询结果
     */
    @PostMapping("products/{billId}")
    @ApiOperation(value = "产品信息-分页查询")
    public BaseResult<Page<BizProductionReturnProductListVo>> pageProducts(@PathVariable("billId") Long billId,
                                                                           @RequestBody PageVO pageVO) {
        Page<BizSupplyReturnProduct> page = bizSupplyReturnProductService.pageByBill(billId, pageVO).getData();
        Page<BizProductionReturnProductListVo> rsPage = new Page<>();
        BeanUtil.copyProperties(page, rsPage, "records");
        if (CollUtil.isNotEmpty(page.getRecords())) {
            rsPage.setRecords(BeanUtil.copyToList(page.getRecords(),
                    BizProductionReturnProductListVo.class));
        }
        return BaseResult.ofSuccess(rsPage);
    }

    /**
     * 删除
     *
     * @return 结果
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除")
    @SysLog(value = "删除", logType = LogEnumType.UPDATE)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return bizSupplyReturnService.delete(idList);
    }

    /**
     * 选择生产订单-分页查询
     *
     * @return 结果
     */
    @PostMapping("detail/productions")
    @ApiOperation(value = "选择生产订单-分页查询")
    public BaseResult<Page<BizProductionListGeneralResp>> pageProductionForDetail(
            @RequestBody BizProductionListGeneralReq req) {
        // 设置keyword匹配字段
        req.setKeywordProperties(CollUtil.toList("code", "customerName"));
        // 设置流程状态
        req.setFlowStateList(CollUtil.toList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode()));
        // 移除未入库状态
        if (CollUtil.isNotEmpty(req.getEntryStatusList())) {
            req.getEntryStatusList().remove(WmsEntryStatusEnum.NO_ENTRY.getEntryStatus());
        }
        // 设置默认入库状态
        if (CollUtil.isEmpty(req.getEntryStatusList())) {
            req.setEntryStatusList(CollUtil.toList(WmsEntryStatusEnum.PART_ENTRY.getEntryStatus(),
                    WmsEntryStatusEnum.IS_ENTRY.getEntryStatus()));
        }
        // 数据范围
        req.setPermissionScope(BizSalePermissionScopeEnum.ONLY_CREATE_BY.getValue());
        // 设置仅查询可退货的生产订单
        req.setIsOnlyReturnable(true);
        return BaseResult.ofSuccess(bizProductionGeneralService.pageAll(req));
    }

    /**
     * 选择产品-分页查询
     *
     * @return 结果
     */
    @PostMapping("detail/products")
    @ApiOperation(value = "选择产品-分页查询")
    public BaseResult<Page<BizProductionReturnProductListVo>> pageProductsForDetail(
            @RequestBody BizProductionSelectProductReq req) {
        return bizSupplyReturnProductService.pageProductionProductForSelect(req);
    }

    /**
     * 保存
     *
     * @return 结果
     */
    @PostMapping("save")
    @ApiOperation(value = "保存")
    @SysLog(value = "保存", logType = LogEnumType.UPDATE)
    public BaseResult<Long> save(@RequestBody BizSupplyReturnVo req) {
        req.getBase().setBillType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue());
        return bizSupplyReturnService.save(req);
    }

    /**
     * 提交
     *
     * @return 结果
     */
    @PostMapping("submit")
    @ApiOperation(value = "提交")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<Long> submit(@RequestBody BizSupplyReturnVo req) {
        req.getBase().setBillType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue());
        return bizSupplyReturnService.submit(req);
    }

    /**
     * 详情查询
     *
     * @param id 生产退货单 ID
     * @return 结果
     */
    @PostMapping("detail/{id}")
    @ApiOperation(value = "详情查询")
    public BaseResult<BizSupplyReturnVo> getDetail(@PathVariable("id") Long id) {
        return bizSupplyReturnService.getDetail(id, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue());
    }

    /**
     * 查询生产退货标品批次候选。
     *
     * @param req 查询条件
     * @return 批次候选明细
     */
    @PostMapping("detail/batches")
    @ApiOperation(value = "批次候选-查询")
    public BaseResult<List<BizSupplyReturnBatchVo>> queryBatches(
            @RequestBody @Valid BizSupplyReturnBatchQueryReq req) {
        req.setWarehouseType(1);
        return BaseResult.ofSuccess(bizSupplyReturnBatchService.queryCandidatesForDisplay(
                req, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue()));
    }

    /**
     * 查询生产退货实际分配批次及来源入库单。
     *
     * @param id 生产退货单 ID
     * @return 实际分配批次及来源入库单
     */
    @PostMapping("detail/allocated-batches/{id}")
    @ApiOperation(value = "实际分配批次及来源入库单-查询")
    public BaseResult<List<BizSupplyReturnAllocatedBatchVo>> queryAllocatedBatches(
            @PathVariable("id") Long id) {
        return BaseResult.ofSuccess(bizSupplyReturnBatchService.queryAllocatedBatches(
                id, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue()));
    }
}

