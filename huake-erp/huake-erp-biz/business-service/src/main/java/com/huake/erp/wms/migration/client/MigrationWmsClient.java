package com.huake.erp.wms.migration.client;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.api.dto.OwnershipSpecializeRepairRespDto;
import com.huake.erp.wms.api.dto.PickingAllocationRealignRespDto;
import com.huake.erp.wms.api.dto.migration.EcommerceAnchorRepairReqDto;
import com.huake.erp.wms.api.dto.migration.EcommerceAnchorRepairRespDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.api.dto.migration.AlgorithmCostRepairReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairEvidenceChunkReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairEvidenceChunkRespDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairScopeReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairScopeRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactFragmentQueryReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactFragmentRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactScopeQueryReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactScopeRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostRepairFactsRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultFragmentAcceptReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultFragmentAcceptRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultSealReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultSealRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationDiscardRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationExecuteReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationExecuteRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationIssuePageReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationIssuePageRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationPrecheckReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationPrecheckRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileDifferencePageReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileDifferencePageRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceFragmentAcceptReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceFragmentAcceptRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceSealReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceSealRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationStatusReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationStatusRespDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;

/**
 * ERP 到 WMS 的历史迁移控制面客户端。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@FeignClient(contextId = "migrationWmsClient", value = "${huake.wms.service-name:jh-wms-biz}",
        url = "${huake.wms.direct-url:}",
        configuration = MigrationWmsFeignConfig.class)
public interface MigrationWmsClient {

    /**
     * 按原页身份只读读取已提交对象的证据字节块，不重放业务补修。
     *
     * @param request 原任务页、对象引用、字节范围及全文摘要
     * @return 最多8192原始字节的证据块
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/evidence/chunk")
    BaseResult<InventoryRepairEvidenceChunkRespDto> inventoryRepairEvidenceChunk(@RequestBody InventoryRepairEvidenceChunkReqDto request);

    /**
     * 只读定位新版本类型3完整关联组内的原拣配单，不执行业务补修。
     *
     * @param request 原任务身份和分页范围
     * @return 需由ERP独立核实的原拣配单身份
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/facts/picking-origins")
    BaseResult<List<Map<String, Object>>> pickingOrigins(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 查询类型8首阶段完整电商余额组的原冻结身份，不执行业务修改。
     *
     * @param request 当前页认证范围
     * @return 待ERP核实的全部冻结身份
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/receipt-batches/allocation-origins")
    BaseResult<List<Map<String, Object>>> allocationOrigins(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 有界读取实收与旧入库记录的原始映射，仅用于补修来源核验。
     *
     * @param request 当前补修页范围或入库流水明细集合
     * @return 保留全部候选的原始来源上下文
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/ownership-origins/query")
    BaseResult<List<Map<String, Object>>> ownershipOrigins(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 分页发现 WMS 全库中的租户组织范围，不受当前组织过滤。
     *
     * @param request 二元游标及每页范围数
     * @return 有序去重的事实范围
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/scopes/query")
    BaseResult<List<InventoryRepairScopeRespDto>> listInventoryRepairScopes(@RequestBody InventoryRepairScopeReqDto request);


    /**
     * 沿独立稳定命令订正历史成本引用，不执行实物出入库。
     *
     * @param request 持久化的原任务页命令
     * @return WMS已提交原请求摘要
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/cost-facts/algorithm/correct")
    BaseResult<String> correctAlgorithmCosts(@RequestBody AlgorithmCostRepairReqDto request);

    /**
     * 以WMS唯一键屏障封存原算法命令，返回原提交或永久取消证明。
     *
     * @param request 固化页命令
     * @return 已提交摘要，无回执返回空串
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/cost-facts/algorithm/seal")
    BaseResult<String> sealAlgorithmCosts(@RequestBody AlgorithmCostRepairReqDto request);

    /**
     * 只读查询原算法订正回执。
     *
     * @param request 固化页命令
     * @return 已提交摘要
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/cost-facts/algorithm/receipt")
    BaseResult<String> algorithmCostReceipt(@RequestBody AlgorithmCostRepairReqDto request);

    /**
     * 读取有界成本来源组。
     *
     * @param request 认证范围
     * @return 完整来源事实
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/cost-facts/query")
    BaseResult<MigrationCostRepairFactsRespDto> queryCostRepairFacts(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 明确ID核验历史成本流水存在性和全部有效迁移来源，不执行业务写入。
     *
     * @param request 认证身份及至多500个入出库流水明细ID
     * @return 当前完整实物身份，缺失仍返回请求ID
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/cost-facts/movements/query")
    BaseResult<List<Map<String, Object>>> queryCostMovementEvidence(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 处理拣货、货权或电商补修的一页。
     *
     * @param request 明确范围、预检身份与游标
     * @return 已提交的对象与页回执
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/facts/process")
    BaseResult<InventoryRepairBatchRespDto> processInventoryFactRepair(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 查询拣货、货权或电商原页已提交结果，禁止以重新执行代替查询。
     *
     * @param request 原任务范围及页起点
     * @return 已持久化的结果
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/facts/query")
    BaseResult<InventoryRepairBatchRespDto> queryInventoryFactRepair(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 永久取消原类型3拣货执行页；正常已提交页返回原结果，不重放业务。
     *
     * @param request 原任务身份、范围、页起点及人工封存原因
     * @return 原正常页或已持久化取消证明
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/facts/cancel")
    BaseResult<InventoryRepairBatchRespDto> cancelInventoryFactRepair(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 处理独立库存补链任务的一页，不调用迁移回放。
     *
     * @param request 原任务身份、范围和游标
     * @return 业务与审计已提交的结果
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/receipt-batches/process")
    BaseResult<InventoryRepairBatchRespDto> processReceiptBatchRepair(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 只查询原任务页的已提交结果，用于远程结果未知的核对。
     *
     * @param request 原任务身份和页起点
     * @return 已持久化的对象结果
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/receipt-batches/query")
    BaseResult<InventoryRepairBatchRespDto> queryReceiptBatchRepair(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 永久取消原类型8执行页；已提交页返回原结果，取消结果不得当作正常空页归集。
     *
     * @param request 原任务范围、页起点及人工收尾原因
     * @return 已提交的取消证明或原正常页回执
     */
    @PostMapping("/internal/wms/v1/inventory-repairs/receipt-batches/cancel")
    BaseResult<InventoryRepairBatchRespDto> cancelReceiptBatchRepair(@RequestBody InventoryRepairBatchReqDto request);

    /**
     * 创建或幂等返回 WMS 迁移批次。
     *
     * @param request 预检查请求
     * @return WMS 批次响应
     */
    @PostMapping("/internal/wms/v1/migrations/precheck")
    BaseResult<MigrationPrecheckRespDto> precheck(@RequestBody MigrationPrecheckReqDto request);

    /**
     * 接收一个不可变来源分片。
     *
     * @param request 来源分片请求
     * @return 接收响应
     */
    @PostMapping("/internal/wms/v1/migrations/source-fragments/accept")
    BaseResult<MigrationSourceFragmentAcceptRespDto> acceptSourceFragment(
            @RequestBody MigrationSourceFragmentAcceptReqDto request);

    /**
     * 封存全部来源分片。
     *
     * @param request 来源封存请求
     * @return 封存响应
     */
    @PostMapping("/internal/wms/v1/migrations/sources/seal")
    BaseResult<MigrationSourceSealRespDto> sealSources(@RequestBody MigrationSourceSealReqDto request);

    /**
     * 受理 WMS 后台历史回放。
     *
     * @param request 执行请求
     * @return 执行受理结果
     */
    @PostMapping("/internal/wms/v1/migrations/execute")
    BaseResult<MigrationExecuteRespDto> execute(@RequestBody MigrationExecuteReqDto request);

    /**
     * 查询 WMS 迁移批次状态。
     *
     * @param request 状态查询请求
     * @return 状态响应
     */
    @PostMapping("/internal/wms/v1/migrations/status")
    BaseResult<MigrationStatusRespDto> status(@RequestBody MigrationStatusReqDto request);

    /**
     * 分页查询 WMS 迁移问题。
     *
     * @param request 问题分页请求
     * @return 问题分页响应
     */
    @PostMapping("/internal/wms/v1/migrations/issues/page")
    BaseResult<Page<MigrationIssuePageRespDto>> pageIssues(@RequestBody MigrationIssuePageReqDto request);

    /**
     * 受理 WMS 迁移对账。
     *
     * @param request 对账请求
     * @return 对账响应
     */
    @PostMapping("/internal/wms/v1/migrations/reconcile")
    BaseResult<MigrationReconcileRespDto> reconcile(@RequestBody MigrationReconcileReqDto request);

    /**
     * 分页查询 WMS 对账差异。
     *
     * @param request 对账差异分页请求
     * @return 对账差异分页响应
     */
    @PostMapping("/internal/wms/v1/migrations/reconcile/differences/page")
    BaseResult<Page<MigrationReconcileDifferencePageRespDto>> pageReconciliationDifferences(
            @RequestBody MigrationReconcileDifferencePageReqDto request);

    /**
     * 查询固定编号的 WMS 成本事实分片。
     *
     * @param request 成本事实分片请求
     * @return 成本事实分片响应
     */
    @PostMapping("/internal/wms/v1/migrations/cost-facts/fragments/query")
    BaseResult<MigrationCostFactFragmentRespDto> queryCostFactFragment(
            @RequestBody MigrationCostFactFragmentQueryReqDto request);

    /**
     * 查询批次已冻结成本事实的 scope 拉取清单。
     *
     * @param request scope 清单查询请求
     * @return scope 汇总清单
     */
    @PostMapping("/internal/wms/v1/migrations/cost-facts/scopes/query")
    BaseResult<List<MigrationCostFactScopeRespDto>> queryCostFactScopes(
            @RequestBody MigrationCostFactScopeQueryReqDto request);

    /**
     * 接收 ERP 成本结果分片。
     *
     * @param request 成本结果分片请求
     * @return 成本结果分片响应
     */
    @PostMapping("/internal/wms/v1/migrations/cost-results/fragments/accept")
    BaseResult<MigrationCostResultFragmentAcceptRespDto> acceptCostResultFragment(
            @RequestBody MigrationCostResultFragmentAcceptReqDto request);

    /**
     * 封存 ERP 成本结果。
     *
     * @param request 成本结果封存请求
     * @return 成本结果封存响应
     */
    @PostMapping("/internal/wms/v1/migrations/cost-results/seal")
    BaseResult<MigrationCostResultSealRespDto> sealCostResults(
            @RequestBody MigrationCostResultSealReqDto request);

    /**
     * 全量物理废弃并清理 WMS 侧全部迁移批次（无入参，不论状态）。
     *
     * @return 各批次废弃响应
     */
    @PostMapping("/internal/wms/v1/migrations/discard")
    BaseResult<java.util.List<MigrationDiscardRespDto>> discardAll();

    /**
     * 受理 WMS 迁移拣货归属纠正（改挂 MIG-PICK 明细并回填分配已拣状态，幂等）。
     *
     * @return 纠正结果统计
     */
    @PostMapping("/internal/wms/v1/migrations/picking-allocation-realign")
    BaseResult<PickingAllocationRealignRespDto> realignPickingAllocations();

    /**
     * 受理 WMS 迁移货权归属维度转正修数（公共归属划转专项，数量守恒，幂等）。
     *
     * @return 修复结果统计
     */
    @PostMapping("/internal/wms/v1/migrations/ownership-specialize/repair")
    BaseResult<OwnershipSpecializeRepairRespDto> repairOwnershipSpecialize();

    /**
     * WMS 迁移货权归属维度转正预检（只读统计断层桶）。
     *
     * @return 断层统计
     */
    @PostMapping("/internal/wms/v1/migrations/ownership-specialize/precheck")
    BaseResult<OwnershipSpecializeRepairRespDto> precheckOwnershipSpecialize();

    /**
     * 受理 WMS 迁移电商占用行锚修正（CAS 改写行锚并重算占用聚合，幂等，支持演练）。
     *
     * @param request 修正请求
     * @return 修正结果统计
     */
    @PostMapping("/internal/wms/v1/migrations/ecommerce-anchor/repair")
    BaseResult<EcommerceAnchorRepairRespDto> repairEcommerceAnchors(
            @RequestBody EcommerceAnchorRepairReqDto request);
}

