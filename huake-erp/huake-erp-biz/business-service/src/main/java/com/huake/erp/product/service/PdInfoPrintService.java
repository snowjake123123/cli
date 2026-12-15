package com.huake.erp.product.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.print.LabelPrintRenderService;
import com.huake.erp.business.service.print.LabelPrintView;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysBrand;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPriceSpu;
import com.huake.erp.product.enums.PdPriceTypeEnum;
import com.huake.erp.product.vo.req.PdLabelPrintSettingReqVo;
import com.huake.erp.product.vo.resp.PdLabelPrintDataRespVo;
import com.huake.erp.product.vo.resp.PdLabelPrintFieldItemRespVo;
import com.huake.erp.product.vo.resp.PdLabelPrintFieldRespVo;
import com.huake.erp.product.vo.resp.PdLabelPrintTemplateRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBrandService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.util.DecimalFormatUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 产品标签打印：字段选项、模板预览、PDF 下载。
 * <p>
 * 条码生成与 PDF 排版在域无关的 {@link LabelPrintRenderService} 里，本类只负责产品侧的
 * 字段清单、取值与每页标签数规则。
 *
 * @author kimi
 * @since 2026-03-06
 */
@Slf4j
@Service
public class PdInfoPrintService {

    /**
     * 标签主标题（产品名称）最大长度
     */
    private static final int TITLE_MAX_LENGTH = 20;

    /**
     * 标签副标题（英文名称）最大长度
     */
    private static final int SUBTITLE_MAX_LENGTH = 50;

    /**
     * 规格类字段内容较长，选中后每页只放 1 张标签
     */
    private static final List<String> WIDE_FIELDS = List.of("specsCnName", "specsEnName");

    @Resource
    private MessageSource messageSource;
    @Resource
    private PdInfoSpuService pdInfoService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private PdPriceSpuService pdSpuPriceService;
    @Resource
    private SysBrandService sysBrandService;
    @Resource
    private SysGeographicalAreaService sysGeographicalAreaService;
    @Resource
    private SysGeographicalCountryService sysGeographicalCountryService;
    @Resource
    private LabelPrintRenderService labelPrintRenderService;

    public void productModifyLock(List<Long> productIds, int time) {
        if (CollUtil.isNotEmpty(productIds)) {
            productIds.forEach(obj -> {
                if (Boolean.FALSE.equals(RedisUtil.strSetIfAbsent(RedisLockKeyEnum.SYNC_BATCH_MODIFY_LOCK.getRealKey(obj), 1, (long) time))) {
                    throw new ServiceException(ProductErrorCode.E59308);
                }
            });
        }
    }

    /**
     * 获取当前用户语言环境
     */
    Locale getLocale() {
        Locale locale = UserLocaleContextHolder.getLocale();
        return locale;
    }

    /**
     * 构建标签打印数据
     */
    private List<PdLabelPrintDataRespVo> buildLabelPrintData(PdLabelPrintSettingReqVo reqVo) {
        List<PdLabelPrintDataRespVo> dataList = new ArrayList<>();

        // 查询产品信息
        List<PdInfoSpu> spuList = pdInfoService.listByIds(reqVo.getSpuIds());
        if (CollUtil.isEmpty(spuList)) {
            return dataList;
        }

        // 将产品列表转换为Map，便于按spuIds顺序查找
        Map<Long, PdInfoSpu> spuMap = spuList.stream()
                .collect(Collectors.toMap(PdInfoSpu::getPdId, s -> s));

        // 获取产品详细信息
        List<PdInfoDetail> detailList = pdInfoDetailService.list(
                new LambdaQueryWrapper<PdInfoDetail>().in(PdInfoDetail::getPdId, reqVo.getSpuIds())
        );
        Map<Long, PdInfoDetail> detailMap = detailList.stream()
                .collect(Collectors.toMap(PdInfoDetail::getPdId, d -> d));

        // 按照spuIds的顺序构建数据列表
        for (Long spuId : reqVo.getSpuIds()) {
            PdInfoSpu spu = spuMap.get(spuId);
            if (spu == null) {
                continue; // 如果产品不存在，跳过
            }

            PdLabelPrintDataRespVo data = new PdLabelPrintDataRespVo();
            data.setSpuId(spu.getPdId());
            data.setPdCode(spu.getPdCode());
            data.setPdCnName(spu.getPdCnName());
            data.setPdEnName(spu.getPdEnName());

            // 生成条码（二维码或条形码）
            String barcodeContent = String.valueOf(spu.getPdId());
            Integer currentBarcodeType = reqVo.getBarcodeType();
            if (reqVo.getTemplateType() != null) {
                if (reqVo.getTemplateType() == 1 || reqVo.getTemplateType() == 2) {
                    currentBarcodeType = 2;
                } else if (reqVo.getTemplateType() == 3 || reqVo.getTemplateType() == 4) {
                    currentBarcodeType = 1;
                }
            }
            if (currentBarcodeType != null) {
                data.setBarcodeImage(labelPrintRenderService.generateBarcodeImage(barcodeContent, currentBarcodeType));
            }

            // 构建标签内容数据
            Map<String, String> labelData = new LinkedHashMap<>();
            PdInfoDetail detail = detailMap.get(spu.getPdId());

            for (String field : reqVo.getSelectedFields()) {
                String value = getFieldValue(spu, detail, field);
                String fieldName = getFieldName(field);
                labelData.put(fieldName, value);
            }
            data.setLabelData(labelData);
            dataList.add(data);
        }

        return dataList;
    }

    /**
     * 获取字段名称（支持国际化）
     */
    private String getFieldName(String field) {
        Locale locale = getLocale();
        String fieldName = messageSource.getMessage("label.field." + field, null, locale);
        return "【" + fieldName + "】";
    }

    /**
     * 构建模板字段列表（用于模板预览）
     * 返回格式: [{name: "pdCnModel", value: "产品型号的值"}, ...]
     */
    private List<PdLabelPrintFieldItemRespVo> buildTemplateFieldList(PdLabelPrintSettingReqVo reqVo) {
        List<PdLabelPrintFieldItemRespVo> fieldList = new ArrayList<>();

        // 查询产品信息（只取第一个产品作为示例）
        if (CollUtil.isEmpty(reqVo.getSpuIds())) {
            return fieldList;
        }

        Long firstSpuId = reqVo.getSpuIds().get(0);
        PdInfoSpu spu = pdInfoService.getById(firstSpuId);
        if (spu == null) {
            return fieldList;
        }

        // 获取产品详细信息
        PdInfoDetail detail = pdInfoDetailService.getOne(
                new LambdaQueryWrapper<PdInfoDetail>().eq(PdInfoDetail::getPdId, firstSpuId)
        );

        // 构建字段列表
        for (String field : reqVo.getSelectedFields()) {
            String value = getFieldValue(spu, detail, field);
            fieldList.add(new PdLabelPrintFieldItemRespVo(field, value));
        }

        return fieldList;
    }

    // ==================== 标签打印功能 ====================

    /**
     * 获取标签打印字段选项
     *
     * @return 字段选项列表
     */
    public BaseResult<List<PdLabelPrintFieldRespVo>> getLabelPrintFields() {
        Locale locale = getLocale();
        List<PdLabelPrintFieldRespVo> fields = new ArrayList<>();
        fields.add(new PdLabelPrintFieldRespVo("pdCode", messageSource.getMessage("label.field.pdCode", null, locale), 1));
        fields.add(new PdLabelPrintFieldRespVo("pdCnName", messageSource.getMessage("label.field.pdCnName", null, locale), 2));
        fields.add(new PdLabelPrintFieldRespVo("pdEnName", messageSource.getMessage("label.field.pdEnName", null, locale), 3));
        fields.add(new PdLabelPrintFieldRespVo("specsCnName", messageSource.getMessage("label.field.specsCnName", null, locale), 4));
        fields.add(new PdLabelPrintFieldRespVo("specsEnName", messageSource.getMessage("label.field.specsEnName", null, locale), 5));
        fields.add(new PdLabelPrintFieldRespVo("pdCnModel", messageSource.getMessage("label.field.pdCnModel", null, locale), 6));
        fields.add(new PdLabelPrintFieldRespVo("pdEnModel", messageSource.getMessage("label.field.pdEnModel", null, locale), 7));
        fields.add(new PdLabelPrintFieldRespVo("brandName", messageSource.getMessage("label.field.brandName", null, locale), 8));
        fields.add(new PdLabelPrintFieldRespVo("meterUnitName", messageSource.getMessage("label.field.meterUnitName", null, locale), 9));
        fields.add(new PdLabelPrintFieldRespVo("countryName", messageSource.getMessage("label.field.countryName", null, locale), 10));
        fields.add(new PdLabelPrintFieldRespVo("placeOfOrigin", messageSource.getMessage("label.field.placeOfOrigin", null, locale), 11));
        fields.add(new PdLabelPrintFieldRespVo("price", messageSource.getMessage("label.field.price", null, locale), 12));
        return BaseResult.ofSuccess(fields);
    }

    /**
     * 获取标签打印模板
     *
     * @param reqVo 标签打印设置请求
     * @return 模板列表
     */
    public BaseResult<Page<PdLabelPrintTemplateRespVo>> getLabelPrintTemplates(PdLabelPrintSettingReqVo reqVo) {
        List<PdLabelPrintTemplateRespVo> templates = new ArrayList<>();

        // 如果 templateType 不传，默认返回6个模板
        if (reqVo.getTemplateType() == null) {
            // 模板1: 二维码在上，产品名称+拼音，标签内容在下
            PdLabelPrintTemplateRespVo template1 = createTemplate(1, "样式1-二维码在上", 2, reqVo);
            templates.add(template1);

            // 模板2: 产品名称在上，二维码在下
            PdLabelPrintTemplateRespVo template2 = createTemplate(2, "样式2-产品名称在上，二维码在下", 2, reqVo);
            templates.add(template2);

            // 模板3: 产品名称在上，条码在上
            PdLabelPrintTemplateRespVo template3 = createTemplate(3, "样式3-产品名称在上，条码在上", 1, reqVo);
            templates.add(template3);

            // 模板4: 条码在下
            PdLabelPrintTemplateRespVo template4 = createTemplate(4, "样式4-条码在下", 1, reqVo);
            templates.add(template4);

            // 模板5: 无条码，仅标签
            PdLabelPrintTemplateRespVo template5 = createTemplate(5, "样式5-无条码，仅标签", 0, reqVo);
            templates.add(template5);

            // 模板6: 无条码，只有产品名称和标签内容
            PdLabelPrintTemplateRespVo template6 = createTemplate(6, "样式6-无条码，产品名称和标签内容", 0, reqVo);
            templates.add(template6);
        } else {
            // 根据指定的 templateType 返回单个模板
            Integer templateType = reqVo.getTemplateType();
            Integer barcodeType = reqVo.getBarcodeType();
            if (barcodeType == null) {
                barcodeType = 0;
            }
            String templateName = "模板" + templateType;
            PdLabelPrintTemplateRespVo template = createTemplate(templateType, templateName, barcodeType, reqVo);
            templates.add(template);
        }

        // 为所有模板生成示例条码图片
        if (CollUtil.isNotEmpty(reqVo.getSpuIds())) {
            SecurityUserInfo user = SecurityUtil.getUser();
            String barcodeContent = String.valueOf(reqVo.getSpuIds().get(0));
            for (PdLabelPrintTemplateRespVo template : templates) {
                template.setQrCodeImage(labelPrintRenderService.generateBarcodeImage(barcodeContent, 2));
                template.setBarCodeImage(labelPrintRenderService.generateBarcodeImage(barcodeContent, 1));
            }
        }

        // 手动分页
        int pageNum = reqVo.getPageNum() != null ? reqVo.getPageNum() : 1;
        int pageSize = reqVo.getPageSize() != null ? reqVo.getPageSize() : 10;
        int total = templates.size();
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, total);

        List<PdLabelPrintTemplateRespVo> pageList = new ArrayList<>();
        if (start < total) {
            pageList = templates.subList(start, end);
        }

        Page<PdLabelPrintTemplateRespVo> page = new Page<>(pageNum, pageSize);
        page.setRecords(pageList);
        page.setTotal(total);

        return BaseResult.ofSuccess(page);
    }

    /**
     * 创建标签打印模板（用于模板预览）
     */
    private PdLabelPrintTemplateRespVo createTemplate(Integer templateId, String templateName,
                                                      Integer barcodeType, PdLabelPrintSettingReqVo reqVo) {
        PdLabelPrintTemplateRespVo template = new PdLabelPrintTemplateRespVo();
        template.setTemplateId(templateId);
        template.setTemplateName(templateName);
        template.setBarcodeType(barcodeType);

        // 获取产品数据（用于实际打印）
        List<PdLabelPrintDataRespVo> dataList = buildLabelPrintData(reqVo);
        template.setDataList(dataList);

        // 获取模板字段列表（用于模板预览，格式为{name, value}）
        List<PdLabelPrintFieldItemRespVo> fieldList = buildTemplateFieldList(reqVo);
        template.setFieldList(fieldList);

        return template;
    }

    /**
     * 获取字段值（带长度限制）
     * a. 产品编码：最大长度20位
     * b. 产品名称：最大长度20位
     * c. 英文名称：最大长度50位
     * d. 产品规格：最大长度100位
     * e. 英文规格：最大长度200位
     * f. 产品型号：最大长度20位
     * g. 英文型号：最大长度20位
     */
    private String getFieldValue(PdInfoSpu spu, PdInfoDetail detail, String field) {
        if (detail == null) {
            detail = new PdInfoDetail();
        }
        return switch (field) {
            case "pdCode" -> substring(spu.getPdCode(), 20);
            case "pdCnName" -> substring(spu.getPdCnName(), 20);
            case "pdEnName" -> substring(spu.getPdEnName(), 50);
            case "specsCnName" -> substring(spu.getSpecsCnName(), 100);
            case "specsEnName" -> substring(spu.getSpecsEnName(), 200);
            case "pdCnModel" -> substring(spu.getPdCnModel(), 20);
            case "pdEnModel" -> substring(spu.getPdEnModel(), 20);
            case "brandName" -> Optional.ofNullable(sysBrandService.getById(spu.getBrandId()))
                    .map(SysBrand::getBrandNameCn)
                    .orElse(StringUtils.EMPTY);
            case "meterUnitName" -> detail.getMeterUnitName();
            case "countryName" -> sysGeographicalAreaService.getCountryNameByCountryId(detail.getCountryId());
            case "placeOfOrigin" -> detail.getPlaceOrigin();
            // 核心修复：price分支逻辑，使用系统参数设置的小数点位数格式化
            case "price" -> {
                if (detail.getPdId() == null) {
                    yield StringUtils.EMPTY;
                }
                List<PdPriceSpu> priceList = Optional.ofNullable(
                        pdSpuPriceService.getPdPriceListByPdId(detail.getPdId()).getData()
                ).orElse(Collections.emptyList());
                String price = priceList.stream()
                        .filter(priceItem -> priceItem != null &&
                                PdPriceTypeEnum.SAMPLE_PRICE.getValue().toString().equals(priceItem.getPriceType()))
                        .findFirst()
                        .map(PdPriceSpu::getSaleUnitPrice)
                        .map(DecimalFormatUtil::settingAmountFormat4Str)
                        .orElse(StringUtils.EMPTY);
                yield price;
            }
            default -> StringUtils.EMPTY;
        };
    }

    /**
     * 下载标签PDF
     *
     * @param reqVo    标签打印设置
     * @param response HTTP响应
     */
    public void downloadLabelPdf(PdLabelPrintSettingReqVo reqVo, HttpServletResponse response) {
        try {
            // 设置响应头
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", "attachment; filename=label_print.pdf");

            List<LabelPrintView> labels = buildLabelPrintData(reqVo).stream()
                    .map(this::toLabelView)
                    .collect(Collectors.toList());

            labelPrintRenderService.render(labels, reqVo.getTemplateType(),
                    calcLabelsPerPage(reqVo.getSelectedFields()), response.getOutputStream());
        } catch (Exception e) {
            log.error("生成标签PDF失败", e);
            throw new ServiceException(CommonErrorCode.EXPORT_ERROR, "生成标签PDF失败");
        }
    }

    /**
     * 产品标签数据 → 渲染载体：主标题取产品名称、副标题取英文名称，长度规则留在本域
     */
    private LabelPrintView toLabelView(PdLabelPrintDataRespVo data) {
        return new LabelPrintView(substring(data.getPdCnName(), TITLE_MAX_LENGTH),
                substring(data.getPdEnName(), SUBTITLE_MAX_LENGTH),
                data.getBarcodeImage(), data.getLabelData());
    }

    /**
     * 每页标签数：超过8个字段或包含规格字段放1个，4-8个放2个，其余3个
     */
    private int calcLabelsPerPage(List<String> selectedFields) {
        int selectedFieldsCount = selectedFields != null ? selectedFields.size() : 0;
        boolean hasWideField = selectedFields != null && WIDE_FIELDS.stream().anyMatch(selectedFields::contains);

        if (selectedFieldsCount > 8 || hasWideField) {
            return 1;
        }
        return selectedFieldsCount >= 4 ? 2 : 3;
    }

    /**
     * 截取字符串，如果为null或长度小于等于maxLength则返回原值
     *
     * @param str       原始字符串
     * @param maxLength 最大长度
     * @return 截取后的字符串
     */
    private String substring(String str, int maxLength) {
        if (StrUtil.isBlank(str)) {
            return str;
        }
        if (str.length() <= maxLength) {
            return str;
        }
        return str.substring(0, maxLength);
    }
}
