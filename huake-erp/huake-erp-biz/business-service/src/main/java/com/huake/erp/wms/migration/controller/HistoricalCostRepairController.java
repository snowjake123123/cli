package com.huake.erp.wms.migration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.migration.service.HistoricalCostRepairGlobalService;
import com.huake.erp.wms.vo.req.InventoryRepairCostHandoffReqVo;
import com.huake.erp.wms.vo.req.InventoryRepairCostSubmitReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairItemRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairTaskRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 独立成本补修入口，保留来源库存轮和已完成库存阶段的身份。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.WMS + "migrations/repairs/cost-repair")
@Api(tags = "库存历史成本独立补修")
public class HistoricalCostRepairController {

    private final HistoricalCostRepairGlobalService service;

    /**
     * 持久化移交原库存轮尚未领取的成本阶段，不重写原轮范围或已执行阶段。
     *
     * @param request 原库存主任务ID及移交原因
     * @return 原库存主任务状态，受理不代表其库存阶段已经完成
     */
    @PostMapping("/handoff")
    @ApiOperation(value = "移交旧库存轮尚未领取的成本阶段",
            notes = "须原创建人、租户和组织；成本子任务及意图从未生成，可核对移交第9索引游标0的待派发旧根。保留原范围、摘要、计数及已跑阶段，库存在途页继续。返回原库存根，不创建成本根；新九阶段库存根无需移交。")
    public BaseResult<InventoryRepairTaskRespVo> handoff(@Valid @RequestBody InventoryRepairCostHandoffReqVo request) {
        return BaseResult.ofSuccess(service.handoff(request));
    }

    /**
     * 来源库存轮完成后提交或复用独立成本轮。
     *
     * @param request 来源库存主任务ID
     * @return 独立成本主任务身份及状态
     */
    @PostMapping("/submit")
    @ApiOperation(value = "提交独立成本补修",
            notes = "须原创建人、租户和组织，来源库存轮完成且无失败或未知页。固定执行6/2、6/1、7/1；重复提交复用成本根，不重跑库存。原业务金额保护不变，无法证明的来源或金额差异继续阻塞。")
    public BaseResult<InventoryRepairTaskRespVo> submit(@Valid @RequestBody InventoryRepairCostSubmitReqVo request) {
        return BaseResult.ofSuccess(service.run(request));
    }

    /**
     * 查询最近独立成本轮的完整诊断。
     *
     * @return 成本主任务状态和对象原因统计
     */
    @GetMapping("/status")
    @ApiOperation("查询独立成本补修完整状态")
    public BaseResult<InventoryRepairTaskRespVo> status() {
        return BaseResult.ofSuccess(service.latest());
    }

    /**
     * 轻量查询最近独立成本轮当前阶段的组织进度。
     *
     * @return 成本主任务和当前阶段子任务进度
     */
    @GetMapping("/progress")
    @ApiOperation("轻量查询独立成本补修进度")
    public BaseResult<InventoryRepairTaskRespVo> progress() {
        return BaseResult.ofSuccess(service.progress());
    }

    /**
     * 查询最近独立成本轮的前一百条对象审计及总数。
     *
     * @return 对象明细分页
     */
    @PostMapping("/items/page")
    @ApiOperation("查询独立成本补修对象明细")
    public BaseResult<Page<InventoryRepairItemRespVo>> items() {
        return BaseResult.ofSuccess(service.latestItems());
    }
}
