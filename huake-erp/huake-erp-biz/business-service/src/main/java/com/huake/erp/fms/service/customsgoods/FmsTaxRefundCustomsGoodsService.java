package com.huake.erp.fms.service.customsgoods;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsContainer;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsDeclaration;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsItem;

import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsFunnelReqVo;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsPageReqVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsDetailRespVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsPageRespVo;
import com.huake.erp.file.service.IFileRelatedSearchService;

import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsContainerMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsDeclarationMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsItemMapper;

import com.huake.erp.fms.dao.FmsTaxRefundDeclarationBatchMapper;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationItemMapper;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationBatch;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsFunnelOptionVo;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationItem;
import com.huake.erp.user.enums.DictDataEnum;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;

import java.nio.charset.StandardCharsets;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsExportVo;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.user.util.ExcelUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.function.Consumer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 货物报关单查询服务。
 * 列表分页（26 列 + 创建人/创建时间默认隐藏列，@DataScope 按 create_by 锚定数据权限，开发文档 6.9）；
 * 申报批次实时取数不落库（R-10/D-02：报关单号关联退税申报明细→批次表）；单证原件单元格聚合（R-15）；
 * 详情抽屉三区（R-14 表 4-3/4-4/4-5）；动态漏斗去重（R-11，币别取商品行币制）。
 * 覆盖导入时 create_by/create_time 改写为新批次导入人/时间，列表「创建人/创建时间」随之更新（PRD 表 4-1 序 27/28）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
@Service
public class FmsTaxRefundCustomsGoodsService {

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private FmsTaxRefundCustomsGoodsDeclarationMapper declarationMapper;
    @Resource
    private FmsTaxRefundCustomsGoodsItemMapper itemMapper;
    @Resource
    private FmsTaxRefundCustomsGoodsContainerMapper containerMapper;
    @Resource
    private FmsTaxRefundDeclarationItemMapper declarationItemMapper;
    @Resource
    private FmsTaxRefundDeclarationBatchMapper declarationBatchMapper;
    @Resource
    private com.huake.erp.fms.service.FmsCustomsDictService customsDictService;

    /**
     * 海关字典漏斗列 → 字典类型映射（value 翻译用；不在映射中=自由文本列，id/value 均为库内原值）。
     */
    private static final Map<String, DictDataEnum> FUNNEL_DICT_COLUMNS = Map.of(
            "deal_mode", DictDataEnum.CUSTOMS_DEAL_MODE,
            "transport_mode", DictDataEnum.CUSTOMS_TRANSPORT,
            "supervise_mode", DictDataEnum.CUSTOMS_TRADE);
    private static final Map<String, String> IE_FLAG_LABELS = Map.of("E", "出口", "I", "进口");

    /**
     * 货物报关单列表分页查询。
     *
     * @param req 分页查询条件
     * @return 分页结果（26 列 + 创建人/创建时间 + 原件单元格 + 申报批次实时取数）
     */
    public Page<FmsTaxRefundCustomsGoodsPageRespVo> page(FmsTaxRefundCustomsGoodsPageReqVo req) {
        Date dateEnd = req.getDateEnd();
        if (ObjectUtil.isNotNull(dateEnd)) {
            req.setDateEnd(DateUtil.endOfDay(dateEnd));
        }
        // 排序归一化（系统统一 sorts 数组，对齐退税申报电子报关单先例）：
        // sortKey 白名单过滤（exportDate/declareDate/totalAmount/goodsCount），
        // sortValue 归一为 asc/desc 小写（XML 侧 ${} 拼接列名/方向，值受控于此防注入）
        normalizeSorts(req);
        Page<FmsTaxRefundCustomsGoodsPageRespVo> result = declarationMapper.selectGoodsPage(
                new Page<>(req.getPageNum(), req.getPageSize()), req);
        List<FmsTaxRefundCustomsGoodsPageRespVo> records = result.getRecords();
        if (CollUtil.isEmpty(records)) {
            return result;
        }
        fillOriginalCell(records);
        fillTaxRefundBatchNo(records);
        return result;
    }

    /**
     * 货物报关单详情抽屉（基本信息 + 商品信息 + 集装箱信息三区，R-14）。
     *
     * @param id 货物报关单主键
     * @return 详情
     */
    public FmsTaxRefundCustomsGoodsDetailRespVo detail(Long id) {
        if (id == null) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_DECLARATION_NOT_EXIST);
        }
        FmsTaxRefundCustomsGoodsDeclaration declaration = declarationMapper.selectById(id);
        if (declaration == null) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_DECLARATION_NOT_EXIST);
        }

        FmsTaxRefundCustomsGoodsDetailRespVo vo = new FmsTaxRefundCustomsGoodsDetailRespVo();
        FmsTaxRefundCustomsGoodsDetailRespVo.BasicInfo basic = new FmsTaxRefundCustomsGoodsDetailRespVo.BasicInfo();
        BeanUtil.copyProperties(declaration, basic);
        if (basic.getPackagingType() != null) {
            basic.setPackagingTypeName(customsDictService.dictLabelMap(DictDataEnum.CUSTOMS_PACKAGING_TYPE)
                    .get(basic.getPackagingType()));
        }
        vo.setBasic(basic);

        vo.setItems(itemMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundCustomsGoodsItem>()
                        .eq(FmsTaxRefundCustomsGoodsItem::getDeclarationId, declaration.getId())
                        .orderByAsc(FmsTaxRefundCustomsGoodsItem::getLineNo))
                .stream().map(this::toGoodsItem).collect(Collectors.toList()));
        vo.setContainers(containerMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundCustomsGoodsContainer>()
                        .eq(FmsTaxRefundCustomsGoodsContainer::getDeclarationId, declaration.getId())
                        .orderByAsc(FmsTaxRefundCustomsGoodsContainer::getId))
                .stream().map(this::toContainerInfo).collect(Collectors.toList()));
        // 单证原件：系统公共方法 getFullFileByObjIdAndObjType（BizFileResp，同发票存根 detail 的 fileResp）
        vo.setOriginals(fileRelatedSearchService.getFullFileByObjIdAndObjType(
                declaration.getId(), FileObjTypeEnum.GOODS_CUSTOMS_ORIGINAL.getObjType()));
        return vo;
    }

    /**
     * 漏斗选项-币别（R-11，分页）：取商品行币制，币别已做基础资料匹配，返回 DownListVo 分页
     * （id=币别基础资料ID currency_id，未匹配置空行物化为 id=-99 的"空"选项，value=币别文本）；
     * 选项为当前筛选结果按 currency_id 分组去重，funnelSorts（已勾选的币别 id，-99=空）SQL 层置顶后分页。
     * 前端勾选后以 id（-99=空）回传 currencyIds，列表与漏斗均按 currency_id 精确筛选。
     * 本漏斗自身的 currencyIds 勾选不参与本漏斗选项查询（先例口径：勾选不收窄本漏斗选项列表）。
     */
    public Page<DownListVo> funnelCurrency(FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        funnelDateEndToEndOfDay(req);
        req.setCurrencyIds(null);
        return declarationMapper.selectFunnelCurrency(new Page<>(req.getPageNum(), req.getPageSize()), req);
    }

    /**
     * 漏斗选项-成交方式（R-11，分页）：id=库内存储值（标准 code，存量兼容期可能为中文简称），
     * value=字典当前语言展示名（未命中保留原值，兼容存量数据），funnelKeyword 模糊过滤、funnelSorts 勾选置顶。
     */
    public Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> funnelDealMode(FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return funnelOptions(req, "deal_mode", req::setDealModes);
    }

    /**
     * 漏斗选项-运输方式（R-11，分页）：结构同成交方式（customs_transport 字典翻译）。
     */
    public Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> funnelTransportMode(FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return funnelOptions(req, "transport_mode", req::setTransportModes);
    }

    /**
     * 漏斗选项-监管方式（R-11，分页）：结构同成交方式（customs_trade 字典翻译）。
     */
    public Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> funnelSuperviseMode(FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return funnelOptions(req, "supervise_mode", req::setSuperviseModes);
    }

    /**
     * 漏斗选项-贸易国（R-11，分页）：自由文本列，id=value=库内原值，funnelKeyword 模糊过滤、funnelSorts 勾选置顶。
     */
    public Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> funnelTradeCountry(FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return funnelOptions(req, "trade_country", req::setTradeCountries);
    }

    /**
     * 漏斗选项-申报单位（R-11，分页）：自由文本列，结构同贸易国。
     */
    public Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> funnelDeclareUnit(FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return funnelOptions(req, "declare_unit", req::setDeclareUnits);
    }

    /**
     * 漏斗选项-境内收发货人（R-11，分页）：自由文本列，结构同贸易国。
     */
    public Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> funnelOperateUnit(FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return funnelOptions(req, "operate_unit", req::setOperateUnits);
    }

    /**
     * 漏斗选项-境外收发货人（R-11，分页）：自由文本列，结构同贸易国。
     */
    public Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> funnelOverseasConsignor(FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        return funnelOptions(req, "overseas_consignor", req::setOverseasConsignors);
    }

    /**
     * 漏斗选项通用查询（key/value 结构）：id=库内存储值（前端勾选回传后按库内原值精确筛选，
     * 存量中文数据天然兼容）、value=展示名——字典列经海关字典翻译（查不到保留原值），
     * 自由文本列保留原值；空选项的 id 为 "-99"，value 为 null。
     * funnelKeyword 对库内值模糊过滤，funnelSorts 勾选项由 SQL 置顶。
     *
     * @param req               漏斗查询条件
     * @param funnelColumn      漏斗列名（service 硬编码，白名单防注入）
     * @param selfFilterClearer 本漏斗自身筛选项的置空器（勾选不收窄本漏斗选项列表，先例口径）
     */
    private Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> funnelOptions(FmsTaxRefundCustomsGoodsFunnelReqVo req, String funnelColumn,
                                       Consumer<List<String>> selfFilterClearer) {
        funnelDateEndToEndOfDay(req);
        selfFilterClearer.accept(null);
        Page<FmsTaxRefundCustomsGoodsFunnelOptionVo> page = declarationMapper.selectFunnel(
                new Page<>(req.getPageNum(), req.getPageSize()), req, funnelColumn);
        DictDataEnum dictType = FUNNEL_DICT_COLUMNS.get(funnelColumn);
        if (dictType != null) {
            // 字典列：value 翻译为当前语言展示名（按当前用户语言，对齐电子报关单 tradeModeFunnel 先例；
            // 前端勾选回传的是 id=库内原值，展示名不影响筛选匹配）
            Map<String, String> labelMap = customsDictService.dictLabelMap(dictType);
            page.getRecords().stream()
                    .filter(option -> option.getValue() != null)
                    .forEach(option -> option.setValue(labelMap.getOrDefault(option.getId(), option.getValue())));
        }
        return page;
    }

    /**
     * 漏斗日期筛选结束值取当日末（23:59:59），对齐列表分页 {@link #page} 的口径：
     * dateEnd 传日期（00:00:00）时避免把当天数据筛丢。
     */
    private void funnelDateEndToEndOfDay(FmsTaxRefundCustomsGoodsFunnelReqVo req) {
        if (req != null && req.getDateEnd() != null) {
            req.setDateEnd(DateUtil.endOfDay(req.getDateEnd()));
        }
    }

    /**
     * 货物报关单 21 列列表导出（对齐 BizSaleProfitStatistic excelExport 先例模式：
     * POST 请求体筛选条件 + HttpServletResponse 流式写出，无分页全量导出）。
     *
     * <p>链路:dateEnd 补当日末 → 复用列表查询 selectGoodsPage（Page size=-1 关闭分页，@DataScope
     * 数据权限随查询生效）→ 复用聚合填充（fillOriginalCell 单证原件 / fillTaxRefundBatchNo 申报批次，
     * 与列表展示完全同源）→ 同名拷贝 ExportVo（单证原件转文案）→ EasyExcel 响应流写出
     * （表头由 @ExcelProperty 生成、数据按 index 对齐列，日期 yyyy/MM/dd，金额原值）。</p>
     *
     * @param req      列表筛选条件（与 /page 同构）
     * @param response 响应（流式写出 xlsx）
     */
    public void export(FmsTaxRefundCustomsGoodsPageReqVo req, HttpServletResponse response) throws IOException {
        if (ObjectUtil.isNotNull(req.getDateEnd())) {
            req.setDateEnd(DateUtil.endOfDay(req.getDateEnd()));
        }
        // 排序白名单归一（XML 侧 ${} 拼接，与列表同源防注入）
        normalizeSorts(req);
        // 全量查询（size=-1 关闭分页；聚合填充与列表完全同源——单证原件/申报批次列口径一致；
        // req.ids 非空时（导出所选）仅导出勾选票，ids 为空则按筛选条件全量导出）
        Page<FmsTaxRefundCustomsGoodsPageRespVo> page = declarationMapper.selectGoodsPage(
                new Page<>(1, -1), req);
        List<FmsTaxRefundCustomsGoodsPageRespVo> records = page.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            fillOriginalCell(records);
            fillTaxRefundBatchNo(records);
        }
        Map<String, String> transportLabels = customsDictService.dictLabelMap(DictDataEnum.CUSTOMS_TRANSPORT);
        Map<String, String> superviseLabels = customsDictService.dictLabelMap(DictDataEnum.CUSTOMS_TRADE);
        Map<String, String> dealLabels = customsDictService.dictLabelMap(DictDataEnum.CUSTOMS_DEAL_MODE);
        List<FmsTaxRefundCustomsGoodsExportVo> exportVos = records.stream().map(record -> {
            FmsTaxRefundCustomsGoodsExportVo exportVo = new FmsTaxRefundCustomsGoodsExportVo();
            BeanUtil.copyProperties(record, exportVo);
            exportVo.setTransportMode(exportLabel(transportLabels, record.getTransportMode()));
            exportVo.setSuperviseMode(exportLabel(superviseLabels, record.getSuperviseMode()));
            exportVo.setDealMode(exportLabel(dealLabels, record.getDealMode()));
            exportVo.setIeFlag(exportLabel(IE_FLAG_LABELS, record.getIeFlag()));
            // 单证原件文案（R-15/R-18 聚合单元格 → 导出文案：未上传 / N份）
            FmsTaxRefundCustomsGoodsPageRespVo.OriginalCell cell = record.getOriginals();
            if (cell == null || "NONE".equals(cell.getStatus())) {
                exportVo.setOriginalsText("未上传");
            } else {
                exportVo.setOriginalsText(cell.getCount() + "份");
            }
            return exportVo;
        }).collect(Collectors.toList());

        // 流式写出（模板方式，对齐利润统计 excelExport：表头样式/列宽由模板自带，数据按 @ExcelProperty index 对齐列）
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String fileDate = DateUtil.format(new Date(), DatePattern.PURE_DATE_PATTERN);
        response.setHeader("Content-disposition", "attachment;filename="
                + URLEncoder.encode("货物报关单_" + fileDate + ".xlsx", StandardCharsets.UTF_8));
        response.setHeader("Pragma", "No-cache");
        try {
            WriteCellStyle headWriteCellStyle = new WriteCellStyle();
            WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
            HorizontalCellStyleStrategy horizontalCellStyleStrategy =
                    new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
            org.springframework.core.io.Resource resource =
                    new org.springframework.core.io.ClassPathResource("templates/taxRefundCustomsGoodsExportExcel.xlsx");
            ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                    .registerWriteHandler(horizontalCellStyleStrategy)
                    .withTemplate(resource.getInputStream())
                    .excelType(ExcelTypeEnum.XLSX)
                    .build();
            ExcelUtil.writeSheet(excelWriter, 0, 0, exportVos);
            excelWriter.finish();
            ExcelUtil.close(excelWriter, response);
        } catch (IOException e) {
            log.error("货物报关单列表导出失败", e);
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_EXPORT_FAILED);
        }
    }

    /**
     * sorts 归一化（列表分页与导出共用）：sortKey 仅保留白名单，sortValue 归一为 asc/desc。
     * XML 侧以 ${} 拼接列名与方向，必须经此过滤防注入。
     */
    private void normalizeSorts(FmsTaxRefundCustomsGoodsPageReqVo req) {
        if (req.getSorts() == null) {
            return;
        }
        List<SortVO> normalizedSorts = new ArrayList<>();
        for (SortVO sort : req.getSorts()) {
            if (sort == null || (!"exportDate".equals(sort.getSortKey())
                    && !"declareDate".equals(sort.getSortKey())
                    && !"totalAmount".equals(sort.getSortKey())
                    && !"goodsCount".equals(sort.getSortKey()))) {
                continue;
            }
            SortVO normalized = new SortVO();
            normalized.setSortKey(sort.getSortKey());
            normalized.setSortValue("asc".equalsIgnoreCase(sort.getSortValue()) ? "asc" : "desc");
            normalizedSorts.add(normalized);
        }
        req.setSorts(normalizedSorts);
    }

    private static String exportLabel(Map<String, String> labels, String code) {
        return code == null ? null : labels.getOrDefault(code, code);
    }

    // ==================== 组装私有方法 ====================

    /**
     * 单证原件单元格聚合（R-15/R-18）：1 份→附件名、多份→查看(N)、0 份→未上传。
     * 原件关系存 sys_file_related（objType=204 货物报关单单证原件，objId=报关单主键），
     * 走系统统一业务文件查询 FileRelatedSearchService；files 直接放 BizFileResp 全字段
     * （fileId 预览/下载、fileStoragePath 路径、createTime 上传时间、createName 上传人——
     * 与详情抽屉 originals 同构同源：详情的 getFullFileByObjIdAndObjType 内部即调同一 queryFileRespByObj，
     * 列表/详情共用同一渲染与预览交互，不再降维丢字段）。
     */
    private void fillOriginalCell(List<FmsTaxRefundCustomsGoodsPageRespVo> records) {
        List<Long> declarationIds = records.stream()
                .map(FmsTaxRefundCustomsGoodsPageRespVo::getId).collect(Collectors.toList());
        List<BizFileResp> allOriginals = fileRelatedSearchService.queryFileRespByObj(
                declarationIds, FileObjTypeEnum.GOODS_CUSTOMS_ORIGINAL.getObjType());
        Map<Long, List<BizFileResp>> grouped = allOriginals.stream()
                .collect(Collectors.groupingBy(BizFileResp::getObjId));
        for (FmsTaxRefundCustomsGoodsPageRespVo record : records) {
            List<BizFileResp> originals = grouped
                    .getOrDefault(record.getId(), Collections.emptyList());
            FmsTaxRefundCustomsGoodsPageRespVo.OriginalCell cell = new FmsTaxRefundCustomsGoodsPageRespVo.OriginalCell();
            cell.setCount(originals.size());
            if (originals.isEmpty()) {
                cell.setStatus("NONE");
            } else {
                cell.setStatus(originals.size() == 1 ? "ONE" : "MULTI");
                cell.setFiles(originals);
            }
            record.setOriginals(cell);
        }
    }

    /**
     * 申报批次实时取数（R-10/D-02）：报关单号关联退税申报明细（sys_customs_no → batch_id）→ 批次表 batchNo；
     * 不落库不回写。同一报关单可被多个申报批次引用，批次号按升序逗号分隔展示（如 202608001,202609002）；
     * 无关联为 null 前端展示 —。
     */
    private void fillTaxRefundBatchNo(List<FmsTaxRefundCustomsGoodsPageRespVo> records) {
        List<String> customsNos = records.stream()
                .map(FmsTaxRefundCustomsGoodsPageRespVo::getCustomsNo)
                .filter(StrUtil::isNotBlank)
                .distinct().collect(Collectors.toList());
        if (customsNos.isEmpty()) {
            return;
        }
        // 报关单号 → 申报批次ID集合（同一批次内多条商品项行用 Set 去重）
        Map<String, Set<Long>> itemBatchMap = declarationItemMapper.selectList(
                        new LambdaQueryWrapper<FmsTaxRefundDeclarationItem>()
                                .select(FmsTaxRefundDeclarationItem::getSysCustomsNo,
                                        FmsTaxRefundDeclarationItem::getBatchId)
                                .in(FmsTaxRefundDeclarationItem::getSysCustomsNo, customsNos))
                .stream()
                .filter(i -> i.getSysCustomsNo() != null && i.getBatchId() != null)
                .collect(Collectors.groupingBy(FmsTaxRefundDeclarationItem::getSysCustomsNo,
                        Collectors.mapping(FmsTaxRefundDeclarationItem::getBatchId, Collectors.toSet())));
        if (itemBatchMap.isEmpty()) {
            return;
        }
        Set<Long> batchIds = itemBatchMap.values().stream()
                .flatMap(Set::stream).collect(Collectors.toSet());
        Map<Long, String> batchNoMap = declarationBatchMapper.selectList(
                        new LambdaQueryWrapper<FmsTaxRefundDeclarationBatch>()
                                .select(FmsTaxRefundDeclarationBatch::getId,
                                        FmsTaxRefundDeclarationBatch::getBatchNo)
                                .in(FmsTaxRefundDeclarationBatch::getId, batchIds))
                .stream().collect(Collectors.toMap(FmsTaxRefundDeclarationBatch::getId,
                        FmsTaxRefundDeclarationBatch::getBatchNo, (a, b) -> a));
        for (FmsTaxRefundCustomsGoodsPageRespVo record : records) {
            Set<Long> ids = itemBatchMap.get(record.getCustomsNo());
            if (CollUtil.isEmpty(ids)) {
                continue;
            }
            // 批次号格式 yyyyMM+3位序号，字典序即时间序
            String batchNos = ids.stream()
                    .map(batchNoMap::get)
                    .filter(Objects::nonNull)
                    .sorted()
                    .collect(Collectors.joining(","));
            record.setTaxRefundBatchNo(batchNos.isEmpty() ? null : batchNos);
        }
    }

    private FmsTaxRefundCustomsGoodsDetailRespVo.GoodsItem toGoodsItem(FmsTaxRefundCustomsGoodsItem entity) {
        FmsTaxRefundCustomsGoodsDetailRespVo.GoodsItem item = new FmsTaxRefundCustomsGoodsDetailRespVo.GoodsItem();
        BeanUtil.copyProperties(entity, item);
        return item;
    }

    private FmsTaxRefundCustomsGoodsDetailRespVo.ContainerInfo toContainerInfo(FmsTaxRefundCustomsGoodsContainer entity) {
        FmsTaxRefundCustomsGoodsDetailRespVo.ContainerInfo info = new FmsTaxRefundCustomsGoodsDetailRespVo.ContainerInfo();
        BeanUtil.copyProperties(entity, info);
        return info;
    }
}
