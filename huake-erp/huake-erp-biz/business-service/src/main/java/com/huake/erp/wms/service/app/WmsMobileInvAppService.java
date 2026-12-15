package com.huake.erp.wms.service.app;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.resp.ProductSkuListResp;
import com.huake.erp.system.api.dto.WmsUserCandidatePageReqDto;
import com.huake.erp.system.api.dto.WmsUserCandidatePageRespDto;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.api.dto.InventoryBalanceQueryItemDto;
import com.huake.erp.wms.api.dto.InventoryMovementPageReqDto;
import com.huake.erp.wms.api.dto.InventoryMovementPageRespDto;
import com.huake.erp.wms.api.dto.StockedSkuPageRespDto;
import com.huake.erp.wms.api.dto.StocktakeInventoryDetailPageReqDto;
import com.huake.erp.wms.api.dto.StocktakeInventoryDetailPageRespDto;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.req.WmsMobileInvBatchReqVo;
import com.huake.erp.wms.vo.req.WmsMobileInvListReqVo;
import com.huake.erp.wms.vo.req.WmsMobileInvRecordReqVo;
import com.huake.erp.wms.vo.req.WmsMobileInvWarehouseReqVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvBatchInfoRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvBatchPositionRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvBatchRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvListRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvRecordRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvWarehouseRespVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvStatsCount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 手机端库存余额查询服务。
 *
 * <p>库存数据全部来自 WMS 新架构（经 {@link WmsInvRemoteQueryService} 门面）：
 * 产品列表由 WMS 按现存大于 0 的 SKU 数据库分页，产品中心可见集合作为收敛范围，再批量补产品展示信息；
 * 仓库明细按 SKU+仓库统计；出入库记录映射库存变动分页；批次信息按仓位批次账面明细聚合。</p>
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@Slf4j
@Service
public class WmsMobileInvAppService {

    /**
     * 账面批次明细分页大小，与盘点导入读取口径一致。
     */
    private static final long STOCKTAKE_PAGE_SIZE = 200L;

    /**
     * 单仓库账面批次明细最大读取页数。
     */
    private static final int MAX_STOCKTAKE_PAGE_LOOPS = 20;

    /**
     * 出入库记录默认时间窗（月）：WMS 变动查询按生效时间圈定范围。
     */
    private static final int RECORD_DEFAULT_MONTHS = 12;

    /**
     * 制单人姓名匹配的分页大小：与 ERP 用户候选接口的页大小上限对齐。
     */
    private static final int CREATOR_MATCH_PAGE_SIZE = 100;

    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private SysWarehouseService sysWarehouseService;
    @Resource
    private SysUserQueryService sysUserQueryService;

    /**
     * 手机端库存余额产品分页：WMS 库存侧按现存大于 0 的 SKU 数据库分页，再批量补产品展示信息。
     *
     * <p>产品中心可见集合（含关键词命中）作为 WMS 分页的收敛范围；可用数量为 WMS 余额明细
     * 可用列合计，与仓库明细的完整口径（效期策略、盘点保护、未分配占用扣减）存在差异。</p>
     *
     * @param reqVo 查询条件
     * @return 产品分页
     */
    public BaseResult<Page<WmsMobileInvListRespVo>> list(WmsMobileInvListReqVo reqVo) {
        log.info("手机端库存余额产品分页，keyword：{}，pageNum：{}，pageSize：{}",
                reqVo.getKeyword(), reqVo.getPageNum(), reqVo.getPageSize());
        // 1. 查产品中心可见 SKU 集合（含关键词过滤），作为 WMS 库存分页的收敛范围。
        ProductPageSelVo select = new ProductPageSelVo();
        select.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        select.setKeyword(reqVo.getKeyword());
        List<Long> visibleSkuIds = pdInfoSpuService.selectVisibleSkuIds(select);
        Page<WmsMobileInvListRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (CollUtil.isEmpty(visibleSkuIds)) {
            page.setRecords(new ArrayList<>());
            page.setTotal(0L);
            log.info("手机端库存余额产品分页完成，keyword：{}，无可见产品", reqVo.getKeyword());
            return BaseResult.ofSuccess(page);
        }
        // 2. WMS 库存侧数据库分页：现存大于 0 的 SKU，库存最近变动优先，total 与行集同口径。
        Page<StockedSkuPageRespDto> stockedPage = wmsInvRemoteQueryService.stockedSkuPage(
                visibleSkuIds, reqVo.getPageNum(), reqVo.getPageSize());
        page.setTotal(stockedPage.getTotal());
        // 3. 批量补本页产品展示信息（编码、名称、主图、分类），产品中心不可见的 SKU 不进入列表。
        Map<Long, ProductSkuListResp> productMap = pdInfoSpuService
                .findMobileInvRowsBySkuIds(select.getOrgId(),
                        stockedPage.getRecords().stream().map(StockedSkuPageRespDto::getSkuPdId).toList())
                .stream()
                .collect(Collectors.toMap(ProductSkuListResp::getSkuPdId, Function.identity(), (left, right) -> left));
        List<WmsMobileInvListRespVo> rows = new ArrayList<>();
        for (StockedSkuPageRespDto stocked : stockedPage.getRecords()) {
            ProductSkuListResp product = productMap.get(stocked.getSkuPdId());
            if (product == null) {
                continue;
            }
            rows.add(toInvListRespVo(product, stocked));
        }
        page.setRecords(rows);
        log.info("手机端库存余额产品分页完成，keyword：{}，pageNum：{}，total：{}，本页记录数：{}",
                reqVo.getKeyword(), reqVo.getPageNum(), page.getTotal(), rows.size());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 手机端库存余额仓库明细：按 SKU+仓库统计库存/可用/冻结数量，关键词过滤仓库名。
     *
     * @param reqVo 查询条件
     * @return 仓库明细分页
     */
    public BaseResult<Page<WmsMobileInvWarehouseRespVo>> warehouses(WmsMobileInvWarehouseReqVo reqVo) {
        log.info("手机端库存余额仓库明细，skuPdId：{}，keyword：{}", reqVo.getSkuPdId(), reqVo.getKeyword());
        // 1. SKU+仓库维度统计（全部仓库类型），仅保留有库存的仓库。
        List<WmsInvStatsCount> statsRows = stockedWarehouseStats(reqVo.getSkuPdId());
        Page<WmsMobileInvWarehouseRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (statsRows.isEmpty()) {
            page.setRecords(new ArrayList<>());
            page.setTotal(0L);
            return BaseResult.ofSuccess(page);
        }
        // 2. 补仓库信息与产品中文规格。
        Map<Long, SysWarehouse> warehouseMap = sysWarehouseService
                .listByIds(statsRows.stream().map(WmsInvStatsCount::getWarehouseId).toList()).stream()
                .collect(Collectors.toMap(SysWarehouse::getWarehouseId, Function.identity()));
        Long pdId = statsRows.get(0).getPdId();
        PdInfoSpu pdInfoSpu = pdId == null ? null : pdInfoSpuService.getById(pdId);
        String specsCnName = pdInfoSpu == null ? null : pdInfoSpu.getSpecsCnName();
        // 3. 组装行并按关键词过滤仓库名。
        List<WmsMobileInvWarehouseRespVo> rows = new ArrayList<>();
        for (WmsInvStatsCount stats : statsRows) {
            SysWarehouse warehouse = warehouseMap.get(stats.getWarehouseId());
            String whsName = warehouse == null ? null : warehouse.getWarehouseName();
            if (StrUtil.isNotBlank(reqVo.getKeyword())
                    && (whsName == null || !whsName.contains(reqVo.getKeyword().trim()))) {
                continue;
            }
            rows.add(toInvWarehouseRespVo(stats, whsName,
                    warehouse == null ? null : warehouse.getWarehouseType(), specsCnName));
        }
        // 4. 内存分页返回。
        int fromIndex = Math.min((reqVo.getPageNum() - 1) * reqVo.getPageSize(), rows.size());
        int toIndex = Math.min(reqVo.getPageNum() * reqVo.getPageSize(), rows.size());
        page.setRecords(new ArrayList<>(rows.subList(fromIndex, toIndex)));
        page.setTotal(rows.size());
        // 5. 仅为本页行填充该仓库内的批次卡片，点开仓库卡片即得批次信息，无需二次请求。
        page.getRecords().forEach(row -> row.setBatches(
                warehouseBatchCards(reqVo.getSkuPdId(), pdId, row.getWhsId())));
        log.info("手机端库存余额仓库明细完成，skuPdId：{}，仓库数：{}，本页记录数：{}",
                reqVo.getSkuPdId(), rows.size(), page.getRecords().size());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 手机端库存余额出入库记录：映射 WMS 库存变动分页，最新在前，默认近一年时间窗。
     *
     * @param reqVo 查询条件
     * @return 出入库记录分页
     */
    public BaseResult<Page<WmsMobileInvRecordRespVo>> records(WmsMobileInvRecordReqVo reqVo) {
        log.info("手机端库存余额出入库记录，skuPdId：{}，whsId：{}，typeList：{}，keyword：{}，appKeyword：{}",
                reqVo.getSkuPdId(), reqVo.getWhsId(), reqVo.getTypeList(), reqVo.getKeyword(),
                reqVo.getAppKeyword());
        // 1. 组装库存变动查询：类型 1 入库/5 出库映射为变动方向，最新在前。
        InventoryMovementPageReqDto request = new InventoryMovementPageReqDto();
        request.setPageNum(reqVo.getPageNum().longValue());
        request.setPageSize(reqVo.getPageSize().longValue());
        request.setSkuPdId(reqVo.getSkuPdId());
        request.setWarehouseId(reqVo.getWhsId());
        request.setChangeDirections(mapChangeDirections(reqVo.getTypeList()));
        // keyword 与 appKeyword 等价，均为"单据编号 OR 制单人姓名"检索，前端无需改造。
        String keyword = StrUtil.isBlank(reqVo.getKeyword()) ? null : reqVo.getKeyword().trim();
        String appKeyword = StrUtil.isBlank(reqVo.getAppKeyword()) ? null : reqVo.getAppKeyword().trim();
        String searchKeyword = keyword != null ? keyword : appKeyword;
        request.setBusinessBillCodeLike(searchKeyword);
        request.setSystemBatchNo(StrUtil.isBlank(reqVo.getSystemBatchNo()) ? null : reqVo.getSystemBatchNo().trim());
        request.setExternalBatchNo(StrUtil.isBlank(reqVo.getExternalBatchNo()) ? null
                : reqVo.getExternalBatchNo().trim());
        request.setLatestFirst(true);
        request.setStartTime(LocalDateTime.now().minusMonths(RECORD_DEFAULT_MONTHS));
        request.setEndTime(LocalDateTime.now().plusMinutes(5));
        // 关键词同时匹配制单人姓名：候选取该条件下流水实际出现的制单人（单据中的制单人），
        // 再在 ERP 用户目录按组织限域匹配姓名，命中 ID 与单据编号在 WMS 侧按 OR 组合。
        if (searchKeyword != null) {
            InventoryMovementPageReqDto candidateRequest = new InventoryMovementPageReqDto();
            candidateRequest.setSkuPdId(reqVo.getSkuPdId());
            candidateRequest.setWarehouseId(reqVo.getWhsId());
            candidateRequest.setChangeDirections(request.getChangeDirections());
            candidateRequest.setStartTime(request.getStartTime());
            candidateRequest.setEndTime(request.getEndTime());
            List<Long> creatorIds = matchedSourceBillCreatorIds(candidateRequest, searchKeyword);
            if (!creatorIds.isEmpty()) {
                request.setBusinessBillCreatorIds(creatorIds);
            }
        }
        Page<InventoryMovementPageRespDto> movementPage = wmsInvRemoteQueryService.inventoryMovementPage(request);
        // 2. 批量补制单人姓名。
        List<Long> creatorIds = movementPage.getRecords().stream()
                .map(record -> record.getSourceBill() == null ? null : record.getSourceBill().getBusinessBillCreatorId())
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, SysUser> userMap = creatorIds.isEmpty() ? Map.of()
                : sysUserQueryService.getUserMapByUserIds(creatorIds);
        // 3. 映射为老契约字段并补充批次字段。
        List<WmsMobileInvRecordRespVo> rows = movementPage.getRecords().stream()
                .map(record -> toInvRecordRespVo(record, userMap)).toList();
        Page<WmsMobileInvRecordRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page.setRecords(new ArrayList<>(rows));
        page.setTotal(movementPage.getTotal());
        log.info("手机端库存余额出入库记录完成，skuPdId：{}，total：{}，本页记录数：{}",
                reqVo.getSkuPdId(), movementPage.getTotal(), rows.size());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 在"单据中的制单人"范围内按姓名匹配关键词：候选取自流水实际出现的制单人，
     * 复用 WMS 漏斗的用户候选查询（组织限域、姓名模糊命中）。
     *
     * @param candidateRequest 制单人候选的流水查询条件
     * @param keyword 检索关键词
     * @return 命中姓名的制单人 ID 集合
     */
    private List<Long> matchedSourceBillCreatorIds(InventoryMovementPageReqDto candidateRequest, String keyword) {
        List<Long> candidateIds = wmsInvRemoteQueryService.inventoryMovementSourceBillCreatorIds(candidateRequest);
        if (candidateIds.isEmpty()) {
            return List.of();
        }
        List<Long> matched = new ArrayList<>();
        int pageNum = 1;
        long total;
        do {
            WmsUserCandidatePageReqDto candidateQuery = new WmsUserCandidatePageReqDto();
            candidateQuery.setUserIds(candidateIds);
            candidateQuery.setKeyword(keyword);
            candidateQuery.setPageNum(pageNum);
            candidateQuery.setPageSize(CREATOR_MATCH_PAGE_SIZE);
            WmsUserCandidatePageRespDto candidatePage = sysUserQueryService.pageWmsUserCandidates(candidateQuery);
            if (candidatePage.getRecords() != null) {
                candidatePage.getRecords().forEach(user -> matched.add(user.getUserId()));
            }
            total = candidatePage.getTotal();
            pageNum++;
        } while ((long) (pageNum - 1) * CREATOR_MATCH_PAGE_SIZE < total);
        return matched.stream().distinct().toList();
    }

    /**
     * 手机端库存余额批次信息：头部产品信息 + 按系统批次+批次来源+外部批次聚合卡片，卡片内按仓位合并库存数量。
     *
     * @param reqVo 查询条件
     * @return 批次信息页（产品头部 + 批次卡片列表）
     */
    public BaseResult<WmsMobileInvBatchInfoRespVo> batches(WmsMobileInvBatchReqVo reqVo) {
        log.info("手机端库存余额批次信息，skuPdId：{}，keyword：{}", reqVo.getSkuPdId(), reqVo.getKeyword());
        // 1. 头部产品信息：SKU 编码取 SKU 行，产品编码/规格取产品表。
        PdInfoSku pdInfoSku = pdInfoSkuService.getById(reqVo.getSkuPdId());
        PdInfoSpu pdInfoSpu = pdInfoSku == null ? null : pdInfoSpuService.getById(pdInfoSku.getPdId());
        WmsMobileInvBatchInfoRespVo respVo = new WmsMobileInvBatchInfoRespVo();
        respVo.setPdCode(pdInfoSpu == null ? null : pdInfoSpu.getPdCode());
        respVo.setSkuPdCode(pdInfoSku == null ? null : pdInfoSku.getSkuPdCode());
        respVo.setSpecsCnName(pdInfoSpu == null ? null : pdInfoSpu.getSpecsCnName());
        respVo.setBatches(new ArrayList<>());
        // 2. 定位该 SKU 有库存的仓库与产品 id，无库存时仅返回头部。
        List<WmsInvStatsCount> statsRows = stockedWarehouseStats(reqVo.getSkuPdId());
        if (statsRows.isEmpty()) {
            return BaseResult.ofSuccess(respVo);
        }
        Long pdId = pdInfoSku == null ? statsRows.get(0).getPdId() : pdInfoSku.getPdId();
        // 3. 逐仓库读取仓位批次账面明细（positionCode/批次来源已由 WMS 填充），跨仓合并为批次卡片。
        List<StocktakeInventoryDetailPageRespDto> details = new ArrayList<>();
        for (WmsInvStatsCount stats : statsRows) {
            details.addAll(readWarehouseBatchDetails(reqVo.getSkuPdId(), pdId, stats.getWarehouseId()));
        }
        List<WmsMobileInvBatchRespVo> cards = buildBatchCards(details);
        // 4. 关键词过滤系统/外部批次号后返回。
        String keyword = StrUtil.isBlank(reqVo.getKeyword()) ? null : reqVo.getKeyword().trim();
        List<WmsMobileInvBatchRespVo> filteredCards = cards.stream()
                .filter(card -> keyword == null
                        || (card.getSystemBatchNo() != null && card.getSystemBatchNo().contains(keyword))
                        || (card.getExternalBatchNo() != null && card.getExternalBatchNo().contains(keyword)))
                .toList();
        respVo.setBatches(new ArrayList<>(filteredCards));
        log.info("手机端库存余额批次信息完成，skuPdId：{}，批次卡片数：{}", reqVo.getSkuPdId(), filteredCards.size());
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 查询单个仓库内 SKU 的批次卡片，供仓库明细行内嵌展示。
     */
    private List<WmsMobileInvBatchRespVo> warehouseBatchCards(Long skuPdId, Long pdId, Long warehouseId) {
        return buildBatchCards(readWarehouseBatchDetails(skuPdId, pdId, warehouseId));
    }

    /**
     * 逐页读取单仓库的仓位批次账面明细，用于批次卡片聚合。
     */
    private List<StocktakeInventoryDetailPageRespDto> readWarehouseBatchDetails(
            Long skuPdId, Long pdId, Long warehouseId) {
        List<StocktakeInventoryDetailPageRespDto> details = new ArrayList<>();
        long pageNum = 1;
        Page<StocktakeInventoryDetailPageRespDto> page;
        do {
            StocktakeInventoryDetailPageReqDto request = new StocktakeInventoryDetailPageReqDto();
            request.setWarehouseId(warehouseId);
            request.setPdId(pdId);
            request.setSkuPdId(skuPdId);
            request.setPageNum(pageNum);
            request.setPageSize(STOCKTAKE_PAGE_SIZE);
            page = wmsInvRemoteQueryService.stocktakeInventoryDetailPage(request);
            details.addAll(page.getRecords());
        } while (page.getRecords().size() == STOCKTAKE_PAGE_SIZE && ++pageNum <= MAX_STOCKTAKE_PAGE_LOOPS);
        return details;
    }

    /**
     * 按 系统批次号+批次来源+外部批次号 聚合批次卡片：卡片合计与仓位行数量均按账面数量求和。
     */
    private List<WmsMobileInvBatchRespVo> buildBatchCards(List<StocktakeInventoryDetailPageRespDto> details) {
        Map<String, WmsMobileInvBatchRespVo> cardMap = new LinkedHashMap<>();
        Map<String, Map<Long, WmsMobileInvBatchPositionRespVo>> cardPositionMap = new LinkedHashMap<>();
        for (StocktakeInventoryDetailPageRespDto detail : details) {
            String cardKey = batchCardKey(detail);
            WmsMobileInvBatchRespVo card = cardMap.get(cardKey);
            if (card == null) {
                card = new WmsMobileInvBatchRespVo();
                card.setSystemBatchNo(detail.getSystemBatchNo());
                card.setExternalBatchNo(detail.getExternalBatchNo());
                card.setSystemBatchType(detail.getBatchSourceType());
                card.setTotalCount(nvl(detail.getBookQty()));
                card.setPositions(new ArrayList<>());
                cardMap.put(cardKey, card);
                cardPositionMap.put(cardKey, new LinkedHashMap<>());
            } else {
                card.setTotalCount(card.getTotalCount().add(nvl(detail.getBookQty())));
            }
            Map<Long, WmsMobileInvBatchPositionRespVo> positionMap = cardPositionMap.get(cardKey);
            WmsMobileInvBatchPositionRespVo position = positionMap.get(detail.getPositionId());
            if (position == null) {
                position = new WmsMobileInvBatchPositionRespVo();
                position.setPositionId(detail.getPositionId());
                position.setPositionCode(detail.getPositionCode());
                position.setInventoryQty(nvl(detail.getBookQty()));
                positionMap.put(detail.getPositionId(), position);
                card.getPositions().add(position);
            } else {
                position.setInventoryQty(position.getInventoryQty().add(nvl(detail.getBookQty())));
            }
        }
        return new ArrayList<>(cardMap.values());
    }

    /**
     * 查询 SKU 有库存的仓库统计行，按仓库 id 排序。
     *
     * <p>WMS 余额批量查询返回行的仓库维度是请求回显，必须逐仓库传 warehouseId 才能拿到仓库维度拆分；
     * 未传时仅返回全仓汇总行。因此按本组织仓库列表逐仓构造查询项，一次批量查询。</p>
     */
    private List<WmsInvStatsCount> stockedWarehouseStats(Long skuPdId) {
        List<SysWarehouse> warehouses = sysWarehouseService.lambdaQuery()
                .eq(SysWarehouse::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .eq(SysWarehouse::getDeleteFlag, 0)
                .list();
        if (CollUtil.isEmpty(warehouses)) {
            return List.of();
        }
        // WMS 返回行的 pdId 是请求回显，本查询项未传 pdId，需按 SKU 反查补齐（warehouses 规格名、batches 内部分页都要用）
        PdInfoSku pdInfoSku = pdInfoSkuService.getById(skuPdId);
        Long pdId = pdInfoSku == null ? null : pdInfoSku.getPdId();
        List<InventoryBalanceQueryItemDto> items = warehouses.stream().map(warehouse -> {
            InventoryBalanceQueryItemDto item = new InventoryBalanceQueryItemDto();
            item.setRequestKey(String.valueOf(warehouse.getWarehouseId()));
            item.setSkuPdId(skuPdId);
            item.setWarehouseId(warehouse.getWarehouseId());
            item.setWarehouseType(warehouse.getWarehouseType());
            return item;
        }).toList();
        return wmsInvRemoteQueryService
                .balanceBatchQuery(SecurityUtil.getSimpleUser().getOrgId(), items).stream()
                .map(balance -> {
                    WmsInvStatsCount stats = new WmsInvStatsCount();
                    stats.setSkuPdId(skuPdId);
                    stats.setPdId(pdId);
                    stats.setWarehouseId(Objects.requireNonNullElse(balance.getWarehouseId(), 0L));
                    stats.setWarehouseType(balance.getWarehouseType());
                    stats.setInvCount(Objects.requireNonNullElse(balance.getInventoryQty(), BigDecimal.ZERO));
                    stats.setAvlCount(Objects.requireNonNullElse(balance.getAvailableQty(), BigDecimal.ZERO));
                    stats.setFrzCount(Objects.requireNonNullElse(balance.getUnallocatedReservedQty(), BigDecimal.ZERO)
                            .add(Objects.requireNonNullElse(balance.getAllocatedQty(), BigDecimal.ZERO))
                            .add(Objects.requireNonNullElse(balance.getPickedPendingQty(), BigDecimal.ZERO)));
                    stats.setLockCount(Objects.requireNonNullElse(balance.getLockedQty(), BigDecimal.ZERO));
                    return stats;
                })
                .filter(stats -> stats.getWarehouseId() != null && stats.getWarehouseId() > 0)
                .filter(stats -> nvl(stats.getInvCount()).compareTo(BigDecimal.ZERO) > 0
                        || nvl(stats.getAvlCount()).compareTo(BigDecimal.ZERO) > 0
                        || nvl(stats.getFrzCount()).compareTo(BigDecimal.ZERO) > 0)
                .sorted(Comparator.comparing(WmsInvStatsCount::getWarehouseId))
                .toList();
    }

    /**
     * 老记录类型映射变动方向：1 入库映射 1（库存增加），5 出库映射 2（库存减少），其余查全部出入。
     */
    private List<Integer> mapChangeDirections(List<Integer> typeList) {
        boolean hasIn = CollUtil.contains(typeList, 1);
        boolean hasOut = CollUtil.contains(typeList, 5);
        if (hasIn && !hasOut) {
            return List.of(1);
        }
        if (hasOut && !hasIn) {
            return List.of(2);
        }
        return List.of(1, 2);
    }

    private WmsMobileInvListRespVo toInvListRespVo(ProductSkuListResp record, StockedSkuPageRespDto stocked) {
        WmsMobileInvListRespVo respVo = new WmsMobileInvListRespVo();
        respVo.setPdId(record.getPdId());
        respVo.setSkuPdId(record.getSkuPdId());
        respVo.setPdImg(record.getPdMainPath());
        respVo.setPdCnName(record.getPdCnName());
        respVo.setPdEnName(record.getPdEnName());
        respVo.setPdCode(record.getPdCode());
        respVo.setSkuPdCode(record.getSkuPdCode());
        respVo.setAvlCount(stocked == null ? BigDecimal.ZERO : nvl(stocked.getAvailableQty()));
        respVo.setPdCategories(record.getCategoryCnName());
        respVo.setPdCnModel(record.getPdCnModel());
        return respVo;
    }

    private WmsMobileInvWarehouseRespVo toInvWarehouseRespVo(WmsInvStatsCount stats, String whsName,
                                                             Integer warehouseType, String specsCnName) {
        WmsMobileInvWarehouseRespVo respVo = new WmsMobileInvWarehouseRespVo();
        respVo.setSkuPdId(stats.getSkuPdId());
        respVo.setWhsId(stats.getWarehouseId());
        respVo.setWhsName(whsName);
        respVo.setWhsType(warehouseType);
        respVo.setWhsTypeName(warehouseType != null && WarehouseTypeEnum.check(warehouseType)
                ? WarehouseTypeEnum.getNameByType(warehouseType) : null);
        respVo.setInvCount(nvl(stats.getInvCount()));
        respVo.setAvlCount(nvl(stats.getAvlCount()));
        respVo.setFrzCount(nvl(stats.getFrzCount()));
        respVo.setSpecsCnName(specsCnName);
        return respVo;
    }

    private WmsMobileInvRecordRespVo toInvRecordRespVo(InventoryMovementPageRespDto record,
                                                       Map<Long, SysUser> userMap) {
        WmsMobileInvRecordRespVo respVo = new WmsMobileInvRecordRespVo();
        respVo.setPositionCode(record.getPositionCode());
        respVo.setOperateTime(record.getOccurredAt() == null ? null
                : Date.from(record.getOccurredAt().atZone(ZoneId.systemDefault()).toInstant()));
        respVo.setOrderCode(record.getSourceBill() == null ? null : record.getSourceBill().getBusinessBillCode());
        respVo.setOrderType(record.getSourceBill() == null ? null : record.getSourceBill().getBusinessBillType());
        respVo.setOperateType(record.getChangeDirection());
        respVo.setOperateCount(record.getQuantity());
        Long creatorId = record.getSourceBill() == null ? null
                : record.getSourceBill().getBusinessBillCreatorId();
        SysUser creator = creatorId == null ? null : userMap.get(creatorId);
        respVo.setOrderCreateName(creator == null ? null : creator.getRealName());
        respVo.setSystemBatchNo(record.getSystemBatchNo());
        respVo.setExternalBatchNo(record.getExternalBatchNo());
        respVo.setSystemBatchType(record.getSystemBatchType());
        return respVo;
    }

    /**
     * 批次卡片合并键：系统批次号|批次来源|外部批次号，null 归一为空串，避免同批次拆卡。
     */
    private String batchCardKey(StocktakeInventoryDetailPageRespDto detail) {
        return Objects.requireNonNullElse(detail.getSystemBatchNo(), "") + "|"
                + Objects.requireNonNullElse(detail.getBatchSourceType(), 0) + "|"
                + Objects.requireNonNullElse(detail.getExternalBatchNo(), "");
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
