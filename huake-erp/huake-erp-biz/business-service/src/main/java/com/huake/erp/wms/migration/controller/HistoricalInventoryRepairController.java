package com.huake.erp.wms.migration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.migration.service.HistoricalInventoryRepairGlobalService;
import com.huake.erp.wms.migration.service.HistoricalInventoryRepairReconcileService;
import com.huake.erp.wms.migration.service.HistoricalInventoryRepairTaskService;
import com.huake.erp.wms.vo.req.InventoryRepairReconcileReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairItemRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairReconcileRespVo;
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
 * 库存补修统一任务入口，异步结果以数据库审计为准。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.WMS + "migrations/repairs")
@Api(tags = "库存历史数据补修")
public class HistoricalInventoryRepairController {

    private final HistoricalInventoryRepairTaskService service;
    private final HistoricalInventoryRepairGlobalService globalService;
    private final HistoricalInventoryRepairReconcileService reconcileService;

    /**
     * 核对原主子关系；收尾可永久封存原类型3/4/5/8未知执行页，恢复原预检仍要求摘要一致。
     *
     * @param request 任务ID、动作、核对摘要与人工操作原因
     * @return 核对结果及未满足的保护条件
     */
    @PostMapping("/tasks/reconcile")
    @ApiOperation(value = "请求停止、核对收尾或恢复库存补修原预检页", notes =
            "<p>使用原根任务创建人、原租户及原登录组织操作。taskId可传主任务或子任务，停止和收尾覆盖原根整轮。</p>"
                    + "<p>action=3：reason必填；持久化停止请求，不等待长页锁，不关闭任务、不回滚已修数据。"
                    + "主编排和所有ERP执行实例停止领取新页，已经领取的页允许完成并归集。重复请求保留首次停止审计。"
                    + "全部ERP实例必须部署本版本，旧实例不识别停止屏障；无需改表。</p>"
                    + "<p>stopRequested仅表示停止请求已保存。stopState：0未请求，1已请求停止，2正在排空，3待核对，4已验证关闭。"
                    + "3不保证WMS无在途写入，必须继续核对issues；success=true或stopRequested=true均不代表closed=true。</p>"
                    + "<p>action=0（默认）：只读核对，不封页、不改任务或审计。长页仍在执行时返回WORKER_BUSY；已请求停止时stopState=2；"
                    + "停止领取后可重试核对，不需一直等待整轮自然完成。</p>"
                    + "<p>action=1：reason必填，无需expectedDigest。取得全部执行锁后，已停止整轮的原status1/5页先查询、归集原回执，"
                    + "绝不重新process；重启遗留status1也可接管，不依赖后台心跳过期处理。只剩类型3/4/5的mode1/step1，或类型8的mode1/step1/2/3未知页时，"
                    + "可请求WMS永久封页后重新核验。已正常提交的原页只能归集，取消与提交竞争未确认时保持待核对。</p>"
                    + "<p>action=2：仅恢复指定类型3/mode0/status5原预检页，须action0返回canResumePrecheck=true，"
                    + "并提交本次evidenceDigest作为expectedDigest及reason。已请求停止的整轮不允许恢复预检。</p>"
                    + "<p>人工收尾必须核验原管理审计、完整任务前像、计数和当前事实，原成功终态及已修数据保留。"
                    + "不会接管被SQL覆盖的异常终态；新轮submit仍核验全部历史人工关闭根，缺证明返回44899。"
                    + "封页需配套WMS能力；锁忙、审计冲突或远程结果未证明时不会强制关闭。</p>")
    public BaseResult<InventoryRepairReconcileRespVo> reconcile(@Valid @RequestBody InventoryRepairReconcileReqVo request) {
        return BaseResult.ofSuccess(reconcileService.reconcile(request));
    }

    /**
     * 无参数提交全库补修，服务端自动分组织、分阶段预检并执行。
     *
     * @return 持久化任务身份
     */
    @PostMapping("/submit")
    @ApiOperation(value = "无参数启动全库库存补修", notes =
            "存在运行或待核对主任务时复用原任务，不创建新轮；此分支不受历史证明检查影响。"
                    + "无活动主任务时核验全部历史人工关闭根；缺少有效原收尾证明返回44899及阻塞旧根ID。"
                    + "直接SQL修改任务状态不构成收尾证明，不得清审计、伪造证明或反复提交绕过；正常完成的历史轮无需人工关闭。")
    public BaseResult<InventoryRepairTaskRespVo> submit() {
        return BaseResult.ofSuccess(globalService.run());
    }

    /**
     * 无参数查询最近一次全库补修任务状态。
     *
     * @return 状态和完成统计
     */
    @GetMapping("/status")
    @ApiOperation("查询库存补修任务状态")
    public BaseResult<InventoryRepairTaskRespVo> status() {
        return BaseResult.ofSuccess(globalService.latest());
    }

    /**
     * 无参数轻量查询主任务和当前阶段组织进度，详细原因仍使用status接口。
     *
     * @return 独立模式的已提交子任务进度，不包含完整分类诊断
     */
    @GetMapping("/progress")
    @ApiOperation("轻量查询库存补修实时进度")
    public BaseResult<InventoryRepairTaskRespVo> progress() {
        return BaseResult.ofSuccess(globalService.progress());
    }

    /**
     * 无参数查询最近一次全库补修的前一百条对象明细及总数。
     *
     * @return 明细分页
     */
    @PostMapping("/items/page")
    @ApiOperation("分页查询库存补修明细")
    public BaseResult<Page<InventoryRepairItemRespVo>> items() {
        return BaseResult.ofSuccess(service.latestItems());
    }
}
