package com.huake.erp.fms.service.filing;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsDeclaration;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsDetailRespVo;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsDeclarationMapper;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationBatchMapper;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationItemMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialFileMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingWarnRuleMapper;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationBatch;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationItem;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterial;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterialFile;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingWarnRule;
import com.huake.erp.fms.filing.enums.FilingMaterialStatusEnum;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.fms.filing.vo.req.FilingPageReqVo;
import com.huake.erp.fms.filing.vo.resp.FilingPageRespVo;
import com.huake.erp.fms.filing.vo.resp.FmsTaxRefundFilingDetailRespVo;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.service.customsgoods.FmsTaxRefundCustomsGoodsService;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 退税备案库核心服务——票级登记、列表分页、详情抽屉、8 类资料单元格组装。
 *
 * <p>════════════════════ 整体链路导读（先看这里） ════════════════════</p>
 *
 * <p><b>1. 票级登记</b>：两类导入在写库事务内按组织和 18 位报关单号登记。
 * 首次登记初始化主表和资料，已有有效备案票时跳过主表写入和资料同步。</p>
 *
 * <p><b>2. 来源删除</b>：保留仍有效的原登记来源，原来源消失时回落到剩余有效来源。
 * 两类来源均消失时，退登记并清理备案资料。</p>
 *
 * <p><b>3. 列表数据怎么展示(page + XML 主 SQL)</b>：主表只存归属,列表 18 列中除
 * 创建人并集/登记时间外<b>全部实时关联取数不落库</b>(出口/申报日期、合同号查货物报关单;
 * 销售人员/客户名称/系统报关单/关联销售单号查电子报关单;批次号查申报明细→批次)——
 * 来源覆盖导入后列表自动最新,无需任何回写。逾期标记=当前日期>首笔核销时间+预警规则N
 * 且进度&lt;8/8,动态计算。查询按 @DataScope(owner_id) 锚定数据权限。</p>
 *
 * <p><b>4. 8 类资料(资料单元格 + FmsTaxRefundFilingMaterialSyncService 重建)</b>：
 * 资料行/文件是备案库持有的引用（file_source=1 用户上传、2 来源单据附件），文件本体
 * 始终只在文件服务存一份;来源模块任何附件变动<b>不埋点</b>,资料弹框/详情打开时按关联链
 * 惰性重建(对齐式),详见 builder 包与 SyncService 类头。</p>
 *
 * <p><b>5. 查询入口与编号口径</b>：登记键/详情键统一 18 位报关单号;申报明细侧有两个号码
 * 字段——customs_no(文件原始值,末尾带 3 位商品项号)与 sys_customs_no(去项号后的 18 位),
 * <b>凡与备案库/货物报关单/电子报关单对齐一律用 sys_customs_no</b>(历史上曾因用错 customs_no
 * 导致批次号/到账日期匹配不上,已修正)。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
@Service
public class FmsTaxRefundFilingService {

    /** 登记来源：1 货物报关单 */
    private static final int SOURCE_TYPE_CUSTOMS_GOODS = 1;

    /** 登记来源：2 退税申报单 */
    private static final int SOURCE_TYPE_TAX_REFUND_DECL = 2;

    /**
     * 逾期规则单位 → 天数换算系数。
     *
     * <p><b>时间计算标准(产品确认口径):1周=7天,1月=30天,统一按"天"计算</b>——
     * 不使用日历月语义(MySQL INTERVAL 1 MONTH 按日历推,1月31日+1月=2月28日仅28天,
     * 与"按固定 30 天计时"的标准不符)。列表逾期标记与预警点日期计算共用此口径,
     * 保证"列表标红的票"与"预警记录里的票"判定一致。</p>
     *
     * <p>page() 读规则后把"数值×系数"换算成总天数 overdueDays 传给 XML,
     * XML 内 DATE_ADD(到账日期, INTERVAL #{overdueDays} DAY)——纯 #{} 参数,无 ${} 拼接。</p>
     */


    @Resource
    private FmsTaxRefundFilingMapper filingMapper;
    @Resource
    private FmsTaxRefundFilingMaterialMapper materialMapper;
    @Resource
    private FmsTaxRefundFilingMaterialFileMapper materialFileMapper;
    @Resource
    private FmsTaxRefundFilingMaterialTriggerService materialTriggerService;
    @Resource
    private FmsTaxRefundFilingMaterialSyncService materialSyncService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private FmsTaxRefundFilingWarnRuleMapper warnRuleMapper;
    @Resource
    private FmsTaxRefundCustomsGoodsDeclarationMapper customsGoodsDeclarationMapper;
    @Resource
    private FmsTaxRefundDeclarationItemMapper declarationItemMapper;
    @Resource
    private FmsTaxRefundDeclarationBatchMapper declarationBatchMapper;
    @Resource
    private SysUserMapper sysUserMapper;
    @Resource
    private FmsTaxRefundCustomsGoodsService customsGoodsService;

    /**
     * 退税备案库列表分页查询（默认出口日期倒序,导出勾选/漏斗/关键字/日期切换见 FilingPageReqVo 注释）。
     *
     * <p>执行步骤:</p>
     * <ol>
     *   <li>读逾期规则(组织级一行配置):取"退税后 N 日/周/月",按标准(1周=7天/1月=30天)换算成
     *       总天数 overdueDays 传给 XML;
     *       <b>规则未配置时 overdueDays=null,XML 内 overdueCond 片段恒为假 → 全表逾期标记=0</b>,
     *       不会因为没配置规则而报错;</li>
     *   <li>调 selectFilingPage 一条主 SQL 联报出 18 列(实时取数+进度聚合+逾期标记,
     *       @DataScope 按 owner_id 锚定数据权限);</li>
     *   <li>fillMaterialCells 批量查询当前页资料行、附件引用和单文件元数据，组装 8 类资料单元格。</li>
     * </ol>
     *
     * <p>已知边界:资料单元格读的是 material 表快照——来源附件刚变动、资料弹框还没打开过
     * (重建未触发)时单元格可能滞后,属方案 B(惰性重建)的既定取舍。</p>
     *
     * @param req 分页查询条件（关键字/日期/逾期筛选/进度筛选/资料类型筛选等）
     * @return 分页结果（18 列 + 创建人并集/登记时间）
     */
    public Page<FilingPageRespVo> page(FilingPageReqVo req) {
        if (req.getDateEnd() != null) {
            req.setDateEnd(DateUtil.endOfDay(req.getDateEnd()));
        }
        Map<Integer, List<Integer>> materialStatusFilters = resolveMaterialStatusFilters(req);
        if (req.getSorts() != null) {
            req.setSorts(req.getSorts().stream().filter(Objects::nonNull)
                    .filter(sort -> "exportDate".equals(sort.getSortKey())
                            || "declareDate".equals(sort.getSortKey())
                            || "filingProgress".equals(sort.getSortKey()))
                    .toList());
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        FmsTaxRefundFilingWarnRule rule = warnRuleMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundFilingWarnRule>()
                        .eq(FmsTaxRefundFilingWarnRule::getOrgId, orgId)
                        .orderByAsc(FmsTaxRefundFilingWarnRule::getId))
                .stream().findFirst().orElse(null);
        int overdueDays = FmsTaxRefundFilingWarnService.resolveOverdueDays(rule);
        Page<FilingPageRespVo> result = filingMapper.selectFilingPage(
                new Page<>(req.getPageNum(), req.getPageSize()), req, overdueDays, orgId, materialStatusFilters);
        fillMaterialCells(result.getRecords());
        return result;
    }

    static Map<Integer, List<Integer>> resolveMaterialStatusFilters(FilingPageReqVo req) {
        Map<Integer, List<Integer>> filters = new LinkedHashMap<>();
        for (FilingMaterialTypeEnum type : FilingMaterialTypeEnum.values()) {
            List<FilingMaterialStatusEnum> statuses = switch (type) {
                case SALES_CONTRACT -> req.getSalesContractStatuses();
                case PURCHASE_CONTRACT -> req.getPurchaseContractStatuses();
                case VAT_INVOICE -> req.getVatInvoiceStatuses();
                case CUSTOMS_ORIGINAL -> req.getOriginalsStatuses();
                case RECEIPT_VOUCHER -> req.getReceiptStatuses();
                case TRANSPORT_DOC -> req.getTransportDocStatuses();
                case WAYBILL -> req.getWaybillStatuses();
                case REFUND_SUMMARY -> req.getRefundSummaryStatuses();
            };
            if (CollUtil.isEmpty(statuses)) {
                continue;
            }
            if (statuses.stream().anyMatch(status -> status == null
                    || (status == FilingMaterialStatusEnum.PARTIAL && !type.isOrderBased()))) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            filters.put(type.getValue(), statuses.stream().map(FilingMaterialStatusEnum::getValue).distinct().toList());
        }
        return filters;
    }

    /**
     * 备案库详情抽屉，按票的数据来源分流：
     * <ul>
     *   <li>票存在货物报关单（来源①）：复用货物报关单详情（基本信息 + 商品明细 + 集装箱明细 + 单证原件），
     *       detailSource=1；</li>
     *   <li>票仅有退税申报来源（来源②）：按申报批次 + 申报明细降级组装（detailSource=2），
     *       前端据 detailSource 切换抽屉渲染。</li>
     * </ul>
     * 主表行经 @DataScope 按 owner 数据权限查询——<b>越权与不存在统一按"退税备案记录不存在"(E74209)
     * 拒绝</b>,不区分两种失败(避免向无权限者泄露票是否存在)。详情可见范围 = 列表可见范围。
     *
     * @param id        备案库主键（与 customsNo 二选一）
     * @param customsNo 海关编号（与 id 二选一）
     * @return 详情（detailSource 标识数据来源）
     */
    public FmsTaxRefundFilingDetailRespVo detail(Long id, String customsNo) {
        // 第一步:主表行查询——两个入口都走带 @DataScope 的 XML 查询(MP selectById 无数据权限,勿回退)
        FmsTaxRefundFiling filing = null;
        if (id != null) {
            filing = filingMapper.selectFilingById(id, SecurityUtil.getUser().getOrgId());
        } else if (StrUtil.isNotBlank(customsNo)) {
            filing = filingMapper.selectFilingByCustomsNo(customsNo.trim(), SecurityUtil.getUser().getOrgId());
        }
        if (filing == null) {
            throw new ServiceException(FmsErrorCode.E74209);
        }
        // 第二步:来源①判定——票有货物报关单则复用货物报关单模块的详情实现,
        // 同名转换为本模块自有类型 FmsTaxRefundFilingDetailRespVo(接口契约归备案库,不外借货物 VO)
        FmsTaxRefundCustomsGoodsDeclaration goods = customsGoodsDeclarationMapper.selectList(
                        new LambdaQueryWrapper<FmsTaxRefundCustomsGoodsDeclaration>()
                                .eq(FmsTaxRefundCustomsGoodsDeclaration::getOrgId, filing.getOrgId())
                                .eq(FmsTaxRefundCustomsGoodsDeclaration::getCustomsNo, filing.getCustomsNo()))
                .stream().findFirst().orElse(null);
        if (goods != null) {
            return toFilingDetail(customsGoodsService.detail(goods.getId()));
        }
        // 第三步:来源②降级——票只来自退税申报,按申报数据组装(见私有方法注释)
        return buildTaxRefundDeclDetail(filing);
    }

    /**
     * 货物报关单详情 → 备案库详情 VO 同名转换(detailSource=1):
     * 三区内部类为空继承(字段一一对应),BeanUtil 按同名字段逐元素拷贝;
     * 单证原件 originals 为同类型 List<BizFileResp>,直接引用(浅拷贝,只读场景安全)。
     */
    private FmsTaxRefundFilingDetailRespVo toFilingDetail(FmsTaxRefundCustomsGoodsDetailRespVo goodsDetail) {
        FmsTaxRefundFilingDetailRespVo vo = new FmsTaxRefundFilingDetailRespVo();
        vo.setDetailSource(1);
        FmsTaxRefundFilingDetailRespVo.BasicInfo basic = new FmsTaxRefundFilingDetailRespVo.BasicInfo();
        BeanUtil.copyProperties(goodsDetail.getBasic(), basic);
        vo.setBasic(basic);
        vo.setItems(goodsDetail.getItems().stream().map(item -> {
            FmsTaxRefundFilingDetailRespVo.GoodsItem target = new FmsTaxRefundFilingDetailRespVo.GoodsItem();
            BeanUtil.copyProperties(item, target);
            return target;
        }).collect(Collectors.toList()));
        vo.setContainers(goodsDetail.getContainers().stream().map(container -> {
            FmsTaxRefundFilingDetailRespVo.ContainerInfo target = new FmsTaxRefundFilingDetailRespVo.ContainerInfo();
            BeanUtil.copyProperties(container, target);
            return target;
        }).collect(Collectors.toList()));
        vo.setOriginals(goodsDetail.getOriginals());
        return vo;
    }

    /**
     * 无货物报关单票（仅退税申报来源）的详情降级组装（detailSource=2）。
     * 申报侧没有"集装箱/单证原件"概念,故套用货物报关单详情三区形状时只填有语义的字段:
     * <ul>
     *   <li>基本信息区:报关单号(=票号)、出口日期(明细行首个非空值)、申报日期(主批次申报日期);
     *       其余字段留空,前端对 detailSource=2 的抽屉不渲染空字段;</li>
     *   <li>商品信息区:申报明细行 → GoodsItem 映射,项号/HS编码→商品编号/商品名称/出口数量→成交数量/
     *       计量单位,币制取主批次币别(申报币别固定人民币);单价/总价等申报表没有的字段留空;</li>
     *   <li>集装箱区:恒为空列表(前端不渲染)。</li>
     * </ul>
     * 主批次口径=批次号最小,与电子报关单"多批次仅存主批次"的既有口径一致。
     */
    private FmsTaxRefundFilingDetailRespVo buildTaxRefundDeclDetail(FmsTaxRefundFiling filing) {
        // 申报明细:sys_customs_no(18位去项号口径)对齐票号,按批次内行号升序
        List<FmsTaxRefundDeclarationItem> items = declarationItemMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundDeclarationItem>()
                        .eq(FmsTaxRefundDeclarationItem::getOrgId, filing.getOrgId())
                        .eq(FmsTaxRefundDeclarationItem::getSysCustomsNo, filing.getCustomsNo())
                        .orderByAsc(FmsTaxRefundDeclarationItem::getLineNo));
        if (items.isEmpty()) {
            // 票登记仍在但两源均已消失（等待退登记的边缘态），无详情数据可返回
            throw new ServiceException(FmsErrorCode.E74209);
        }
        Set<Long> batchIds = items.stream()
                .map(FmsTaxRefundDeclarationItem::getBatchId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        // 主批次 = 批次号最小(字符串序),一票多批次时基本信息区按主批次口径展示
        FmsTaxRefundDeclarationBatch mainBatch = batchIds.isEmpty() ? null
                : declarationBatchMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundDeclarationBatch>()
                                .eq(FmsTaxRefundDeclarationBatch::getOrgId, filing.getOrgId())
                                .in(FmsTaxRefundDeclarationBatch::getId, batchIds))
                        .stream()
                        .min(Comparator.comparing(batch -> StrUtil.nullToEmpty(batch.getBatchNo())))
                        .orElse(null);

        FmsTaxRefundFilingDetailRespVo vo = new FmsTaxRefundFilingDetailRespVo();
        FmsTaxRefundFilingDetailRespVo.BasicInfo basic = new FmsTaxRefundFilingDetailRespVo.BasicInfo();
        basic.setCustomsNo(filing.getCustomsNo());
        basic.setExportDate(items.stream()
                .map(FmsTaxRefundDeclarationItem::getExportDate)
                .filter(Objects::nonNull)
                .findFirst().orElse(null));
        basic.setDeclareDate(mainBatch == null ? null : mainBatch.getDeclarationDate());
        vo.setBasic(basic);

        vo.setItems(items.stream().map(item -> {
            FmsTaxRefundFilingDetailRespVo.GoodsItem goodsItem = new FmsTaxRefundFilingDetailRespVo.GoodsItem();
            goodsItem.setLineNo(item.getLineNo());
            goodsItem.setGoodsCode(item.getHsCode());
            goodsItem.setGoodsName(item.getProductName());
            goodsItem.setQty(item.getExportQuantity());
            goodsItem.setUnit(item.getUnit());
            goodsItem.setCurrency(mainBatch == null ? null : mainBatch.getCurrency());
            return goodsItem;
        }).collect(Collectors.toList()));
        vo.setContainers(Collections.emptyList());
        vo.setDetailSource(2);
        return vo;
    }

    /** 导入货物报关单时，仅登记尚未备案的报关单号。 */
    @Transactional(rollbackFor = Exception.class)
    public void registerFromCustomsGoods(Collection<String> customsNos, Long orgId) {
        writeRegistration(customsNos, orgId, SOURCE_TYPE_CUSTOMS_GOODS);
    }

    /** 导入退税申报单时，仅登记尚未备案的报关单号。 */
    @Transactional(rollbackFor = Exception.class)
    public void registerFromTaxRefundDeclaration(Collection<String> customsNos, Long orgId) {
        writeRegistration(customsNos, orgId, SOURCE_TYPE_TAX_REFUND_DECL);
    }

    /** 删除来源后，仅处理已登记的票。 */
    @Transactional(rollbackFor = Exception.class)
    public void refreshRegistrationAfterSourceDeleted(Collection<String> customsNos, Long orgId) {
        writeRegistration(customsNos, orgId, null);
    }

    private void writeRegistration(Collection<String> customsNos, Long orgId, Integer registrationSourceType) {
        if (CollUtil.isEmpty(customsNos) || orgId == null) {
            return;
        }
        List<String> nos = customsNos.stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
        if (nos.isEmpty()) {
            return;
        }
        // ── 预查询:四张表各一次 in 查询,装入内存 Map,供逐票 O(1) 取用 ──
        // 主表现有行（按 customs_no 组织内唯一;业务上应有唯一索引 uk_tenant_org_customs_no 兜底,建表时务必创建）
        Map<String, FmsTaxRefundFiling> existingMap = filingMapper.selectList(
                        new LambdaQueryWrapper<FmsTaxRefundFiling>()
                                .eq(FmsTaxRefundFiling::getOrgId, orgId)
                                .in(FmsTaxRefundFiling::getCustomsNo, nos)
                                .orderByAsc(FmsTaxRefundFiling::getCustomsNo)
                                .last("FOR UPDATE"))
                .stream().collect(Collectors.toMap(FmsTaxRefundFiling::getCustomsNo, Function.identity(), (a, b) -> a));
        boolean sourceDeleted = registrationSourceType == null;
        nos = nos.stream()
                .filter(customsNo -> existingMap.containsKey(customsNo) == sourceDeleted)
                .collect(Collectors.toList());
        if (nos.isEmpty()) {
            return;
        }
        // 来源①：货物报关单（R-08 覆盖/跳过策略下组织内 customs_no 唯一;万一脏数据重复,取首行防御）
        Map<String, FmsTaxRefundCustomsGoodsDeclaration> goodsMap = customsGoodsDeclarationMapper.selectList(
                        new LambdaQueryWrapper<FmsTaxRefundCustomsGoodsDeclaration>()
                                .eq(FmsTaxRefundCustomsGoodsDeclaration::getOrgId, orgId)
                                .in(FmsTaxRefundCustomsGoodsDeclaration::getCustomsNo, nos))
                .stream().collect(Collectors.toMap(FmsTaxRefundCustomsGoodsDeclaration::getCustomsNo, Function.identity(), (a, b) -> a));
        // 来源②：申报明细（sys_customs_no = 去末尾商品项号后的 18 位报关单号）,按票分组
        Map<String, List<FmsTaxRefundDeclarationItem>> itemMap = declarationItemMapper.selectList(
                        new LambdaQueryWrapper<FmsTaxRefundDeclarationItem>()
                                .eq(FmsTaxRefundDeclarationItem::getOrgId, orgId)
                                .in(FmsTaxRefundDeclarationItem::getSysCustomsNo, nos))
                .stream().collect(Collectors.groupingBy(FmsTaxRefundDeclarationItem::getSysCustomsNo));
        Set<Long> batchIds = itemMap.values().stream()
                .flatMap(List::stream)
                .map(FmsTaxRefundDeclarationItem::getBatchId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, FmsTaxRefundDeclarationBatch> batchMap = batchIds.isEmpty() ? Collections.emptyMap()
                : declarationBatchMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundDeclarationBatch>()
                                .eq(FmsTaxRefundDeclarationBatch::getOrgId, orgId)
                                .in(FmsTaxRefundDeclarationBatch::getId, batchIds))
                        .stream().collect(Collectors.toMap(FmsTaxRefundDeclarationBatch::getId, Function.identity(), (a, b) -> a));

        Date now = new Date();
        // ── 逐票计算、汇总后批量落库(GGXM-5459 任务二:与导入写库批量化同批改造)──
        // insert 收集后 insertBatchSomeColumn 分批(5000 票逐条 insert → 约 10 次往返),
        // 退登记收集后 deleteBatchIds 一次完成;update 保持逐条(无多行 update 原语,更新量=归属变化的票,量小)
        RegistrationCollector collector = new RegistrationCollector();
        for (String customsNo : nos) {
            applyRegistration(customsNo, orgId, existingMap.get(customsNo), goodsMap.get(customsNo),
                    itemMap.getOrDefault(customsNo, Collections.emptyList()), batchMap, now, collector,
                    registrationSourceType);
        }
        if (!collector.deleteIds.isEmpty()) {
            materialSyncService.removeFilingMaterials(orgId, collector.deleteIds);
            filingMapper.deleteBatchIds(collector.deleteIds);
        }
        insertInBatches(filingMapper, collector.insertList);
        for (FmsTaxRefundFiling filing : collector.updateList) {
            filingMapper.update(filing, new LambdaUpdateWrapper<FmsTaxRefundFiling>()
                    .eq(FmsTaxRefundFiling::getId, filing.getId())
                    .set(filing.getCustomsGoodsDeclarationId() == null,
                            FmsTaxRefundFiling::getCustomsGoodsDeclarationId, null));
        }
        List<String> syncNos = sourceDeleted ? nos : collector.insertList.stream()
                .map(FmsTaxRefundFiling::getCustomsNo)
                .collect(Collectors.toList());
        if (!syncNos.isEmpty()) {
            materialTriggerService.syncOnRegistered(syncNos, orgId);
        }
    }

    /**
     * 登记落库收集器(GGXM-5459 任务二):逐票归属计算的结果汇总载体,
     * 收集完毕由 writeRegistration 统一批量写库(insert 多值分批 / deleteBatchIds 一次 / update 逐条)。
     */
    private static class RegistrationCollector {

        /** 首次登记的实体(id 已预赋值,批量多值 insert 不走 ASSIGN_ID 填充) */
        private final List<FmsTaxRefundFiling> insertList = new ArrayList<>();

        /** 归属变化需 updateById 的既有行 */
        private final List<FmsTaxRefundFiling> updateList = new ArrayList<>();

        /** 两源均无需退登记(逻辑删除)的主表 ID */
        private final List<Long> deleteIds = new ArrayList<>();
    }

    // ==================== 登记私有方法 ====================

    /** 计算单票的登记或删源联动结果，由调用方统一写库。 */
    private void applyRegistration(String customsNo, Long orgId, FmsTaxRefundFiling existing,
                                   FmsTaxRefundCustomsGoodsDeclaration goods, List<FmsTaxRefundDeclarationItem> items,
                                   Map<Long, FmsTaxRefundDeclarationBatch> batchMap, Date now,
                                   RegistrationCollector collector, Integer registrationSourceType) {
        // 该票关联的全部申报批次(按批次号升序——主批次取值与并集顺序由此保持稳定)
        List<FmsTaxRefundDeclarationBatch> relatedBatches = items.stream()
                .map(FmsTaxRefundDeclarationItem::getBatchId)
                .filter(Objects::nonNull)
                .map(batchMap::get)
                .filter(Objects::nonNull)
                // 批次号升序保证主批次取值与并集顺序稳定
                .sorted(Comparator.comparing(b -> StrUtil.nullToEmpty(b.getBatchNo())))
                .collect(Collectors.toList());

        // 规则③:两源均无 → 退登记（逻辑删除留痕）；未登记过则无事发生
        if (goods == null && relatedBatches.isEmpty()) {
            if (existing != null) {
                collector.deleteIds.add(existing.getId());
            }
            return;
        }

        Integer sourceType;
        Long sourceId;
        Long ownerId;
        // LinkedHashSet:保持"报关单导入人在前、批次导入人按批次号序在后"的稳定顺序(列表创建人并集展示序)
        Set<Long> ownerSet = new LinkedHashSet<>();
        Integer preferredSourceType = existing == null ? registrationSourceType : existing.getSourceType();
        FmsTaxRefundDeclarationBatch preferredBatch = Objects.equals(preferredSourceType, SOURCE_TYPE_TAX_REFUND_DECL)
                ? relatedBatches.stream()
                        .filter(batch -> existing == null || Objects.equals(batch.getId(), existing.getSourceId()))
                        .findFirst().orElse(null)
                : null;
        if (existing == null && (Objects.equals(registrationSourceType, SOURCE_TYPE_CUSTOMS_GOODS)
                ? goods == null : preferredBatch == null)) {
            return;
        }
        if (goods != null && preferredBatch == null) {
            sourceType = SOURCE_TYPE_CUSTOMS_GOODS;
            sourceId = goods.getId();
            ownerId = goods.getCreateBy();
        } else {
            FmsTaxRefundDeclarationBatch mainBatch = preferredBatch == null ? relatedBatches.get(0) : preferredBatch;
            sourceType = SOURCE_TYPE_TAX_REFUND_DECL;
            sourceId = mainBatch.getId();
            ownerId = mainBatch.getCreateBy();
        }
        // 全部相关批次的导入人都并入并集(无论主来源是哪个)——"创建人并集"= 货物报关单创建人 ∪ 退税申报单申报人
        if (goods != null && goods.getCreateBy() != null) {
            ownerSet.add(goods.getCreateBy());
        }
        relatedBatches.stream()
                .map(FmsTaxRefundDeclarationBatch::getCreateBy)
                .filter(Objects::nonNull)
                .forEach(ownerSet::add);
        String ownerIds = ownerSet.stream().map(String::valueOf).collect(Collectors.joining(","));
        String ownerNames = joinUserNames(ownerSet);

        if (existing == null) {
            // 无行 → 首次登记:orgId 传入;tenantId/createBy 取当前操作人(导入事务上下文必有),
            // delete_flag 显式 0(insertBatchSomeColumn 全列写入,列默认值不生效),id 预赋值供批量插入
            FmsTaxRefundFiling filing = new FmsTaxRefundFiling();
            filing.setId(IdWorker.getId());
            filing.setOrgId(orgId);
            filing.setCustomsNo(customsNo);
            filing.setSourceType(sourceType);
            filing.setSourceId(sourceId);
            filing.setOwnerId(ownerId);
            filing.setOwnerIds(ownerIds);
            filing.setOwnerNames(ownerNames);
            filing.setVersion(1);
            filing.setDeleteFlag(0);
            if (goods != null) {
                // 直连列:备案库行直接挂货物报关单 ID(导入侧逐票回填循环已移交至此统一维护)
                filing.setCustomsGoodsDeclarationId(goods.getId());
            }
            SecurityUserInfo operator = currentUserSafely();
            if (operator != null) {
                filing.setTenantId(operator.getTenantId());
                filing.setCreateBy(operator.getUserId());
                filing.setUpdateBy(operator.getUserId());
            } else if (ownerId != null) {
                filing.setCreateBy(ownerId);
                filing.setUpdateBy(ownerId);
            }
            filing.setCreateTime(now);
            filing.setUpdateTime(now);
            collector.insertList.add(filing);
            return;
        }
        // 删源后归属和直连关系均未变化时，跳过主表更新。
        Long goodsId = goods == null ? null : goods.getId();
        boolean changed = !Objects.equals(existing.getSourceType(), sourceType)
                || !Objects.equals(existing.getSourceId(), sourceId)
                || !Objects.equals(existing.getOwnerId(), ownerId)
                || !StrUtil.equals(existing.getOwnerIds(), ownerIds)
                || !StrUtil.equals(existing.getOwnerNames(), ownerNames)
                || !Objects.equals(existing.getCustomsGoodsDeclarationId(), goodsId);
        if (!changed) {
            return;
        }
        existing.setSourceType(sourceType);
        existing.setSourceId(sourceId);
        existing.setOwnerId(ownerId);
        existing.setOwnerIds(ownerIds);
        existing.setOwnerNames(ownerNames);
        existing.setCustomsGoodsDeclarationId(goodsId);
        existing.setVersion(existing.getVersion() == null ? 1 : existing.getVersion() + 1);
        SecurityUserInfo operator = currentUserSafely();
        if (operator != null) {
            existing.setUpdateBy(operator.getUserId());
        }
        existing.setUpdateTime(now);
        collector.updateList.add(existing);
    }

    /**
     * 分批多值 insert（JhBaseMapper.insertBatchSomeColumn，GGXM-5459 任务二）。
     * 注意：禁用 Db.saveBatch/ExecutorType.BATCH——本链路为编程式事务，同一事务内切换执行器类型
     * 会抛 Cannot change the ExecutorType when there is an existing transaction。
     */
    private <T> void insertInBatches(JhBaseMapper<T> mapper, List<T> entities) {
        if (CollUtil.isEmpty(entities)) {
            return;
        }
        for (List<T> part : ListUtil.partition(entities, 500)) {
            mapper.insertBatchSomeColumn(part);
        }
    }

    /**
     * 按 ID 集合查用户姓名并集（逗号分隔）；已删除/不存在的用户跳过，不占位
     * （ownerIds 与 ownerNames 逐位对应——姓名查不到的用户在 names 里缺位,展示层按 ID 兜底）。
     */
    private String joinUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return null;
        }
        Map<Long, String> nameMap = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                        .select(SysUser::getUserId, SysUser::getRealName)
                        .in(SysUser::getUserId, userIds))
                .stream().filter(u -> StrUtil.isNotBlank(u.getRealName()))
                .collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName, (a, b) -> a));
        return userIds.stream()
                .map(nameMap::get)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining(","));
    }

    /**
     * 取当前操作人（导入/删除异步线程均已注入上下文）；无上下文时返回 null 由调用方兜底。
     */
    private SecurityUserInfo currentUserSafely() {
        try {
            return SecurityUtil.getUser();
        } catch (Exception e) {
            return null;
        }
    }

    // ==================== 列表组装私有方法 ====================

    /** 批量按票和资料类型组装列表单元格。 */
    private void fillMaterialCells(List<FilingPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> filingIds = records.stream().map(FilingPageRespVo::getId).toList();
        List<FmsTaxRefundFilingMaterial> materials = materialMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundFilingMaterial>()
                        .in(FmsTaxRefundFilingMaterial::getFilingId, filingIds));
        Map<Long, List<FmsTaxRefundFilingMaterialFile>> filesByRow = Collections.emptyMap();
        if (!materials.isEmpty()) {
            List<Long> materialIds = materials.stream().map(FmsTaxRefundFilingMaterial::getId).toList();
            filesByRow = materialFileMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                            .select(FmsTaxRefundFilingMaterialFile::getMaterialId,
                                    FmsTaxRefundFilingMaterialFile::getFileId, FmsTaxRefundFilingMaterialFile::getFileName)
                            .in(FmsTaxRefundFilingMaterialFile::getMaterialId, materialIds))
                    .stream().collect(Collectors.groupingBy(FmsTaxRefundFilingMaterialFile::getMaterialId));
        }
        Map<Long, List<FmsTaxRefundFilingMaterial>> rowsByFiling = materials.stream()
                .collect(Collectors.groupingBy(FmsTaxRefundFilingMaterial::getFilingId));
        List<FilingPageRespVo.MaterialCell> singleFileCells = new ArrayList<>();
        for (FilingPageRespVo record : records) {
            Map<Integer, List<FmsTaxRefundFilingMaterial>> rowsByType = rowsByFiling
                    .getOrDefault(record.getId(), List.of()).stream()
                    .collect(Collectors.groupingBy(FmsTaxRefundFilingMaterial::getMaterialType));
            for (FilingMaterialTypeEnum type : FilingMaterialTypeEnum.values()) {
                FilingPageRespVo.MaterialCell cell = record.material(type);
                fillMaterialCell(cell, type, rowsByType.getOrDefault(type.getValue(), List.of()), filesByRow);
                if (cell.getSingleFile() != null) {
                    singleFileCells.add(cell);
                }
            }
        }
        fillSingleFileDetails(singleFileCells);
    }

    private void fillMaterialCell(FilingPageRespVo.MaterialCell cell, FilingMaterialTypeEnum type,
                                  List<FmsTaxRefundFilingMaterial> rows,
                                  Map<Long, List<FmsTaxRefundFilingMaterialFile>> filesByRow) {
        if (type.isOrderBased()) {
            List<FmsTaxRefundFilingMaterial> linkedRows = rows.stream()
                    .filter(row -> FmsTaxRefundFilingMaterialSyncService.MANUAL_FLAG_LINKED.equals(row.getManualFlag()))
                    .toList();
            if (!linkedRows.isEmpty()) {
                rows = linkedRows;
            }
        }
        int uploadedRows = 0;
        int fileCount = 0;
        FmsTaxRefundFilingMaterialFile firstFile = null;
        for (FmsTaxRefundFilingMaterial row : rows) {
            List<FmsTaxRefundFilingMaterialFile> files = filesByRow.getOrDefault(row.getId(), List.of());
            if (!files.isEmpty()) {
                uploadedRows++;
                fileCount += files.size();
                if (firstFile == null) {
                    firstFile = files.get(0);
                }
            }
        }
        if (fileCount == 0) {
            return;
        }
        if (type.isOrderBased() && uploadedRows < rows.size()) {
            cell.setStatus(FilingMaterialStatusEnum.PARTIAL);
            cell.setUploadedRowCount(uploadedRows);
            cell.setTotalRows(rows.size());
            return;
        }
        cell.setStatus(FilingMaterialStatusEnum.UPLOADED);
        if (fileCount == 1) {
            cell.setSingleFile(new FilingPageRespVo.SingleFile(firstFile.getFileId(), firstFile.getFileName(), null));
        } else {
            cell.setFileCount(fileCount);
        }
    }

    /** 批量补齐预览地址，并为早期附件引用补齐文件名。 */
    private void fillSingleFileDetails(List<FilingPageRespVo.MaterialCell> cells) {
        if (cells.isEmpty()) {
            return;
        }
        List<Long> fileIds = cells.stream().map(cell -> cell.getSingleFile().fileId())
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, SysFile> files = sysFileService.selectUnDelFileByFileIds(fileIds).stream()
                .collect(Collectors.toMap(SysFile::getFileId, Function.identity()));
        for (FilingPageRespVo.MaterialCell cell : cells) {
            FilingPageRespVo.SingleFile singleFile = cell.getSingleFile();
            SysFile file = files.get(singleFile.fileId());
            String fileName = singleFile.fileName();
            if (StrUtil.isBlank(fileName)) {
                fileName = file == null ? "附件" : StrUtil.blankToDefault(file.getFileRealName(), "附件");
            }
            String filePath = file == null ? null : StrUtil.blankToDefault(file.getFilePath(), null);
            cell.setSingleFile(new FilingPageRespVo.SingleFile(singleFile.fileId(), fileName, filePath));
        }
    }
}
