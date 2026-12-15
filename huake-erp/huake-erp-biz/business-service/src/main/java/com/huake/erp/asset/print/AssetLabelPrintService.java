package com.huake.erp.asset.print;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.dao.AssetInfoMgrMapper;
import com.huake.erp.asset.dao.AssetInfoPurchaseMapper;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.entity.AssetInfoMgr;
import com.huake.erp.asset.entity.AssetInfoPurchase;
import com.huake.erp.asset.service.AssetDataScopeService;
import com.huake.erp.asset.vo.req.AssetLabelPrintReqVo;
import com.huake.erp.asset.vo.resp.AssetLabelPrintDataResp;
import com.huake.erp.asset.vo.resp.AssetLabelPrintFieldItemResp;
import com.huake.erp.asset.vo.resp.AssetLabelPrintFieldResp;
import com.huake.erp.asset.vo.resp.AssetLabelPrintTemplateResp;
import com.huake.erp.business.service.print.LabelPrintRenderService;
import com.huake.erp.business.service.print.LabelPrintView;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资产档案标签打印：字段选项、模板预览、PDF 下载（3.25 / 3.26 / 3.27）。
 * <p>
 * 条码与 PDF 排版复用域无关的 {@link LabelPrintRenderService}，形态与产品档案标签打印一致；
 * 差别在条码内容取<b>资产编号</b>（不是档案id，便于人眼核对）与字段集按资产四表装配。
 * 取数一律走 {@link AssetDataScopeService#requireAssetInfoAll}：存在性、组织归属、
 * 分类授权三道全过才放行，勾选里有一条越权或不存在就整批拒绝。
 *
 * @author heyangyang
 * @since 2026-10-19
 */
@Slf4j
@Service
public class AssetLabelPrintService {

    /**
     * 可打印字段（数组顺序即 3.25 的 sortOrder，也是标签上的可选顺序）
     */
    private static final List<String> FIELD_CODES = List.of("ownOrgName", "billCode", "assetName", "specModel",
            "purchaseDate", "sn", "entryDate", "brand", "useYears", "useDeptName", "useUserName", "receiveDate",
            "location");

    /**
     * 内容较长的字段，选中后每页只放 1 张标签
     */
    private static final List<String> WIDE_FIELDS = List.of("specModel", "location");

    /**
     * 6 个模板样式的名称（与产品档位一一对应，写法对齐产品的硬编码中文）
     */
    private static final List<Integer> TEMPLATE_BARCODE_TYPES = List.of(2, 2, 1, 1, 0, 0);

    private static final List<String> TEMPLATE_NAMES = List.of(
            "样式1-二维码在上",
            "样式2-资产名称在上，二维码在下",
            "样式3-资产名称在上，条码在上",
            "样式4-条码在下",
            "样式5-无条码，仅标签",
            "样式6-无条码，资产名称和标签内容");

    @Resource
    private MessageSource messageSource;
    @Resource
    private AssetDataScopeService assetDataScopeService;
    @Resource
    private AssetInfoMgrMapper assetInfoMgrMapper;
    @Resource
    private AssetInfoPurchaseMapper assetInfoPurchaseMapper;
    @Resource
    private LabelPrintRenderService labelPrintRenderService;

    /**
     * 标签打印字段选项（3.25）：字段名走 i18n，中英环境各回对应文案
     *
     * @return 字段选项列表
     */
    public BaseResult<List<AssetLabelPrintFieldResp>> getLabelPrintFields() {
        Locale locale = UserLocaleContextHolder.getLocale();
        List<AssetLabelPrintFieldResp> fields = new ArrayList<>();
        for (int i = 0; i < FIELD_CODES.size(); i++) {
            String fieldCode = FIELD_CODES.get(i);
            fields.add(new AssetLabelPrintFieldResp(fieldCode, fieldName(fieldCode, locale), i + 1));
        }
        return BaseResult.ofSuccess(fields);
    }

    /**
     * 标签模板预览（3.26）：不传 templateType 返回 6 个样式，传了只返回该样式；列表手写分页
     *
     * @param reqVo 打印设置
     * @return 模板分页
     */
    public BaseResult<Page<AssetLabelPrintTemplateResp>> getLabelPrintTemplates(AssetLabelPrintReqVo reqVo) {
        // 一次取数供全部样式共用，避免每个样式重跑一遍档案与子表查询
        Map<Long, AssetInfo> assetMap = mapScopedAssets(reqVo.getAssetIds());
        AssetSubRows subRows = loadSubRows(reqVo.getAssetIds());
        List<AssetLabelPrintDataResp> dataList = buildLabelData(reqVo, assetMap, subRows);
        List<AssetLabelPrintFieldItemResp> fieldList = buildFieldList(reqVo, assetMap, subRows);
        String sampleBillCode = dataList.isEmpty() ? null : dataList.get(0).getBillCode();

        List<AssetLabelPrintTemplateResp> templates = new ArrayList<>();
        if (reqVo.getTemplateType() == null) {
            for (int i = 0; i < TEMPLATE_NAMES.size(); i++) {
                templates.add(createTemplate(i + 1, TEMPLATE_NAMES.get(i), TEMPLATE_BARCODE_TYPES.get(i),
                        dataList, fieldList, sampleBillCode));
            }
        } else {
            Integer templateType = reqVo.getTemplateType();
            int index = templateType - 1;
            String templateName = index >= 0 && index < TEMPLATE_NAMES.size()
                    ? TEMPLATE_NAMES.get(index) : "模板" + templateType;
            Integer barcodeType = Objects.requireNonNullElse(resolveBarcodeType(reqVo), 0);
            templates.add(createTemplate(templateType, templateName, barcodeType, dataList, fieldList, sampleBillCode));
        }

        int pageNum = Objects.requireNonNullElse(reqVo.getPageNum(), 1);
        int pageSize = Objects.requireNonNullElse(reqVo.getPageSize(), 10);
        int total = templates.size();
        int start = (pageNum - 1) * pageSize;
        List<AssetLabelPrintTemplateResp> pageList = start < total
                ? templates.subList(start, Math.min(start + pageSize, total)) : new ArrayList<>();

        Page<AssetLabelPrintTemplateResp> page = new Page<>(pageNum, pageSize);
        page.setRecords(pageList);
        page.setTotal(total);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 下载标签 PDF（3.27）：按勾选顺序逐条排版
     *
     * @param reqVo    打印设置
     * @param response HTTP 响应
     */
    public void downloadLabelPdf(AssetLabelPrintReqVo reqVo, HttpServletResponse response) {
        try {
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", "attachment; filename=asset_label_print.pdf");

            List<LabelPrintView> labels = buildLabelData(reqVo, mapScopedAssets(reqVo.getAssetIds()),
                    loadSubRows(reqVo.getAssetIds())).stream()
                    .map(this::toLabelView)
                    .collect(Collectors.toList());
            labelPrintRenderService.render(labels, reqVo.getTemplateType(), calcLabelsPerPage(reqVo.getSelectedFields()),
                    response.getOutputStream());
        } catch (ServiceException e) {
            // 权限闸门（94003）原样抛出，不能被下面的兜底包成 90034，否则前端拿不到「存在无权操作的数据」
            throw e;
        } catch (Exception e) {
            log.error("生成资产标签PDF失败", e);
            throw new ServiceException(CommonErrorCode.EXPORT_ERROR, "生成资产标签PDF失败");
        }
    }

    /**
     * 单条标签数据 → 渲染载体：资产没有英文名称，副标题恒空，样式的副标题行自动省略；字段值不做截断
     */
    private LabelPrintView toLabelView(AssetLabelPrintDataResp data) {
        return new LabelPrintView(data.getAssetName(), null, data.getBarcodeImage(), data.getLabelData());
    }

    /**
     * 每页标签数：超过 8 个字段或含规格型号/存放地点放 1 张，4-8 个放 2 张，其余 3 张
     */
    private int calcLabelsPerPage(List<String> selectedFields) {
        int selectedFieldsCount = selectedFields == null ? 0 : selectedFields.size();
        boolean hasWideField = selectedFields != null && WIDE_FIELDS.stream().anyMatch(selectedFields::contains);
        if (selectedFieldsCount > 8 || hasWideField) {
            return 1;
        }
        return selectedFieldsCount >= 4 ? 2 : 3;
    }

    /**
     * 条码规格以模板样式为准（样式名已写死二维码/条码/无条码），空样式按样式1走，与渲染器的默认分支保持一致；
     * 只有越界样式才回退出入参的条码规格，回传的 0 由 {@link LabelPrintRenderService#generateBarcodeImage} 自然落成无条码
     */
    private Integer resolveBarcodeType(AssetLabelPrintReqVo reqVo) {
        int index = (reqVo.getTemplateType() == null ? 1 : reqVo.getTemplateType()) - 1;
        return index >= 0 && index < TEMPLATE_BARCODE_TYPES.size()
                ? TEMPLATE_BARCODE_TYPES.get(index) : reqVo.getBarcodeType();
    }

    private AssetLabelPrintTemplateResp createTemplate(Integer templateId, String templateName, Integer barcodeType,
                                                       List<AssetLabelPrintDataResp> dataList,
                                                       List<AssetLabelPrintFieldItemResp> fieldList,
                                                       String sampleBillCode) {
        AssetLabelPrintTemplateResp template = new AssetLabelPrintTemplateResp();
        template.setTemplateId(templateId);
        template.setTemplateName(templateName);
        template.setBarcodeType(barcodeType);
        template.setDataList(dataList);
        template.setFieldList(fieldList);
        if (StrUtil.isNotBlank(sampleBillCode)) {
            template.setQrCodeImage(labelPrintRenderService.generateBarcodeImage(sampleBillCode, LabelPrintRenderService.BARCODE_TYPE_QR));
            template.setBarCodeImage(labelPrintRenderService.generateBarcodeImage(sampleBillCode, LabelPrintRenderService.BARCODE_TYPE_BAR));
        }
        return template;
    }

    /**
     * 模板预览的字段行：取第一个勾选档案的实际值，字段编码原样回传（前端按 3.25 的 fieldName 展示）
     */
    private List<AssetLabelPrintFieldItemResp> buildFieldList(AssetLabelPrintReqVo reqVo,
                                                             Map<Long, AssetInfo> assetMap,
                                                             AssetSubRows subRows) {
        Long firstAssetId = reqVo.getAssetIds().get(0);
        AssetInfo assetInfo = assetMap.get(firstAssetId);
        if (assetInfo == null) {
            return new ArrayList<>();
        }
        AssetInfoMgr mgr = subRows.mgr(firstAssetId);
        AssetInfoPurchase purchase = subRows.purchase(firstAssetId);
        return safeSelectedFields(reqVo).stream()
                .map(field -> new AssetLabelPrintFieldItemResp(field, fieldValue(field, assetInfo, mgr, purchase)))
                .collect(Collectors.toList());
    }

    /**
     * 按勾选顺序组装每条标签：主表过四道权限闸，规格型号/品牌取自主表，其余字段按管理/采购两张子表装配
     */
    private List<AssetLabelPrintDataResp> buildLabelData(AssetLabelPrintReqVo reqVo,
                                                         Map<Long, AssetInfo> assetMap,
                                                         AssetSubRows subRows) {
        List<String> selectedFields = safeSelectedFields(reqVo);
        Integer barcodeType = resolveBarcodeType(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();

        List<AssetLabelPrintDataResp> dataList = new ArrayList<>();
        // 一物一签：同一档案重复提交只出一张，顺序仍按首次出现
        for (Long assetId : new LinkedHashSet<>(CollUtil.emptyIfNull(reqVo.getAssetIds()))) {
            AssetInfo assetInfo = assetMap.get(assetId);
            if (assetInfo == null) {
                continue;
            }
            AssetLabelPrintDataResp data = new AssetLabelPrintDataResp();
            data.setAssetId(assetInfo.getAssetId());
            data.setBillCode(assetInfo.getBillCode());
            data.setAssetName(assetInfo.getAssetName());
            // 条码内容用资产编号，扫码即可定位档案
            data.setBarcodeImage(labelPrintRenderService.generateBarcodeImage(assetInfo.getBillCode(), barcodeType));

            AssetInfoMgr mgr = subRows.mgr(assetId);
            AssetInfoPurchase purchase = subRows.purchase(assetId);
            Map<String, String> labelData = new LinkedHashMap<>();
            for (String field : selectedFields) {
                labelData.put("【" + fieldName(field, locale) + "】", fieldValue(field, assetInfo, mgr, purchase));
            }
            data.setLabelData(labelData);
            dataList.add(data);
        }
        return dataList;
    }

    /**
     * 勾选档案过分类授权闸门后按 id 建索引（越权或不存在由 requireAssetInfoAll 整批拒绝）
     */
    private Map<Long, AssetInfo> mapScopedAssets(List<Long> assetIds) {
        return assetDataScopeService.requireAssetInfoAll(assetIds).stream()
                .collect(Collectors.toMap(AssetInfo::getAssetId, Function.identity(), (a1, a2) -> a1));
    }

    /**
     * 标签内容字段的实际值，日期统一 yyyy-MM-dd，缺子表行或字段为空回空串
     */
    private String fieldValue(String field, AssetInfo assetInfo, AssetInfoMgr mgr, AssetInfoPurchase purchase) {
        return switch (field) {
            case "ownOrgName" -> mgr == null ? StringUtils.EMPTY : StrUtil.nullToEmpty(mgr.getOwnOrgName());
            case "billCode" -> StrUtil.nullToEmpty(assetInfo.getBillCode());
            case "assetName" -> StrUtil.nullToEmpty(assetInfo.getAssetName());
            case "specModel" -> StrUtil.nullToEmpty(assetInfo.getSpecModel());
            case "brand" -> StrUtil.nullToEmpty(assetInfo.getBrand());
            case "purchaseDate" -> purchase == null ? StringUtils.EMPTY : formatDate(purchase.getPurchaseDate());
            case "sn" -> purchase == null ? StringUtils.EMPTY : StrUtil.nullToEmpty(purchase.getSn());
            case "entryDate" -> mgr == null ? StringUtils.EMPTY : formatDate(mgr.getEntryDate());
            case "useYears" -> mgr == null || mgr.getUseYears() == null ? StringUtils.EMPTY : String.valueOf(mgr.getUseYears());
            case "useDeptName" -> mgr == null ? StringUtils.EMPTY : StrUtil.nullToEmpty(mgr.getUseDeptName());
            case "useUserName" -> mgr == null ? StringUtils.EMPTY : StrUtil.nullToEmpty(mgr.getUseUserName());
            case "receiveDate" -> mgr == null ? StringUtils.EMPTY : formatDate(mgr.getReceiveDate());
            case "location" -> mgr == null ? StringUtils.EMPTY : StrUtil.nullToEmpty(mgr.getLocation());
            default -> StringUtils.EMPTY;
        };
    }

    private String fieldName(String fieldCode, Locale locale) {
        return messageSource.getMessage("label.field." + fieldCode, null, locale);
    }

    private String formatDate(Date date) {
        return date == null ? StringUtils.EMPTY : DateUtil.formatDate(date);
    }

    private List<String> safeSelectedFields(AssetLabelPrintReqVo reqVo) {
        List<String> known = CollUtil.emptyIfNull(reqVo.getSelectedFields()).stream()
                .filter(FIELD_CODES::contains)
                .collect(Collectors.toList());
        if (known.isEmpty()) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return known;
    }

    /**
     * 批量取管理信息与采购信息两张子表（一物一卡，按 assetId 建索引）
     */
    private AssetSubRows loadSubRows(List<Long> assetIds) {
        if (CollUtil.isEmpty(assetIds)) {
            return new AssetSubRows(Map.of(), Map.of());
        }
        Map<Long, AssetInfoMgr> mgrMap = assetInfoMgrMapper.selectList(new LambdaQueryWrapper<AssetInfoMgr>()
                        .in(AssetInfoMgr::getAssetId, assetIds)).stream()
                .collect(Collectors.toMap(AssetInfoMgr::getAssetId, Function.identity(), (m1, m2) -> m1));
        Map<Long, AssetInfoPurchase> purchaseMap = assetInfoPurchaseMapper.selectList(new LambdaQueryWrapper<AssetInfoPurchase>()
                        .in(AssetInfoPurchase::getAssetId, assetIds)).stream()
                .collect(Collectors.toMap(AssetInfoPurchase::getAssetId, Function.identity(), (p1, p2) -> p1));
        return new AssetSubRows(mgrMap, purchaseMap);
    }

    /**
     * 两张子表的按档索引，缺行时返回 null 由取值分支兜底
     *
     * @param mgrMap      管理信息索引
     * @param purchaseMap 采购信息索引
     */
    private record AssetSubRows(Map<Long, AssetInfoMgr> mgrMap, Map<Long, AssetInfoPurchase> purchaseMap) {

        AssetInfoMgr mgr(Long assetId) {
            return mgrMap.get(assetId);
        }

        AssetInfoPurchase purchase(Long assetId) {
            return purchaseMap.get(assetId);
        }
    }
}
