package com.huake.erp.business.service.print;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.business.service.printutils.ExcelImageInsertUtil;
import com.huake.erp.business.service.printutils.PrintRowExpandUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.poi.excel.ExcelUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.metadata.WriteTable;
import com.alibaba.excel.write.metadata.fill.FillConfig;
import com.alibaba.excel.write.metadata.fill.FillWrapper;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.aspose.cells.Picture;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.deepoove.poi.data.PictureRenderData;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.excel.handler.CustomCellWriteWeightConfig;
import com.huake.erp.business.excel.handler.JhExcelHandler;
import com.huake.erp.business.excel.handler.LineNumMergeHandler;
import com.huake.erp.business.excel.handler.MergeAndImageFillHandler;
import com.huake.erp.business.excel.handler.MergeLineHandler;
import com.huake.erp.business.print.BizAttachmentVo;
import com.huake.erp.business.print.PrintDeleteHideVo;
import com.huake.erp.business.print.enity.HeaderAttachmentVo;
import com.huake.erp.business.service.printutils.ExcelReadUtil;
import com.huake.erp.business.service.printutils.ExcelSheetDataHandlerUtil;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.service.printutils.ItextfenyeUtils;
import com.huake.erp.business.service.printutils.mergepdf.MergePdfPageLine;
import com.huake.erp.business.util.EasyExcelCopyUtil;
import com.huake.erp.business.util.JhJsonUtils;
import com.huake.erp.business.util.PrintTemplateContext;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.FileDownloadUtils;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.PrintContext;
import com.huake.erp.common.tools.util.PrintContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.file.util.FileUploadUtils;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.FileConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.vo.CheckPrintDataAttachmentVo;
import com.huake.erp.model.base.vo.PrintDateVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysPrintTemplate;
import com.huake.erp.model.system.entity.SysPrintTemplateData;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.enums.FileExtEnum;
import com.huake.erp.model.system.enums.PrintOrientationEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.model.system.vo.req.SysPrintDataReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysPrintBillSetUpRespVo;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateDataColumnVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysPrintBillSetUpService;
import com.huake.erp.system.service.SysPrintTemplateDataService;
import com.huake.erp.system.service.SysPrintTemplateService;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.system.util.SystemConfigCache;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.ICommonPrintService;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.util.PrintTemplateUtil;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.text.DocumentException;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.fileupload.FileItem;
import org.apache.commons.fileupload.disk.DiskFileItemFactory;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.jetbrains.annotations.NotNull;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.commons.CommonsMultipartFile;

import javax.annotation.Resource;
import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * word文档打印模板
 *
 * @author heyangyang
 * @since 2024-03-07
 */
@Service
@Slf4j
public class BizExcelPrintService {

    public static final String PATH_TEMP = System.getProperty("user.dir");
    public static final String XLS_FILE = "tempxlsx";
    public static final String WINDOWS_FONTS_SIMSUN_TTC_0 = PATH_TEMP + File.separator + "simsun.ttc,0";
    private static final String TEMP_PRINT_PDF = "prints" + File.separator;
    private static final String HTML_FILE = "htmlFile";
    private static final String PDF_FILE = "pdfFile";
    private static final String PDF2_FILE = "pdf2File";
    private static final String D_1_1_PDF = "temp1Pdf";
    private static final String D_1_3_PDF = "temp3Pdf";
    private static final String MERGE_PDF = "mergePdf";
    private static final String FINAL_PDF = "finalPdf";
    // 公司ID
    private static final String PRINT_ORG_ID_KEY = "printOrgId";
    // 用户ID
    private static final String PRINT_USER_ID_KEY = "printUserId";
    private static final String PRINT_SALE_USER_ID_KEY = "printSaleUserId";
    private static final String INVOICE_ID = "invoiceId";
    // 客户ID
    private static final String PRINT_CUSTOMER_ID_KEY = "printCustomerId";
    // 联系人ID
    private static final String PRINT_CUSTOMER_CONTACT_ID_KEY = "printCustomerContactId";
    private static final String ORDER_FLOW_STATUS = "orderFlowStatus";

    private static final String IS_ENABLE_APPROVAL = "isEnableApproval";

    private static final String FORM_ID = "formId";
    private static final String FIELD_PATTERN = "\\{([^}]*)\\}";
    private static final int DPI = 600;
    private static final String HTML_BLANK = "&nbsp;";
    private static final String BLANK = " ";
    private static final String HTML_NEWLINE = "br";
    private static final String HTML_PARAGRAPH_OPEN = "p";
    private static final String APPROVE_NODE_VALUE_KEY = "node";
    private static final String APPROVE_SIGNATURE_VALUE_KEY = "signature";
    private static final String[] APPROVE_NODE_FIELDS = {
            "第一个审批人节点",
            "第二个审批人节点",
            "第三个审批人节点"
    };
    private static final String[] APPROVE_SIGNATURE_FIELDS = {
            "第一个审批人签名",
            "第二个审批人签名",
            "第三个审批人签名"
    };

    static {
        // 初始化打印目录
        FileUtil.mkdir(PATH_TEMP);
        FileUtil.mkdir(PATH_TEMP + File.separator + TEMP_PRINT_PDF);
    }

    @Resource
    private PrintTemplateContext printTemplateContext;
    @Resource
    private SysRuleBillService sysRuleBillService;
    @Resource
    private SysPrintTemplateDataService sysPrintTemplateDataService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysOrganizationService organizationService;
    @Resource
    private SysPrintBillSetUpService sysPrintBillSetUpService;
    @Resource
    private SysPrintTemplateService sysPrintTemplateService;
    @Resource
    private SysUserService sysUserService;

    /**
     * 生成通用数据接口参数
     *
     * @param bizData 业务数据
     * @return 通用数据参数
     */
    @SuppressWarnings("unchecked")
    private static PrintModel createCommonParam(Map<String, Object> bizData, Long collectionAccountId) {
        PrintModel param = new PrintModel();
        SecurityUserInfo user = SecurityUtil.getUser();
        JSONObject object = JSONObject.parseObject(JSONObject.toJSONString(bizData.get("本单数据源")));
        if (Objects.isNull(object)) {
            throw new ServiceException(BusinessCenterErrorCode.E39584);
        }
        param.setPrintOrgId(null == object.get(PRINT_ORG_ID_KEY) ? user.getOrgId() : object.getLong(PRINT_ORG_ID_KEY));
        param.setPrintUserId(null == object.get(PRINT_USER_ID_KEY) ? user.getUserId() : object.getLong(PRINT_USER_ID_KEY));
        param.setPrintSaleUserId(null == object.get(PRINT_SALE_USER_ID_KEY) ? user.getUserId() : object.getLong(PRINT_SALE_USER_ID_KEY));
        param.setPrintCustomerId(null == object.get(PRINT_CUSTOMER_ID_KEY) ? -1 : object.getLong(PRINT_CUSTOMER_ID_KEY));
        param.setInvoiceId(null == object.get(INVOICE_ID) ? -1 : object.getLong(INVOICE_ID));
        param.setPrintCustomerContactId(null == object.get(PRINT_CUSTOMER_CONTACT_ID_KEY) ? -1 : object.getLong(PRINT_CUSTOMER_CONTACT_ID_KEY));
        param.setAccountId(collectionAccountId);
        param.setFormId((Long) bizData.get(FORM_ID));
        // 单据审核状态
        String orderFlowStatus = object.getString(ORDER_FLOW_STATUS);
        if (Objects.nonNull(orderFlowStatus)) {
            param.setOrderFlowStatus(Integer.parseInt(orderFlowStatus));
        }
        param.setIsEnableApproval(object.getBoolean(IS_ENABLE_APPROVAL));

        // 从_printModelConfig获取打印模式设置（这些字段在callBizService中被单独保存）
        Object configObj = bizData.get("_printModelConfig");
        if (configObj instanceof Map) {
            Map<String, Object> printModelConfig = (Map<String, Object>) configObj;
            param.setLandscapeMode((Boolean) printModelConfig.get("landscapeMode"));
            param.setPdfContainsImagesFlag((Boolean) printModelConfig.get("pdfContainsImagesFlag"));
            param.setLineNumMergeFlag((Boolean) printModelConfig.get("lineNumMergeFlag"));
        }
        return param;
    }

    /**
     * 处理打印循环数据
     *
     * @param dataGroupMap 模板匹配数据分组
     * @param rsMap        数据库对应数据
     * @param writer       ExcelWriter
     * @param sheet        WriteSheet
     */
    private static void dealPrintListData(Map<String, List<String>> dataGroupMap,
                                          Map<String, Object> rsMap,
                                          ExcelWriter writer,
                                          WriteSheet sheet,
                                          boolean lineNumMergeFlag) {
        if (dataGroupMap.containsKey("列表")) {
            List<String> loopListKeys = dataGroupMap.get("列表");
//            loopListKeys.remove("行号");
            //根据最后一个"-"分组，防止出现类表中有其他数据集合中的数据
            // 使用Java 8的Stream API进行处理
            Map<String, List<String>> groupedMap = loopListKeys.stream()
                    .map(item -> {
                        int lastDashIndex = item.lastIndexOf(StrPool.DASHED);
                        // 假设拆分后的第一部分作为key，key整体作为值添加到对应的列表中
                        if (lastDashIndex > 0) {
                            return new AbstractMap.SimpleEntry<>(item.substring(0, lastDashIndex), item);
                        } else {
                            return new AbstractMap.SimpleEntry<>(item, item);
                        }
                    })
                    .collect(Collectors.groupingBy(
                            Map.Entry::getKey, // 使用Entry的Key进行分组
                            Collectors.mapping(Map.Entry::getValue, Collectors.toList()) // 收集每个Key对应的Value到List中
                    ));

            JSONObject allData = new JSONObject();
            allData.putAll(rsMap);
            //主体数据填充暂存类
            JSONObject singleData = new JSONObject();

            for (Map.Entry<String, List<String>> entry : groupedMap.entrySet()) {
                String key = entry.getKey();
                // 使用新方法查找所有匹配的数组元素，支持多层嵌套数组场景
                // 例如：sourceCardList[].invoiceCards[].invoiceItemDetailList[] 这种三层嵌套数组，
                // 需要将所有层级下的数组合并成一个大数组
                JSONArray jsonArray = JhJsonUtils.findAllArrayItemsByKey(allData, key);
                if (jsonArray.isEmpty()) {
                    // 兼容旧逻辑：如果新方法没找到，尝试用旧的 findByKey 方式
                    Map<String, Object> map = JhJsonUtils.findByKey(allData, key);
                    if (Objects.isNull(map)) {
                        continue;
                    }
                    if (map.get(key) instanceof JSONObject) {
                        List<String> singleKeys = entry.getValue();
                        for (String singleKey : singleKeys) {
                            //实体key
                            singleData.put(key, JhJsonUtils.findValueByKey(allData, singleKey));
                        }
                        continue;
                    } else if ((map.get(key) instanceof JSONArray)) {
                        // 将字符串转换成JSONArray对象
                        jsonArray = JSONArray.parseArray(JSONObject.toJSONString(map.get(key)));
                    }
                }
                if (!jsonArray.isEmpty()) {
                    jsonArray = rebuildApproveListByTemplateSlots(jsonArray, entry.getValue());
                    handlerTabulation(jsonArray, lineNumMergeFlag);
                    List<Map<String, Object>> values = Lists.newArrayList();
                    for (int i = 0; i < jsonArray.size(); i++) {
                        JSONObject obj = (JSONObject) jsonArray.get(i);
                        Map<String, Object> value = Maps.newHashMap();
                        for (Map.Entry<String, Object> entryObj : obj.entrySet()) {
                            value.put(entryObj.getKey().substring(
                                            entryObj.getKey().lastIndexOf(StrPool.DASHED) + NumberConstants.ONE),
                                    entryObj.getValue());
                        }
                        if (CollUtil.isNotEmpty(value)) {
                            value.put("占位符", "");
                            values.add(value);
                        }
                    }
                    // 数据多于模板占位符行时，按需插入行（避免覆盖下方表尾内容）
                    FillConfig fillConfig = FillConfig.builder()
                            .forceNewRow(Boolean.TRUE)
                            .autoStyle(Boolean.TRUE)
                            .build();
                    // 填充列表占位符
                    FillWrapper fw = new FillWrapper(entry.getKey(), values);
                    writer.fill(fw, fillConfig, sheet);
                }
            }
        }
    }

    /**
     * 按模板实际绑定的审批签名槽位重排审批结果，避免后续审批结果落到模板未配置字段。
     */
    private static JSONArray rebuildApproveListByTemplateSlots(JSONArray jsonArray, List<String> loopKeys) {
        List<Integer> slotIndexes = getTemplateApproveSlotIndexes(loopKeys);
        if (CollUtil.isEmpty(slotIndexes) || CollUtil.isEmpty(jsonArray)) {
            return jsonArray;
        }
        List<JSONObject> approveDataList = new ArrayList<>();
        for (int i = 0; i < jsonArray.size(); i++) {
            JSONObject jsonObject = jsonArray.getJSONObject(i);
            if (Objects.isNull(jsonObject)) {
                continue;
            }
            for (int fieldIndex = 0; fieldIndex < APPROVE_SIGNATURE_FIELDS.length; fieldIndex++) {
                Object displayName = findApproveValue(jsonObject, APPROVE_NODE_FIELDS[fieldIndex]);
                Object signature = findApproveValue(jsonObject, APPROVE_SIGNATURE_FIELDS[fieldIndex]);
                if (!hasApproveValue(displayName) && !hasApproveValue(signature)) {
                    continue;
                }
                JSONObject approveData = new JSONObject();
                approveData.put(APPROVE_NODE_VALUE_KEY, displayName);
                approveData.put(APPROVE_SIGNATURE_VALUE_KEY, signature);
                approveDataList.add(approveData);
            }
        }
        if (CollUtil.isEmpty(approveDataList)) {
            return jsonArray;
        }
        JSONArray result = new JSONArray();
        int slotSize = slotIndexes.size();
        for (int i = 0; i < approveDataList.size(); i++) {
            int rowIndex = i / slotSize;
            int slotPosition = i % slotSize;
            JSONObject row;
            if (result.size() <= rowIndex) {
                row = buildEmptyApproveRow(loopKeys, slotIndexes);
                result.add(row);
            } else {
                row = result.getJSONObject(rowIndex);
            }
            int targetSlotIndex = slotIndexes.get(slotPosition);
            JSONObject approveData = approveDataList.get(i);
            putApproveValue(row, loopKeys, APPROVE_NODE_FIELDS[targetSlotIndex],
                    approveData.get(APPROVE_NODE_VALUE_KEY));
            putApproveValue(row, loopKeys, APPROVE_SIGNATURE_FIELDS[targetSlotIndex],
                    approveData.get(APPROVE_SIGNATURE_VALUE_KEY));
        }
        return result;
    }

    private static List<Integer> getTemplateApproveSlotIndexes(List<String> loopKeys) {
        List<Integer> slotIndexes = new ArrayList<>();
        for (int i = 0; i < APPROVE_SIGNATURE_FIELDS.length; i++) {
            if (StringUtils.isNotBlank(findApproveTemplateKey(loopKeys, APPROVE_SIGNATURE_FIELDS[i]))) {
                slotIndexes.add(i);
            }
        }
        return slotIndexes;
    }

    private static JSONObject buildEmptyApproveRow(List<String> loopKeys, List<Integer> slotIndexes) {
        JSONObject row = new JSONObject();
        for (Integer slotIndex : slotIndexes) {
            putApproveValue(row, loopKeys, APPROVE_NODE_FIELDS[slotIndex], StringUtils.EMPTY);
            putApproveValue(row, loopKeys, APPROVE_SIGNATURE_FIELDS[slotIndex], StringUtils.EMPTY);
        }
        return row;
    }

    private static void putApproveValue(JSONObject row, List<String> loopKeys, String fieldName, Object value) {
        String key = findApproveTemplateKey(loopKeys, fieldName);
        if (StringUtils.isNotBlank(key)) {
            row.put(key, Objects.isNull(value) ? StringUtils.EMPTY : value);
        }
    }

    private static Object findApproveValue(JSONObject jsonObject, String fieldName) {
        for (Map.Entry<String, Object> entry : jsonObject.entrySet()) {
            if (isApproveField(entry.getKey(), fieldName)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static String findApproveTemplateKey(List<String> loopKeys, String fieldName) {
        if (CollUtil.isEmpty(loopKeys)) {
            return StringUtils.EMPTY;
        }
        for (String key : loopKeys) {
            if (isApproveField(key, fieldName)) {
                return key;
            }
        }
        return StringUtils.EMPTY;
    }

    private static boolean isApproveField(String key, String fieldName) {
        return StringUtils.equals(key, fieldName)
                || StringUtils.endsWith(key, StrPool.DASHED + fieldName);
    }

    private static boolean hasApproveValue(Object value) {
        return Objects.nonNull(value) && StringUtils.isNotBlank(String.valueOf(value));
    }

    /**
     * 列表数据处理 增加行号
     * 开启业务行号合并时保留已有行号，否则统一使用自增行号
     *
     * @param array            数据
     * @param lineNumMergeFlag 是否保留业务行号
     */
    private static JSONArray handlerTabulation(JSONArray array, boolean lineNumMergeFlag) {
        for (int i = 0; i < array.size(); i++) {
            String jsonString = array.getString(i);
            if (JSON.isValidObject(jsonString)) {
                JSONObject jsonObject = array.getJSONObject(i);
                if (lineNumMergeFlag) {
                    // 开启按行号合并时，优先保留业务返回的行号
                    String lineNumKey = null;
                    Object existingValue = null;
                    for (String key : jsonObject.keySet()) {
                        if (key.endsWith("行号")) {
                            lineNumKey = key;
                            existingValue = jsonObject.get(key);
                            break;
                        }
                    }

                    if (lineNumKey == null) {
                        lineNumKey = "行号";
                    }

                    if (existingValue == null || existingValue.toString().isEmpty()) {
                        jsonObject.put(lineNumKey, i + 1);
                    }
                } else {
                    // 默认按自增行号处理，避免其他单据因重复业务行号误合并
                    jsonObject.put("行号", i + 1);
                }
                array.set(i, jsonObject);
            }
        }
        return array;
    }

    public static ByteArrayOutputStream getBos(InputStream in) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try {
            BufferedInputStream br = new BufferedInputStream(in);
            for (int c; (c = br.read()) != -1; ) {
                bos.write(c);
            }
            br.close();
        } catch (Exception e) {
            log.error("", e);
        }
        return bos;
    }

    public static void checkKeys(JSONObject jsonObject, PrintModel printModel) throws ServiceException {
        for (String key : jsonObject.keySet()) {
            if (key.contains("缩略图")) {
                printModel.setPdfContainsImagesFlag(true);
//                throw new ServiceException(此功能暂不支持模板配置缩略图，请使用导出Excel或更换打印模板");
            }
            Object value = jsonObject.get(key);
            if (value instanceof JSONObject) {
                checkKeys((JSONObject) value, printModel);
            }
        }
    }

    //报关单证六合一
    public static SysRuleBillCodeEnum isSysRuleBillCode(SysPrintTemplate template, SysRuleBill bill) {
        SysRuleBillCodeEnum codeEnum = null;
        if (Objects.nonNull(template)) {
            //模板类型 1申报要素 2报关委托书 3装箱单 4商业发票 5报关单 6报关合同
            codeEnum = switch (template.getTemplateDocumentType()) {
                case NumberConstants.ONE -> SysRuleBillCodeEnum.DECLARATION_ELEMENTS;
                case NumberConstants.TWO -> SysRuleBillCodeEnum.DECLARATION_ENTRUST;
                case NumberConstants.THREE -> SysRuleBillCodeEnum.BOXING_ORDER;
                case NumberConstants.FOUR -> SysRuleBillCodeEnum.COMMERCIAL_INVOICE;
                case NumberConstants.FIVE -> SysRuleBillCodeEnum.DECLARATION_ORDER;
                case NumberConstants.SIX -> SysRuleBillCodeEnum.DECLARATION_CONTRACT;
                default -> null;
            };
            if (Objects.nonNull(codeEnum) && Objects.nonNull(bill)) {
                bill.setBillCode(codeEnum.getCode());
                bill.setBillName(codeEnum.getDesc());
            }
        }
        return codeEnum;
    }

    /**
     * 打印数据获取
     * * @param response HttpServletResponse
     *
     * @param template 打印模板
     * @param orderId  业务订单ID
     * @return PrintDateVo
     */
    public PrintDateVo getPrintData(SysPrintTemplate template, Long orderId) {
        PrintDateVo vo = new PrintDateVo();
        //检查是否配置模板
        if (Objects.isNull(template.getTemplateId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39451);
        }
        //检查是否是xlsx类型的excel模板
        SysFileRelated fileRelated = fileRelatedSearchService.getFileRelatedById(template.getRelatedId());
        if (Objects.isNull(fileRelated) || StringUtils.isEmpty(fileRelated.getFileExt())) {
            throw new ServiceException(BusinessCenterErrorCode.E39452);
        }
        if (!StringUtils.containsAny(fileRelated.getFileExt().toLowerCase(), "xls", "xlsx")) {
            throw new ServiceException(BusinessCenterErrorCode.E39453);
        }
        // 查询系统单据
        SysRuleBill bill = sysRuleBillService.getById(template.getBillId());
        if (Objects.isNull(bill)) {
            throw new ServiceException(BusinessCenterErrorCode.E39454);
        }
        List<SysPrintTemplateData> tmpDataList = sysPrintTemplateDataService.listDataById(
                bill.getId());
        if (CollUtil.isEmpty(tmpDataList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39455);
        }
        try {
            //报关单证六合一
            isSysRuleBillCode(template, bill);
            //根据业务获得打印文件code
            IBizPrintService printService = printTemplateContext.getBizInterface(
                    bill.getBillCode(), tmpDataList.get(0).getDataCode());
            // 调用接口处理业务数据
            BizExcelPrintCodeAccountVo bizExcelPrintCodeAccountVo = printService.loadOrderCodeAndAccountId(orderId);
            //处理excel模板数据(单号_年月日时分秒)
            String fileName = getFileName(bill, bizExcelPrintCodeAccountVo, FileExtEnum.XLSX);
            FileItem item = new DiskFileItemFactory().createItem("file",
                    MediaType.MULTIPART_FORM_DATA_VALUE,
                    true,
                    fileName);
            // 获取关联附件信息
            SysPrintBillSetUpRespVo printBill = sysPrintBillSetUpService.getPrintBillSetUpByBillId(template.getBillId(), template.getTemplateId());
            // 制单人审批签名信息
            Map<String, String> electronicSignaturePathMap = Maps.newHashMap();
            PrintHandlerParams params = new PrintHandlerParams(
                    fileRelated,
                    bill,
                    orderId,
                    item.getOutputStream(),
                    printService,
                    bizExcelPrintCodeAccountVo.getCollectionAccountId(),
                    printBill.getAttachmentType(),
                    electronicSignaturePathMap,
                    false
            );
            this.handlerBaseData4Excel(params);
            //获得输出流转成输入流
            MultipartFile[] fileDatas = new MultipartFile[] {new CommonsMultipartFile(item)};
            FileItem finalItem = null;
            for (MultipartFile file : fileDatas) {
                try (InputStream stream = file.getInputStream()) {
                    //读取模板文档 替换数据
                    List<PrintDeleteHideVo> deleteHideVos = ExcelReadUtil.readData(stream);
                    // 数据替换
                    finalItem = ExcelSheetDataHandlerUtil.handlerDeleteHideData(item, deleteHideVos);
                } catch (Exception e) {
                    // 删除/隐藏处理为可选后处理, 失败时回退使用原始填充文件, 并记录完整异常便于定位
                    log.error("打印删除/隐藏数据处理失败, 回退使用原始填充文件！sysFile = {}", file, e);
                }
            }
            // 处理后重新赋值(删除/隐藏处理失败时 finalItem 为空, 回退使用原始填充文件) 误删
            FileItem exportItem = Objects.nonNull(finalItem) ? finalItem : item;
            fileDatas = new MultipartFile[] {new CommonsMultipartFile(exportItem)};
            List<SysFile> fileList = new ArrayList<>();
            for (MultipartFile file : fileDatas) {
                try (InputStream stream = file.getInputStream()) {
                    SysFile uploadFile = new SysFile();
                    uploadFile.setMd5Code(DigestUtil.md5Hex(stream));
                    uploadFile.setFileRealName(fileName);
                    fileList.add(uploadFile);
                } catch (Exception e) {
                    log.error("文件计算MD5值失败！sysFile = {}", file);
                }
            }

            List<SysFileVo> uploadedFile = sysFileService.dealSysFilesByMd5Code(fileList);
            if (!uploadedFile.isEmpty()) {
                vo.setUrl(uploadedFile.get(0).getFilePath());
                vo.setFileId(uploadedFile.get(0).getFileId());
                vo.setFileName(fileName);
                return vo;
            }
            // 上传并记录失败文件
            List<SysFile> sysFiles = BeanUtil.copyToList(uploadedFile, SysFile.class);
            List<SysFile> files = FileUploadUtils.upload(fileDatas, FileObjTypeEnum.PRINT_TEMPLATE.getObjType(), sysFiles, template.getTenantId(), template.getOrgId());
            sysFileService.saveImportFile(files);
            log.info("files={}", JSON.toJSONString(files));
            if (CollUtil.isNotEmpty(files)) {
                vo.setUrl(files.get(0).getFilePath());
                vo.setFileId(files.get(0).getFileId());
                vo.setFileName(fileName);
                return vo;
            }
            throw new ServiceException(BusinessCenterErrorCode.E39462);
        } catch (ServiceException e) {
            log.error("getPrintData service exception", e);
            throw e;
        } catch (Exception e) {
            log.error("getPrintData exception", e);
            throw new ServiceException(e);
        }
    }

    public File getPrintDataByPdf(SysPrintTemplate template, Long orderId) {
        try {
            //检查是否配置模板
            if (Objects.isNull(template) || Objects.isNull(template.getRelatedId())) {
                throw new ServiceException(BusinessCenterErrorCode.E39451);
            }
            //检查是否是xlsx类型的excel模板
            SysFileRelated fileRelated = fileRelatedSearchService.getFileRelatedById(template.getRelatedId());
            if (Objects.isNull(fileRelated) || StringUtils.isEmpty(fileRelated.getFileExt())) {
                throw new ServiceException(BusinessCenterErrorCode.E39452);
            }
            if (!StringUtils.containsAny(fileRelated.getFileExt().toLowerCase(), "xls", "xlsx")) {
                throw new ServiceException(BusinessCenterErrorCode.E39453);
            }
            // 查询系统单据
            SysRuleBill bill = sysRuleBillService.getById(template.getBillId());
            if (Objects.isNull(bill)) {
                throw new ServiceException(BusinessCenterErrorCode.E39454);
            }
            List<SysPrintTemplateData> tmpDataList = sysPrintTemplateDataService.listDataById(
                    bill.getId());
            if (CollUtil.isEmpty(tmpDataList)) {
                throw new ServiceException(BusinessCenterErrorCode.E39455);
            }
            //根据业务获得打印文件code
            IBizPrintService printService = printTemplateContext.getBizInterface(
                    bill.getBillCode(), tmpDataList.get(0).getDataCode());
            // 调用接口处理业务数据
            BizExcelPrintCodeAccountVo bizExcelPrintCodeAccountVo = printService.loadOrderCodeAndAccountId(orderId);
            //处理excel模板数据(单号_年月日时分秒)
            String fileName = DateUtil.format(new Date(), DatePattern.PURE_DATE_PATTERN) + ".xlsx";
            FileItem item = new DiskFileItemFactory().createItem("file",
                    MediaType.MULTIPART_FORM_DATA_VALUE,
                    true,
                    fileName);
            // 获取关联附件信息
            SysPrintBillSetUpRespVo printBill = sysPrintBillSetUpService.getPrintBillSetUpByBillId(template.getBillId(), template.getTemplateId());
            // 制单人审批签名信息
            Map<String, String> electronicSignaturePathMap = Maps.newHashMap();
            PrintHandlerParams params = new PrintHandlerParams(
                    fileRelated,
                    bill,
                    orderId,
                    item.getOutputStream(),
                    printService,
                    bizExcelPrintCodeAccountVo.getCollectionAccountId(),
                    printBill.getAttachmentType(),
                    electronicSignaturePathMap,
                    true
            );
            PrintModel printModel = this.handlerBaseData4Excel(params);
            String uniquePrefix = generateUniquePrefix();
            String uniqueExcelFile = PATH_TEMP + uniquePrefix + XLS_FILE + ".xlsx";
            File fileExcel = new File(uniqueExcelFile);
            //获得输出流转成输入流
            MultipartFile[] fileDatas = new MultipartFile[] {new CommonsMultipartFile(item)};
            List<SysFile> fileList = new ArrayList<>();
            for (MultipartFile file : fileDatas) {
                try (InputStream stream = file.getInputStream()) {
                    SysFile uploadFile = new SysFile();
                    uploadFile.setFileRealName(fileName);
                    fileList.add(uploadFile);
                    try (OutputStream outputStream = new FileOutputStream(fileExcel)) {
                        byte[] buffer = new byte[1024];
                        int length;
                        while ((length = stream.read(buffer)) != -1) {
                            outputStream.write(buffer, 0, length);
                        }
                    }
                } catch (Exception e) {
                    log.error("文件计算MD5值失败！sysFile = {}", file, e);
                }
            }
            //上传前处理pdf
            return dealPdf(printModel, getFileName(bill, bizExcelPrintCodeAccountVo, FileExtEnum.PDF), fileExcel.getAbsolutePath());
        } catch (ServiceException e) {
            log.error("getPrintDataByExcel service exception", e);
            throw e;
        } catch (Exception e) {
            log.error("getPrintDataByExcel exception", e);
            throw new ServiceException(e);
        }
    }

    /**
     * 打印数据获取
     * * @param response HttpServletResponse
     *
     * @param bill     单据
     * @param template 打印模板
     * @param orderId  业务订单ID
     * @return PrintDateVo
     */
    public File getPrintDataByExcel(SysRuleBill bill, SysPrintTemplate template, Long orderId) {
        try {
            //检查是否是xlsx类型的excel模板
            SysFileRelated fileRelated = fileRelatedSearchService.getFileRelatedById(template.getRelatedId());
            if (Objects.isNull(fileRelated) || StringUtils.isEmpty(fileRelated.getFileExt())) {
                throw new ServiceException(BusinessCenterErrorCode.E39452);
            }
            if (!StringUtils.containsAny(fileRelated.getFileExt().toLowerCase(), "xls", "xlsx")) {
                throw new ServiceException(BusinessCenterErrorCode.E39453);
            }
            List<SysPrintTemplateData> tmpDataList = sysPrintTemplateDataService.listDataById(bill.getId());
            if (CollUtil.isEmpty(tmpDataList)) {
                throw new ServiceException(BusinessCenterErrorCode.E39455);
            }
            //根据业务获得打印文件code
            IBizPrintService printService = printTemplateContext.getBizInterface(
                    bill.getBillCode(), tmpDataList.get(0).getDataCode());
            // 调用接口处理业务数据
            BizExcelPrintCodeAccountVo bizExcelPrintCodeAccountVo = printService.loadOrderCodeAndAccountId(orderId);
            //处理excel模板数据(单号_年月日时分秒)
            String fileName = DateUtil.format(new Date(), DatePattern.PURE_DATE_PATTERN) + ".xlsx";
            FileItem item = new DiskFileItemFactory().createItem("file",
                    MediaType.MULTIPART_FORM_DATA_VALUE,
                    true,
                    fileName);
            // 获取关联附件信息
            SysPrintBillSetUpRespVo printBill = sysPrintBillSetUpService.getPrintBillSetUpByBillId(template.getBillId(), template.getTemplateId());
            // 制单人审批签名信息
            Map<String, String> electronicSignaturePathMap = Maps.newHashMap();
            PrintHandlerParams params = new PrintHandlerParams(
                    fileRelated,
                    bill,
                    orderId,
                    item.getOutputStream(),
                    printService,
                    bizExcelPrintCodeAccountVo.getCollectionAccountId(),
                    printBill.getAttachmentType(),
                    electronicSignaturePathMap,
                    true
            );
            File tempPrintPdfDir = new File(PATH_TEMP + File.separator + TEMP_PRINT_PDF);
            // 检查目录是否存在，不存在则创建
            if (!tempPrintPdfDir.exists()) {
                if (!tempPrintPdfDir.mkdirs()) {
                    // 处理创建失败的情况（例如记录日志、抛出自定义异常）
                    log.error("无法创建目录: " + tempPrintPdfDir.getAbsolutePath());
                    // 可选择抛出异常终止程序
                    throw new ServiceException(CommonErrorCode.CREATE_DIRECTORY_FAILED, tempPrintPdfDir.getAbsolutePath());
                }
            }
            PrintModel printModel = this.handlerBaseData4Excel(params);
            String uniquePrefix = generateUniquePrefix();
            String uniqueExcelFile = PATH_TEMP + uniquePrefix + XLS_FILE + ".xlsx";
            File fileExcel = new File(uniqueExcelFile);
            //获得输出流转成输入流
            MultipartFile[] fileDatas = new MultipartFile[] {new CommonsMultipartFile(item)};
            for (MultipartFile file : fileDatas) {
                try (InputStream stream = file.getInputStream()) {
                    try (OutputStream outputStream = new FileOutputStream(fileExcel)) {
                        byte[] buffer = new byte[1024];
                        int length;
                        while ((length = stream.read(buffer)) != -1) {
                            outputStream.write(buffer, 0, length);
                        }
                    }
                }
            }
            //读取模板文档 替换数据
            List<PrintDeleteHideVo> deleteHideVos = ExcelReadUtil.readData(new FileInputStream(fileExcel));
            // 数据替换
            ExcelSheetDataHandlerUtil.handlerDeleteHideData(item, fileExcel.getAbsolutePath(), deleteHideVos);
            //上传前处理pdf
            return dealPdf(printModel, getFileName(bill, bizExcelPrintCodeAccountVo, FileExtEnum.PDF), fileExcel.getAbsolutePath(), electronicSignaturePathMap);
        } catch (ServiceException e) {
            log.error("getPrintDataByExcel service exception", e);
            throw e;
        } catch (Exception e) {
            log.error("getPrintDataByExcel exception", e);
            throw new ServiceException(e);
        }
    }

    public CheckPrintDataAttachmentVo checkPrintDataAttachment(SysPrintTemplate template, Long orderId) {
        // 查询系统单据
        SysRuleBill bill = sysRuleBillService.getById(template.getBillId());
        if (Objects.isNull(bill)) {
            throw new ServiceException(BusinessCenterErrorCode.E39454);
        }

        List<SysPrintTemplateData> tmpDataList = sysPrintTemplateDataService.listDataById(
                bill.getId());
        if (CollUtil.isEmpty(tmpDataList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39454);
        }

        IBizPrintService printService = printTemplateContext.getBizInterface(
                bill.getBillCode(), tmpDataList.get(1).getDataCode());
        // 调用接口处理业务数据
        return printService.checkPrintDataAttachment(orderId);
    }

    private File dealPdf(PrintModel printModel, String fileName, String filePdf) throws IOException {
        return dealPdf(printModel, fileName, filePdf, new HashMap<>());
    }

    /**
     * 解析打印方向：优先使用用户打印设置中的打印方向，其次使用PrintModel中的landscapeMode
     *
     * @param printModel 打印模型
     * @return true=横排打印，false=竖排打印
     */
    private boolean resolveLandscape(PrintModel printModel) {
        PrintContext printContext = PrintContextHolder.getContext();
        if (Objects.nonNull(printContext) && Objects.nonNull(printContext.getPrintOrientation())) {
            return PrintOrientationEnum.isLandscape(printContext.getPrintOrientation());
        }
        return BooleanUtil.isTrue(printModel.getLandscapeMode());
    }

    /**
     * 解析打印方向（无PrintModel场景）：从PrintContext获取打印方向
     *
     * @return true=横排打印，false=竖排打印
     */
    private boolean resolveLandscape() {
        PrintContext printContext = PrintContextHolder.getContext();
        if (Objects.nonNull(printContext) && Objects.nonNull(printContext.getPrintOrientation())) {
            return PrintOrientationEnum.isLandscape(printContext.getPrintOrientation());
        }
        return false;
    }

    //处理单个Excel数据
    private File dealPdf(PrintModel printModel, String fileName, String fileExcel, Map<String, String> electronicSignaturePathMap) throws IOException {
        // 构建目录路径（使用 File.separator 确保跨平台兼容）
        File tempPrintPdfDir = new File(PATH_TEMP + File.separator + TEMP_PRINT_PDF);
        // 检查目录是否存在，不存在则创建
        if (!tempPrintPdfDir.exists()) {
            if (!tempPrintPdfDir.mkdirs()) {
                // 处理创建失败的情况（例如记录日志、抛出自定义异常）
                log.error("无法创建目录: " + tempPrintPdfDir.getAbsolutePath());
                // 可选择抛出异常终止程序
                throw new ServiceException(CommonErrorCode.CREATE_DIRECTORY_FAILED, tempPrintPdfDir.getAbsolutePath());
            }
        }
        // 获取第一个工作表中的图片
        List<Picture> pictures = new ArrayList<>();
        // 生成唯一的文件名前缀
        String uniquePrefix = generateUniquePrefix();
        String uniqueD11Pdf = PATH_TEMP + uniquePrefix + D_1_1_PDF + ".pdf";
        String uniquePdf2File = PATH_TEMP + uniquePrefix + PDF2_FILE + ".pdf";
        // 获取横向打印模式设置（优先使用用户打印设置中的打印方向，其次使用PrintModel中的landscapeMode）
        boolean landscape = resolveLandscape(printModel);
        HtmlToPdfUtils.excelToPdf(fileExcel, pictures, uniqueD11Pdf, landscape);
        String uniqueHtmlFile = PATH_TEMP + uniquePrefix + HTML_FILE + ".html";
        String tempImageDir = PATH_TEMP + uniquePrefix + "images" + File.separator;
        // 传递landscape参数以实现内容自适应页宽
        HtmlToPdfUtils.excelToHtml(fileExcel, uniqueHtmlFile, tempImageDir, landscape);
        // 还原富文本单元格中被Aspose转义的HTML标签，交由iText渲染样式与表格
        HtmlToPdfUtils.restoreRichTextHtml(uniqueHtmlFile);
        Boolean pdfContainsImagesFlag = printModel.getPdfContainsImagesFlag();
        if (BooleanUtil.isTrue(pdfContainsImagesFlag) || CollUtil.isNotEmpty(pictures)) {
            HtmlToPdfUtils.processImage(uniqueHtmlFile);
        }

        String uniquePdfFile = PATH_TEMP + uniquePrefix + PDF_FILE + ".pdf";
        String uniqueD13Pdf = PATH_TEMP + uniquePrefix + D_1_3_PDF + ".pdf";
        String uniqueMergePdf4 = PATH_TEMP + uniquePrefix + MERGE_PDF + "4.pdf";
        String uniqueFinalPdf = PATH_TEMP + uniquePrefix + FINAL_PDF + ".pdf";
        HtmlToPdfUtils.convertToPdf(uniqueHtmlFile, WINDOWS_FONTS_SIMSUN_TTC_0, uniquePdfFile, uniquePdf2File, pictures, landscape);

        try (PdfReader reader1 = new PdfReader(uniquePdfFile);
             PdfReader reader2 = new PdfReader(uniqueD11Pdf);
             PdfWriter writer = new PdfWriter(uniqueD13Pdf);
             PdfDocument pdfDoc = new PdfDocument(writer);
             PdfDocument firstSourcePdf = new PdfDocument(reader1);
             PdfDocument secondSourcePdf = new PdfDocument(reader2)) {
            // 处理 PDF 文档
            firstSourcePdf.copyPagesTo(1, firstSourcePdf.getNumberOfPages(), pdfDoc);
            for (int i = 2; i <= secondSourcePdf.getNumberOfPages(); i++) {
                pdfDoc.addPage(secondSourcePdf.getPage(i).copyTo(pdfDoc));
            }
        } catch (IOException e) {
            log.error("Error processing PDF files", e);
        }

        // 获取签名信息
        boolean getSignature;

        if (Boolean.TRUE.equals(printModel.getIsEnableApproval())) {
            getSignature = PcsFlowStateEnum.AGREED.getCode().equals(printModel.getOrderFlowStatus());
        } else {
            getSignature = true;
        }
        Map<String, String> signatureMap = getSignatureMap(getSignature);
        signatureMap.putAll(electronicSignaturePathMap);

        // 公司页眉logo
        String headerLogoPath = signatureMap.get("headerLogo");

        //分页和固定页脚图片
        ItextfenyeUtils.pdfs(uniqueD13Pdf, headerLogoPath, uniqueMergePdf4);

        //印章和logo
        try (FileOutputStream outputStream = new FileOutputStream(uniqueFinalPdf)) {
            HtmlToPdfUtils.signatureAndLogo(uniqueMergePdf4, outputStream, signatureMap);
        } catch (IOException | DocumentException e) {
            log.error("signatureAndLogo exception", e);
        }
        File file = new File(uniqueFinalPdf);
        File newFile = new File(TEMP_PRINT_PDF + fileName);
        FileUtils.copyFile(file, newFile);

        // 删除临时文件
        deleteTempFile(fileExcel);
        deleteTempFile(uniqueHtmlFile);
        deleteTempFile(uniquePdfFile);
        deleteTempFile(uniquePdf2File);
        deleteTempFile(uniqueD11Pdf);
        deleteTempFile(uniqueD13Pdf);
        deleteTempFile(uniqueMergePdf4);
        deleteTempFile(uniqueFinalPdf);
        deleteTempFile(tempImageDir);

        return newFile;
    }

    private void deleteTempFile(String filePath) {
        File file = new File(filePath);
        int maxRetries = 5;
        int retries = 0;
        while (file.exists() && retries < maxRetries) {
            boolean deleted;
            if (file.isDirectory()) {
                deleted = deleteDirectory(file);
            } else {
                deleted = file.delete();
            }

            if (deleted) {
                log.info("File/Directory deleted successfully: {}", filePath);
                break;
            }
            try {
                Thread.sleep(1000); // 等待 1 秒后重试
            } catch (InterruptedException e) {
                log.error("Thread interrupted while waiting to delete file", e);
            }
            retries++;
        }
        if (file.exists()) {
            log.error("Failed to delete file/directory after {} retries: {}", maxRetries, filePath);
        }
    }

    private boolean deleteDirectory(File directory) {
        if (directory.exists()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteDirectory(file);
                    } else {
                        file.delete();
                    }
                }
            }
            return directory.delete();
        }
        return false;
    }

    private String generateUniquePrefix() {
        // fix：时间戳方式生成存在问题：同一毫秒内遍历两次生成时间戳相同，导致文件唯一 名重复，后面文件覆盖前面的，修复成为雪花id方式生成唯一文件名
        return File.separator + TEMP_PRINT_PDF + IdWorker.getId() + "_" + Thread.currentThread().getId() + "_";
    }

    /**
     * 获取模板设置的签名和签章信息
     *
     * @param getSignature 是否获取公章路径
     */
    public Map<String, String> getSignatureMap(Boolean getSignature) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return organizationService.getOrgAndUserSignature(user.getOrgId(), getSignature);
    }

    /**
     * 模板下载
     *
     * @param response 相应数据
     * @param template 模板数据
     * @param orderId  单据id
     */
    public void download(HttpServletResponse response, SysPrintTemplate template, Long orderId) {
        try {
            //检查是否是xlsx类型的excel模板
            SysFile sysFile = sysFileService.getFileByFileId(template.getRelatedId());
            if (Objects.isNull(sysFile) || StringUtils.isEmpty(sysFile.getFileExt())) {
                throw new ServiceException(BusinessCenterErrorCode.E39452);
            }
            if (!StringUtils.equals("xlsx", sysFile.getFileExt().toLowerCase())) {
                throw new ServiceException(BusinessCenterErrorCode.E39453);
            }
            PrintDateVo printData = getPrintData(template, orderId);
            if (Objects.isNull(printData)) {
                throw new ServiceException(BusinessCenterErrorCode.E39456);
            }
            SysFileRelated fileRelated = fileRelatedSearchService.getFileRelatedById(template.getRelatedId());
            InputStream stream = this.getInputStream(fileRelated);
            response.setContentType("application/octet-stream");
            String encodedFileName = URLEncoder.encode(template.getTemplateName(), StandardCharsets.UTF_8);
            response.setHeader("Content-disposition", "attachment;filename=" + encodedFileName);
            OutputStream out = response.getOutputStream();
            ByteArrayOutputStream bos = getBos(stream);
            bos.flush();
            out.flush();
        } catch (IOException e) {
            throw new ServiceException(e);
        }
    }

    /**
     * 数据处理绑定
     *
     * @throws IOException 业务处理异常
     */
    private PrintModel handlerBaseData4Excel(PrintHandlerParams params) throws IOException {
        SysFileRelated fileRelated = params.fileRelated;
        SysRuleBill bill = params.bill;
        Long orderId = params.orderId;
        OutputStream out = params.out;
        IBizPrintService bizPrintService = params.bizPrintService;
        Long collectionAccountId = params.collectionAccountId;
        Integer attachmentType = params.attachmentType;
        Map<String, String> electronicSignaturePathMap = params.electronicSignaturePathMap;
        boolean isPdf = params.isPdf;
        // 输出类型写入打印上下文：业务数据源据此决定富文本保留HTML(PDF经Aspose/iText渲染)还是转纯文本(Excel文件)
        setPdfOutputToContext(isPdf);
        InputStream stream = this.getInputStream(fileRelated);
        Map<String, List<String>> dataGroupMap = this.getBindGroupByData4Excel(stream, fileRelated);
        List<String> tmpDataNameList = PrintTemplateUtil.getTemplateDataCode(dataGroupMap);
        if (CollectionUtils.isEmpty(tmpDataNameList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39457);
        }
        List<SysPrintTemplateData> tmpDataList = sysPrintTemplateDataService.listDataByName(bill.getId(), tmpDataNameList);
        if (CollectionUtils.isEmpty(tmpDataList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39457);
        }
        InputStream templateStream = this.getInputStream(fileRelated);
        Map<String, Object> bizData = this.callBizService(tmpDataList, bill, orderId);
        if (CollectionUtils.isEmpty(bizData)) {
            throw new ServiceException(BusinessCenterErrorCode.E39458);
        }
        electronicSignaturePathMap.putAll(bizPrintService.getSignatureMap(Collections.singletonList(orderId)));
        Map<String, Object> rsMap = new HashMap<>(bizData);
        PrintModel printModel = createCommonParam(bizData, collectionAccountId);
        Map<String, Object> commonData = this.callCommonService(tmpDataList, printModel, bill);
        rsMap.putAll(commonData);

        for (Map.Entry<String, Object> entry : commonData.entrySet()) {
            if (entry.getValue() instanceof JSONObject obj) {
                handlerCreator(obj, electronicSignaturePathMap);
            }
        }
        //Pdf附件地址
        List<BufferedImage> fileImages = new ArrayList<>();
        //订单编号
        List<String> orderCodeList = new ArrayList<>();
        //产品编号
        List<String> productCodeList = new ArrayList<>();
        //模板数据
        JSONObject fillData = new JSONObject();
        List<String> specialFields = bizPrintService.specialFields();
        // 插行计数前应用单据级打印数据处理：仅差旅报销单需要（多段行程合成行程信息行/表头行，
        // 使插行计数与实际填充行数一致）。其他单据的 specialDealProcessingFields 在下方填充循环内
        // 按单调用（与原逻辑保持一致，见循环内 specialDealProcessingFields(obj, orderId)）。
        if (Objects.equals(bill.getBillCode(), SysRuleBillCodeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getCode())) {
            PrintRowExpandUtil.applySpecialDealProcessing(bizPrintService, rsMap, orderId);
        }
        //处理数据集合，以及模板写入数据
        for (Map.Entry<String, Object> stringObjectEntry : rsMap.entrySet()) {
            //模板填充
            if (stringObjectEntry.getValue() instanceof JSONObject) {
                String key = stringObjectEntry.getKey();
                if (dataGroupMap.containsKey(key)) {
                    List<String> keys = dataGroupMap.get(key);
                    JSONObject obj = JSON.parseObject(stringObjectEntry.getValue().toString());
                    //提前特殊处理，放置新元素
                    bizPrintService.specialProcessingFields(obj, StringUtils.EMPTY);
                    // 单据级特殊数据（如付款申请单的「关联订单集合-所有源单编号」，供 specialFields 中的
                    // 「关联订单集合-源单编号」取值）；必须作用于当前副本 obj，不能只在 rsMap 上做
                    bizPrintService.specialDealProcessingFields(obj, orderId);
                    for (String printKey : keys) {
                        if (specialFields.contains(printKey)) {
                            String specialValue = bizPrintService.specialProcessingFields(obj, printKey);
                            fillData.put(printKey, specialValue);
                        } else {
                            //正常字段处理
                            String data = JhJsonUtils.findValueByKey(obj, printKey);
                            if (StringUtils.isNotEmpty(data) && isHtmlRichText(data)) {
                                data = this.processRichTextFromString(data);
                                fillData.put(printKey, data);
                            } else {
                                // 数字文本（不含账号等超长数字）转为数值类型填充，避免导出的Excel出现“数字为文本类型”的绿色角标
                                fillData.put(printKey, JhJsonUtils.convertNumericString(data));
                            }
                        }
                    }
                }
                JSONObject obj = JSON.parseObject(stringObjectEntry.getValue().toString());
                try {
                    // 调用业务数据源
                    IBizPrintService printService = printTemplateContext.getBizInterface(bill.getBillCode(), tmpDataList.get(0).getDataCode());
                    // 调用接口处理业务数据
                    printService.dealPrintData(obj, orderCodeList, productCodeList);
                } catch (Exception e) {
                    log.info("公共数据不需要做特殊处理");
                }
            }
        }
        if (isPdf) {
            checkKeys(fillData, printModel);
        }
        // 附件以及产品关联附件处理
        SysPrintTemplateData templateData = tmpDataList.stream().filter(data -> !Objects.equals(data.getBillId(), NumberConstants.LONG_MINUS_ONE))
                .findFirst().orElse(null);
        if (Objects.nonNull(templateData)) {
            // 调用业务数据源
            IBizPrintService printService = printTemplateContext.getBizInterface(
                    bill.getBillCode(), templateData.getDataCode());
            // 附件处理
            dealPrintImgData(printService, fileImages, orderId, attachmentType);
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        boolean lineNumMergeFlag = BooleanUtil.isTrue(printModel.getLineNumMergeFlag());
        // 批量分支(无名FillWrapper): 明细多于占位行会覆盖表尾, 建writer前插行; 单据分支(singlePrint): 补孪生占位符{前缀.短名}(幂等)
        if (!sysPrintTemplateService.singlePrint(bill)) {
            templateStream = PrintRowExpandUtil.expandTemplateRows(templateStream, dataGroupMap, rsMap);
        } else {
            templateStream = PrintRowExpandUtil.ensureTwinPlaceholders(templateStream);
        }
        ExcelWriter writer;
        if (lineNumMergeFlag) {
            writer = EasyExcelFactory.write(baos).excelType(ExcelTypeEnum.XLSX).withTemplate(templateStream)
                    .registerWriteHandler(new MergeLineHandler())
                    .registerWriteHandler(new LineNumMergeHandler(0))
                    .build();
        } else {
            writer = EasyExcelFactory.write(baos).excelType(ExcelTypeEnum.XLSX).withTemplate(templateStream)
                    .registerWriteHandler(new MergeLineHandler())
                    .build();
        }
        WriteSheet sheet = EasyExcelFactory.writerSheet(0).registerWriteHandler(new JhExcelHandler(1, fileImages.size() + 1)).build();
        //文本填充
        writer.fill(fillData, sheet);
        fillData(bill, orderId, dataGroupMap, rsMap, writer, sheet, lineNumMergeFlag);
        // 差旅报销单：合成的循环表头行(序号/费用日期/费用名称/费用金额)以数据行填充、样式继承模板明细行，
        // 明细行左对齐时表头会跟随左对齐；此处按表头文字识别后统一设为水平居中，与模板表头行保持一致
        if (Objects.equals(bill.getBillCode(), SysRuleBillCodeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getCode())) {
            this.centerListHeaderCells(writer);
        }
        //添加pdf,jpg,jpeg,png 等类型图片  //遍历附件 根据附件添加sheet页
        int i = 0;
        for (BufferedImage bufferedImage : fileImages) {
            this.createImageSheet(writer, bufferedImage, String.join(",", productCodeList), String.join(",", orderCodeList), "附件" + i, i + 2, fileImages.size() + 1);
            i++;
        }
        // 填充内容信息
        Map<Long, BizAttachmentVo> fillAttachmentInformation = bizPrintService.getFillAttachmentInformation(Collections.singletonList(orderId));
        for (Map.Entry<Long, BizAttachmentVo> entry : fillAttachmentInformation.entrySet()) {
            this.createContactSheet(writer, entry);
        }
        writer.finish();
        extractedLogos(printModel, electronicSignaturePathMap, baos, out);
        return printModel;
    }

    /**
     * 记录本次Excel打印链路是否输出PDF到打印上下文，供业务数据源区分富文本输出形态。
     *
     * @param isPdf 是否输出PDF
     */
    private void setPdfOutputToContext(boolean isPdf) {
        PrintContext context = PrintContextHolder.getContext();
        if (Objects.isNull(context)) {
            context = new PrintContext();
            PrintContextHolder.setContext(context);
        }
        context.setPdfOutput(isPdf);
    }

    private void extractedLogos(PrintModel printModel, Map<String, String> electronicSignaturePathMap, ByteArrayOutputStream baos, OutputStream out) throws IOException {
        // 获取签名信息
        boolean getSignature;
        if (Boolean.TRUE.equals(printModel.getIsEnableApproval())) {
            getSignature = PcsFlowStateEnum.AGREED.getCode().equals(printModel.getOrderFlowStatus());
        } else {
            getSignature = true;
        }
        Map<String, String> signatureMap = getSignatureMap(getSignature);
        signatureMap.putAll(electronicSignaturePathMap);

        // 处理签章和签名图片
        processSignaturesAndLogos(new ByteArrayInputStream(baos.toByteArray()), signatureMap, out);
    }

    /**
     * 差旅报销单：将循环区表头行(序号/费用日期/费用名称/费用金额)设为水平居中
     * <p>
     * 多段行程的循环表头行以数据行方式填充，样式继承模板明细行；当明细行设置为左对齐时，
     * 表头会跟随左对齐，与模板静态表头行不一致。此处按表头文字识别后单独复制样式并居中，
     * 不影响明细数据的对齐方式。
     *
     * @param writer excel 写入器（取当前 sheet）
     */
    private void centerListHeaderCells(ExcelWriter writer) {
        Sheet poiSheet = writer.writeContext().writeSheetHolder().getSheet();
        if (Objects.isNull(poiSheet)) {
            return;
        }
        Set<String> headerTexts = new HashSet<>(Arrays.asList("序号", "费用日期", "费用名称", "费用金额"));
        Workbook workbook = poiSheet.getWorkbook();
        for (Row row : poiSheet) {
            for (Cell cell : row) {
                if (cell.getCellType() != CellType.STRING || !headerTexts.contains(cell.getStringCellValue().trim())) {
                    continue;
                }
                CellStyle centerStyle = workbook.createCellStyle();
                centerStyle.cloneStyleFrom(cell.getCellStyle());
                centerStyle.setAlignment(HorizontalAlignment.CENTER);
                cell.setCellStyle(centerStyle);
            }
        }
    }

    /**
     * 使用POI处理Excel，插入签章和签名图片
     */
    private void processSignaturesAndLogos(ByteArrayInputStream excelStream,
                                           Map<String, String> electronicSignaturePathMap,
                                           OutputStream outputStream) throws IOException {
        Workbook workbook = WorkbookFactory.create(excelStream);
        for (Sheet sheet : workbook) {
            for (Row row : sheet) {
                for (Cell cell : row) {
                    if (cell.getCellType() == CellType.STRING) {
                        String cellValue = cell.getStringCellValue().trim();
                        // 检查是否是签章或签名关键字headerLogo   contractualOfficialSeal   companyOfficialSeal
                        if (cellValue != null && cellValue.length() > 0 && cellValue.indexOf("HEADER_LOGO") != -1) {
                            String imagePath = electronicSignaturePathMap.get("headerLogo");
                            if (imagePath != null && imagePath.length() > 0) {
                                // 表头LOGO：保持图片原始宽高比插入，避免拉伸变形
                                ExcelImageInsertUtil.insertImageToCell(workbook, sheet, cell, imagePath);
                            }
                        }
                    }
                }
            }
        }
        workbook.write(outputStream);
        workbook.close();
    }

    /**
     * 获取list数据集合
     *
     * @param writer     excel写入对象
     * @param bus        需要处理的对象信息
     * @param prefix     前缀信息
     * @param writeSheet sheet页信息
     */
    private void getListProperties(Object bus, String prefix, ExcelWriter writer, WriteSheet writeSheet) {
        String jsonString = JSONObject.toJSONString(bus);


        FillConfig fillConfig = FillConfig.builder().forceNewRow(Boolean.TRUE).build();
        if (JSON.isValidArray(jsonString)) {
            // 添加到list集合中
            writer.fill(new FillWrapper(prefix, JSON.parseArray(jsonString)), fillConfig, writeSheet);
            // 处理列表数据
            JSONArray array = (JSONArray) bus;
            if (!array.isEmpty()) {
                getListProperties(array.get(NumberConstants.ZERO), prefix, writer, writeSheet);
            }
        }

        if (JSON.isValidObject(jsonString) && !(bus instanceof PictureRenderData)) {
            JSONObject parse = (JSONObject) bus;
            for (Map.Entry<String, Object> entry : parse.entrySet()) {
                String newPrefix = getPrefix(prefix, entry.getKey());
                getListProperties(entry.getValue(), newPrefix, writer, writeSheet);
            }
        }
    }

    /**
     * 设置新的前缀
     *
     * @param prefix 前缀
     * @param key    新的key
     * @return 新的前缀
     */
    private String getPrefix(String prefix, String key) {
        if (StringUtils.isBlank(prefix)) {
            return key;
        }
        return String.join(StrPool.DOT, prefix, key);
    }

    /**
     * 数据填充
     *
     * @param bill         单据
     * @param orderId      订单id
     * @param dataGroupMap 数据map
     * @param rsMap        结果map
     * @param writer       writer
     * @param sheet        sheet
     */
    private void fillData(SysRuleBill bill,
                          Long orderId,
                          Map<String, List<String>> dataGroupMap,
                          Map<String, Object> rsMap,
                          ExcelWriter writer,
                          WriteSheet sheet,
                          boolean lineNumMergeFlag) {
        // 出口、内销、采购、报价单走单个打印，其他的走批量打印
        if (sysPrintTemplateService.singlePrint(bill)) {
            //处理列表数据，并填充
            dealPrintListData(dataGroupMap, rsMap, writer, sheet, lineNumMergeFlag);
        } else {
            rsMap.put(FORM_ID, orderId);
            // 将查询出的数据存放
            List<Map<String, Object>> rsList = Lists.newArrayList(rsMap);
            // 数据填充区分处理
            Map<Long, List<JSONObject>> listDataMap = new HashMap<>(NumberConstants.ONE);
            dealPrintListDataHandler(dataGroupMap, rsList, listDataMap);
            if (MapUtil.isNotEmpty(listDataMap)) {
                FillConfig fillConfig = FillConfig.builder().build();
                fillConfig.setForceNewRow(false);
                fillConfig.setAutoStyle(true);
                // 填充列表占位符
                writer.fill(new FillWrapper(listDataMap.get(orderId)), fillConfig, sheet);
            }
        }
    }

    /**
     * 判断是否是富文本字符串
     *
     * @param str html文本
     * @return true：是  false：不是
     */
    public boolean isHtmlRichText(String str) {
        String htmlPattern = "<[^>]*>";
        Pattern pattern = Pattern.compile(htmlPattern);
        Matcher matcher = pattern.matcher(str);
        return matcher.find();
    }

    //处理合并多个Excel数据
    private File dealMergePdf(MergePdfParams params) throws IOException, DocumentException {
        // 构建目录路径（使用 File.separator 确保跨平台兼容）
        File tempPrintPdfDir = new File(PATH_TEMP + File.separator + TEMP_PRINT_PDF);
        // 检查目录是否存在，不存在则创建
        if (!tempPrintPdfDir.exists()) {
            if (!tempPrintPdfDir.mkdirs()) {
                log.error("无法创建目录: " + tempPrintPdfDir.getAbsolutePath());
                throw new ServiceException(CommonErrorCode.CREATE_DIRECTORY_FAILED, tempPrintPdfDir.getAbsolutePath());
            }
        }
        List<File> files = params.getFiles();
        List<Map<String, String>> electronicSignaturePathList = params.getElectronicSignaturePathList();
        List<File> contentFiles = params.getContentFiles();
        boolean isNeedAttachment = params.isNeedAttachment();
        String fileName = params.getFileName();
        boolean hasAttachment = params.isHasAttachment();
        Long billId = params.getBillId();
        Map<String, String> signatureMap = params.getSignatureMap();
        // 生成唯一的文件名前缀
        String uniquePrefix = generateUniquePrefix();
        String uniquePdf2File = PATH_TEMP + uniquePrefix + PDF2_FILE + ".pdf";
        // 增加共有的签名信息 批量的打印目前不带公章
        Map<String, String> baseSignatureMap = Maps.newHashMap();
        if (MapUtil.isNotEmpty(signatureMap)) {
            baseSignatureMap.putAll(signatureMap);
        }
        baseSignatureMap.putAll(getSignatureMap(false));
        // 获取打印方向
        boolean landscape = resolveLandscape();
        ArrayList<File> pdfFiles = new ArrayList<>();
        int pdfIndex = NumberConstants.ONE;
        for (int i = NumberConstants.ZERO; i < files.size(); i++) {
            Map<String, String> currentSignatureMap = Maps.newHashMap(baseSignatureMap);
            // 制单人签章设置
            if (electronicSignaturePathList.size() > i) {
                currentSignatureMap.putAll(electronicSignaturePathList.get(i));
            }
            String absolutePath = files.get(i).getAbsolutePath();
            String pdf = HtmlToPdfUtils.excelToPdf(absolutePath, new ArrayList<>(), uniquePdf2File, landscape);
            String fileTmpName = concatStr(TEMP_PRINT_PDF, fileName, String.valueOf(++pdfIndex), ".pdf");
            setFile(fileTmpName);
            try (FileOutputStream outputStream = new FileOutputStream(fileTmpName);) {
                HtmlToPdfUtils.signatureAndLogo(pdf, outputStream, currentSignatureMap);
            } catch (IOException | DocumentException e) {
                log.error("dealMergePdf signatureAndLogo exception", e);
            }
            pdfFiles.add(new File(fileTmpName));
        }
        String fileNewName = concatStr(TEMP_PRINT_PDF, fileName);
        File attachmentFile = null;
        if (isNeedAttachment && hasAttachment) {
            attachmentFile = pdfFiles.remove(pdfFiles.size() - NumberConstants.ONE);
        }
        if (landscape) {
            // 横版打印：不拼接，每个PDF独立一页
            File newFile = new File(fileNewName);
            if (newFile.exists()) {
                newFile.delete();
            }
            try (com.itextpdf.kernel.pdf.PdfWriter outWriter = new com.itextpdf.kernel.pdf.PdfWriter(fileNewName);
                 com.itextpdf.kernel.pdf.PdfDocument outPdfDoc = new com.itextpdf.kernel.pdf.PdfDocument(outWriter)) {
                for (File pdfFile : pdfFiles) {
                    try (com.itextpdf.kernel.pdf.PdfReader srcReader = new com.itextpdf.kernel.pdf.PdfReader(pdfFile.getAbsolutePath());
                         com.itextpdf.kernel.pdf.PdfDocument srcPdfDoc = new com.itextpdf.kernel.pdf.PdfDocument(srcReader)) {
                        srcPdfDoc.copyPagesTo(1, srcPdfDoc.getNumberOfPages(), outPdfDoc);
                    }
                }
            } catch (IOException e) {
                log.error("横版打印合并PDF异常", e);
                throw new ServiceException(BusinessCenterErrorCode.E39502);
            }
        } else if (sysPrintTemplateService.mergePrintPageTwo(billId)) {
            MergePdfPageLine.mergePdfPageTwo(pdfFiles, fileNewName);
        } else {
            MergePdfPageLine.mergePdfPage(pdfFiles, fileNewName);
        }
        // 内容附件处理(类似于产品信息)
        String contentFileNewName = concatStr(TEMP_PRINT_PDF, fileName, "content", String.valueOf(++pdfIndex), ".pdf");
        for (int i = NumberConstants.ZERO; i < contentFiles.size(); i++) {
            String pdf = HtmlToPdfUtils.excelToPdf(contentFiles.get(i).getAbsolutePath(), new ArrayList<>(), uniquePdf2File, landscape);
            String fileTmpName = concatStr(TEMP_PRINT_PDF, fileName, String.valueOf(++pdfIndex), ".pdf");
            setFile(fileTmpName);
            try (FileOutputStream outputStream = new FileOutputStream(fileTmpName)) {
                try {
                    HtmlToPdfUtils.signatureAndLogo(pdf, outputStream, baseSignatureMap);
                } catch (IOException | DocumentException e) {
                    log.error("dealMergePdf signatureAndLogo exception", e);
                }
            }
            MergePdfPageLine.mergeAttachmentPdfPage(Lists.newArrayList(new File(fileTmpName)), contentFileNewName);
            String finaleFileNewName = concatStr(TEMP_PRINT_PDF, fileName, String.valueOf(++pdfIndex), "merged.pdf");
            try (PdfReader reader1 = new PdfReader(fileNewName);
                 PdfReader reader2 = new PdfReader(contentFileNewName);
                 PdfWriter writer = new PdfWriter(finaleFileNewName);
                 PdfDocument pdfDoc = new PdfDocument(writer);
                 PdfDocument firstSourcePdf = new PdfDocument(reader1);
                 PdfDocument secondSourcePdf = new PdfDocument(reader2)) {
                firstSourcePdf.copyPagesTo(NumberConstants.ONE, firstSourcePdf.getNumberOfPages(), pdfDoc);
                for (int y = NumberConstants.ONE; y <= secondSourcePdf.getNumberOfPages(); y++) {
                    pdfDoc.addPage(secondSourcePdf.getPage(y).copyTo(pdfDoc));
                }
            } catch (IOException e) {
                log.error("Error occurred while merging PDFs", e);
            }
            fileNewName = finaleFileNewName;
        }
        // 附件处理
        if (isNeedAttachment && hasAttachment) {
            String finaleFileNewName = concatStr(TEMP_PRINT_PDF, fileName, "merged.pdf");
            try (PdfReader reader1 = new PdfReader(fileNewName);
                 PdfReader reader2 = new PdfReader(attachmentFile);
                 PdfWriter writer = new PdfWriter(finaleFileNewName);
                 PdfDocument pdfDoc = new PdfDocument(writer);
                 PdfDocument firstSourcePdf = new PdfDocument(reader1);
                 PdfDocument secondSourcePdf = new PdfDocument(reader2)) {
                firstSourcePdf.copyPagesTo(NumberConstants.ONE, firstSourcePdf.getNumberOfPages(), pdfDoc);
                for (int i = NumberConstants.ONE; i <= secondSourcePdf.getNumberOfPages(); i++) {
                    pdfDoc.addPage(secondSourcePdf.getPage(i).copyTo(pdfDoc));
                }
            } catch (IOException e) {
                log.error("deal hasAttachment PDFs error", e);
            }
            fileNewName = finaleFileNewName;
        }
        deleteTempFile(uniquePdf2File);
        deleteTempFile(contentFileNewName);
        for (File f : files) {
            if (f.exists()) {
                f.delete();
            }
        }
        for (File f : pdfFiles) {
            if (f.exists()) {
                f.delete();
            }
        }
        for (File f : contentFiles) {
            if (f.exists()) {
                f.delete();
            }
        }
        return new File(fileNewName);
    }

    @SneakyThrows
    private void doCheckAndPrecessPdf(SysFile sysFilePdf, Long fileId, List<BufferedImage> fileImages) {
        InputStream inputStream = InputStream.nullInputStream();
        try {
            inputStream = FileDownloadUtils.downloadFile(sysFilePdf);
            PDDocument document = PDDocument.load(inputStream);
            int pageCount = document.getNumberOfPages();
            //如果超过10页则跳过 防止内存溢出
            if (pageCount > CommonConstants.PDF_PAGE_COUNT_MAX) {
                log.warn("{}文件pdf页面数超过预设阈值{}，文件ID:{} .选择跳过当前文件，继续下一个附件操作.", sysFilePdf.getFileRealName(), CommonConstants.PDF_PAGE_COUNT_MAX, fileId);
            } else {
                PDFRenderer pdfRenderer = new PDFRenderer(document);
                for (int page = 0; page < pageCount; ++page) {
                    BufferedImage image = pdfRenderer.renderImage(page, 0.9f); // DPI可以根据需要调整
                    fileImages.add(image);
                }
            }
            document.close();
        } catch (Exception e) {
            log.warn("{}文件pdf无法读取，文件ID:{} .选择跳过当前文件，继续下一个附件操作.", sysFilePdf.getFileRealName(), fileId);
        } finally {
            if (Objects.nonNull(inputStream)) {
                inputStream.close();
            }
        }
    }

    /**
     * 创建一个附件sheet
     *
     * @param writer        easyExcel获得的writer
     * @param bufferedImage 需要填充的图片信息
     * @param productNos    产品编号（以逗号分隔）
     * @param orderNo       业务主体编号
     * @param sheetName     sheet页面名称
     * @param pageNo        页脚-当前页页码
     * @param pageCount     页脚-合计分页个数
     */
    private void createImageSheet(ExcelWriter writer, BufferedImage bufferedImage, String productNos,
                                  String orderNo, String sheetName, int pageNo, int pageCount) {
        WriteSheet imageSheet = EasyExcel.writerSheet(sheetName)
                .registerWriteHandler(new CustomCellWriteWeightConfig())
                .registerWriteHandler(new MergeAndImageFillHandler(bufferedImage, productNos, orderNo, pageNo, pageCount))
                .build();

        // 这里必须指定需要头，table 会继承sheet的配置，sheet配置了不需要，table 默认也是不需要
        WriteTable writeTable0 = EasyExcel.writerTable(0).needHead(Boolean.FALSE).build();

        // 页眉不创建表头
        writer.write(this.headerData(), imageSheet, writeTable0);
    }

    /**
     * 填充内容信息
     *
     * @param writer ExcelWriter
     * @param entry  参数信息
     */
    private void createContactSheet(ExcelWriter writer, Map.Entry<Long, BizAttachmentVo> entry) {
        FileItem item = getContactFileItem(entry.getKey(), entry.getValue());
        if (item == null) {
            return;
        }
        try (InputStream inputStream = item.getInputStream()) {
            cn.hutool.poi.excel.ExcelReader excelReader = ExcelUtil.getReader(inputStream, "Sheet1");
            Sheet oldSheet = excelReader.getSheet();
            excelReader.close();

            String destSheetName = "采购合同附件";
            Workbook workbook = writer.writeContext().writeWorkbookHolder().getWorkbook();
            Sheet sheet = workbook.createSheet(destSheetName);
            EasyExcelCopyUtil.copySheet(workbook, sheet, oldSheet);
        } catch (Exception e) {
            log.info("copySheet error:", e);
        }
    }

    /**
     * 附件页面页眉填充数据
     *
     * @return 填充数据集合List
     */
    private List<HeaderAttachmentVo> headerData() {
        List<HeaderAttachmentVo> headerAttachmentVoList = new ArrayList<>();
        HeaderAttachmentVo vo = new HeaderAttachmentVo();
        vo.setHeaderStr(StringUtils.EMPTY);
        headerAttachmentVoList.add(vo);
        return headerAttachmentVoList;
    }

    /**
     * 解析使用到的字段信息
     *
     * @param stream 流信息
     * @return 字段信息
     */
    private Map<String, List<String>> getBindGroupByData4Excel(InputStream stream, SysFileRelated fileRelated) {
        Map<String, List<String>> result = Maps.newHashMap();

        // 普通文字内容
        String sourceContext = ExcelReadUtil.readComplexSheet(stream, fileRelated);
        // 电子签章 固定值
        sourceContext = sourceContext.concat(StrPool.DELIM_START).concat(PrintSignatureConstants.CREATOR_ID).concat(StrPool.DELIM_END);

        //直接绑定数据
        Pattern compile = Pattern.compile(FIELD_PATTERN);
        Matcher matcher = compile.matcher(sourceContext);
        List<String> filedList = Lists.newArrayList();
        while (matcher.find()) {
            String key = matcher.group(1);
            if (CharSequenceUtil.isNotBlank(key)) {
                if (!filedList.contains(key)) {
                    filedList.add(key);
                }
            }
        }

        String lineNumber = "";

        for (String field : filedList) {
            if (field.startsWith(".")) {
                //循环数据处理
                field = field.replace(".", "");

                String[] split = field.split("-");
                if (split.length <= 1) {
                    //记录行号
                    lineNumber = field;
                    continue;
                }
                List<String> fieldList = result.get("列表");
                if (!result.containsKey("列表") || Objects.isNull(fieldList)) {
                    fieldList = Lists.newArrayList();
                }
                fieldList.add(field);
                result.put("列表", fieldList);

            } else {
                String[] split = field.split("-");
                if (split.length <= 1) {
                    continue;
                }
                //获得以及目录
                List<String> fieldList = result.get(split[0]);
                if (Objects.isNull(fieldList)) {
                    fieldList = Lists.newArrayList();
                }
                fieldList.add(field);
                result.put(split[0], fieldList);
            }
        }

        //如果模板中有行号，且有列表数据填充需求
        if (StringUtils.isNotEmpty(lineNumber) && result.containsKey("列表")) {
            List<String> fieldList = result.get("列表");
            fieldList.add(lineNumber);
            result.put("列表", fieldList);
        }
        return result;
    }

    /**
     * 获取输入流
     *
     * @return 缓存的流数据
     * @throws IOException io异常
     */
    private InputStream getInputStream(SysFileRelated fileRelated) throws IOException {
        InputStream result = FileDownloadUtils.downloadFile(fileRelated);
        if (null == result) {
            throw new ServiceException(BusinessCenterErrorCode.E39459);
        }
        try {
            // 读取原始InputStream到字节数组
            byte[] byteArray = result.readAllBytes();

            // 使用字节数组创建新的InputStream
            InputStream newInputStream = new ByteArrayInputStream(byteArray);

            // 关闭原始的InputStream
            result.close();

            // 返回新的InputStream
            return newInputStream;
        } catch (IOException e) {
            // 确保在发生异常时关闭原始InputStream
            try {
                result.close();
            } catch (IOException closeException) {
                // 记录或处理关闭时的异常，但不应阻止原始异常的抛出
                log.error("getInputStream result close error!");
            }
            throw e; // 重新抛出异常
        }
    }

    /**
     * 读取Excel第一个Sheet页中 循环数据列表的容量行数。
     *
     * @param inputStream Excel文件的输入流
     */
    @SneakyThrows
    public Integer readListCount(InputStream inputStream) {
        final int[] count = {0};
        // 自定义监听器处理复杂情况，包括合并单元格
        EasyExcel.read(inputStream, new AnalysisEventListener<Map<Integer, String>>() {
            int startRowIndex = 0;
            int endRowIndex = 0;

            /**
             * 读取表头内容
             */
            @Override
            public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
            }

            /**
             * 一行一行的读取excel内容
             */
            @Override
            public void invoke(Map<Integer, String> data, AnalysisContext context) {
                Integer curRowIndex = context.readRowHolder().getRowIndex();
                if (endRowIndex > startRowIndex) {
                    return;
                }
                if (startRowIndex == 0 && MapUtil.isNotEmpty(data)
                        && data.values().stream().anyMatch(d -> CharSequenceUtil.startWith(d, "{."))) {
                    startRowIndex = curRowIndex;
                }
                // 费用报销单
                if (MapUtil.isNotEmpty(data)
                        && data.values().stream().anyMatch(d -> CharSequenceUtil.startWith(d, "合计"))) {
                    endRowIndex = curRowIndex;
                    return;
                }
                // 其他单据
                if (MapUtil.isNotEmpty(data)
                        && data.values().stream().anyMatch(d -> CharSequenceUtil.startWith(d, "{。"))) {
                    endRowIndex = curRowIndex;
                    return;
                }
                // 出库单
                if (MapUtil.isNotEmpty(data)
                        && data.values().stream().anyMatch(d -> CharSequenceUtil.startWith(d, "备注:"))) {
                    endRowIndex = curRowIndex;
                }

            }

            /**
             * 读取完成操作
             */
            @Override
            public void doAfterAllAnalysed(AnalysisContext context) {
                if (startRowIndex != 0 && endRowIndex != 0) {
                    count[0] = endRowIndex - startRowIndex;
                } else if (startRowIndex != 0) {
                    count[0] = 100;
                }
            }
        }).excelType(ExcelTypeEnum.XLSX).sheet().doRead();

        return count[0];
    }

    /**
     * 调用业务数据源接口
     *
     * @param tmpDataList 数据源
     * @param bill        单据
     * @param orderId     订单id
     * @return 数据
     */
    public Map<String, Object> callBizService(List<SysPrintTemplateData> tmpDataList,
                                              SysRuleBill bill,
                                              Long orderId) {
        // 业务数据源
        List<SysPrintTemplateData> bizTmpDataList = tmpDataList.stream()
                .filter(d -> !Objects.equals(d.getBillId(), -1L)).toList();

        List<Long> templateDataIds = tmpDataList.stream().map(SysPrintTemplateData::getTemplateDataId).toList();
        Map<Long, List<SysPrintTemplateDataColumnVo>> dataColumnMap = getPrintDataColumnMap(templateDataIds);

        Map<String, Object> data = new HashMap<>();
        // 用于存储PrintModel的特殊配置（这些字段不在模板数据配置中，需要单独保存）
        Map<String, Object> printModelConfig = new HashMap<>();

        for (SysPrintTemplateData tmpData : bizTmpDataList) {
            //单据编号
            String dataCode = tmpData.getDataCode();
            //单据名称
            String dataName = tmpData.getDataName();
            List<SysPrintTemplateDataColumnVo> list = dataColumnMap.getOrDefault(tmpData.getTemplateDataId(), new ArrayList<>());

            // 创建一个总的Map来合并所有层级的结果
            Map<String, String> totalCodeMap = new HashMap<>();

            // 遍历顶级节点
            for (SysPrintTemplateDataColumnVo vo : list) {
                totalCodeMap.putAll(sysPrintTemplateDataService.buildCodeMap(vo, dataCode, dataName));
            }

            //key和value互换
            Map<String, String> invertedMap = new HashMap<>();
            for (Map.Entry<String, String> entry : totalCodeMap.entrySet()) {
                String enValue = entry.getValue();

                if (enValue.startsWith(tmpData.getDataCode() + "-")) {
                    enValue = enValue.replace(tmpData.getDataCode() + "-", "");
                }
                invertedMap.put(enValue, entry.getKey());
            }

            // 获取数据源接口
            IBizPrintService printService = printTemplateContext.getBizInterface(
                    bill.getBillCode(), tmpData.getDataCode());
            // 调用接口获取数据
            PrintModel printData = printService.getPrintData(orderId);

            // 保存PrintModel的特殊配置（在JSON转换前保存，避免丢失）
            if (printData != null) {
                printModelConfig.put("landscapeMode", printData.getLandscapeMode());
                printModelConfig.put("pdfContainsImagesFlag", printData.getPdfContainsImagesFlag());
                printModelConfig.put("lineNumMergeFlag", printData.getLineNumMergeFlag());
            }

            Object obj = handlerJsonData4Excel(invertedMap, printData);
            data.put(dataName, obj);
        }

        // 将PrintModel配置存入返回数据
        data.put("_printModelConfig", printModelConfig);
        return data;
    }

    /**
     * 调用通用数据源接口
     *
     * @param tmpDataList 数据源
     * @param param       打印数据源
     * @param bill
     * @return 数据
     */
    public Map<String, Object> callCommonService(List<SysPrintTemplateData> tmpDataList,
                                                 PrintModel param, SysRuleBill bill) {
        // 业务数据源
        List<SysPrintTemplateData> commonTmpDataList = tmpDataList.stream()
                .filter(d -> Objects.equals(d.getBillId(), -1L)).toList();
        List<Long> templateDataIds = commonTmpDataList.stream().map(SysPrintTemplateData::getTemplateDataId).toList();
        Map<Long, List<SysPrintTemplateDataColumnVo>> dataColumnMap = getPrintDataColumnMap(templateDataIds);
        Map<String, Object> data = new HashMap<>();
        for (SysPrintTemplateData tmpData : commonTmpDataList) {
            //单据编号
            String dataCode = tmpData.getDataCode();
            //单据名称
            String dataName = tmpData.getDataName();

            //查询打印数据源
            List<SysPrintTemplateDataColumnVo> list = dataColumnMap.getOrDefault(tmpData.getTemplateDataId(), new ArrayList<>());

            // 创建一个总的Map来合并所有层级的结果
            Map<String, String> totalCodeMap = new HashMap<>();

            // 遍历顶级节点
            for (SysPrintTemplateDataColumnVo vo : list) {
                totalCodeMap.putAll(sysPrintTemplateDataService.buildCodeMap(vo, dataCode, dataName));
            }

            //key和value互换
            Map<String, String> invertedMap = new HashMap<>();
            for (Map.Entry<String, String> entry : totalCodeMap.entrySet()) {
                String enValue = entry.getValue();

                if (enValue.startsWith(tmpData.getDataCode() + "-")) {
                    enValue = enValue.replace(tmpData.getDataCode() + "-", "");
                }
                invertedMap.put(enValue, entry.getKey());
            }

            if ("commonCompany".equals(tmpData.getDataCode())) {
                String billId = StrUtil.toString(bill.getId());
                String approvalSealControl = SystemConfigCache.getParam(SysParamKeyEnum.APPROVAL_SEAL_CONTROL.getParamKey());
                String previewSealControl = SystemConfigCache.getParam(SysParamKeyEnum.PREVIEW_SEAL_CONTROL.getParamKey());

                boolean needRemove = PrintTemplateUtil.checkNeedRemoveSeal(billId, approvalSealControl, previewSealControl, param.getOrderFlowStatus());

                if (needRemove) {
                    invertedMap.remove("contractualOfficialSealPath");
                    invertedMap.remove("officialSealPath");
                    invertedMap.remove("customSeal1Path");
                    invertedMap.remove("customSeal2Path");
                    invertedMap.remove("customSeal3Path");
                }
            }

            // 获取数据源接口
            ICommonPrintService printService = printTemplateContext.getCommonInterface(tmpData.getDataCode());
            // 调用接口获取数据
            Object printData = printService.getPrintData(param);

            data.put(tmpData.getDataName(), handlerJsonData4Excel(invertedMap, printData));
        }
        return data;
    }

    @NotNull
    private Map<Long, List<SysPrintTemplateDataColumnVo>> getPrintDataColumnMap(List<Long> templateDataIds) {
        SysPrintDataReq req = new SysPrintDataReq();
        req.setDataIds(templateDataIds);
        List<SysPrintTemplateDataColumnVo> dataColumnVos = sysPrintTemplateDataService.listTree4Print(req);
        return dataColumnVos.stream().collect(Collectors.groupingBy(SysPrintTemplateDataColumnVo::getDataId));
    }

    /**
     * 格式化数据
     *
     * @param codeMap   中英文对比映射map
     * @param printData 需要处理的数据
     * @return 格式化后的数据
     */
    private Object handlerJsonData4Excel(Map<String, String> codeMap, Object printData) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取系统小数位设置
        Map<String, SysParamSetting> settingMap =
                sysUserService.getByParamKeyList(List.of(SysParamKeyEnum.DECIMAL_DIGIT.getParamKey(),
                        SysParamKeyEnum.ZERO_SWITCH.getParamKey()), user);
        String jsonString = JhJsonUtils.dataProcessingJsonStr(printData, settingMap);
        return JhJsonUtils.replaceKeysInJson(jsonString, codeMap);
    }

    /**
     * -
     * 对富文本内容做处理
     *
     * @param htmlString html文本
     * @return 处理后返回的文本
     */
    private String processRichTextFromString(String htmlString) {
        // 将传入的字符串解析为Document对象
        Document document = Jsoup.parse(htmlString);
        // 继续使用原有逻辑处理Document对象
        document.outputSettings(new Document.OutputSettings().prettyPrint(false));
//        document.select(HTML_NEWLINE).append("\\n");
        document.select(HTML_PARAGRAPH_OPEN).append("\\n");
        String result = document.html().replaceAll("\\\\n", "\n");
        result = result.replace(HTML_BLANK, BLANK);
        return Jsoup.clean(result, StringUtils.EMPTY, Safelist.none(), new Document.OutputSettings().prettyPrint(false));
    }

    /**
     * 获取打印图片
     *
     * @param printService   服务类
     * @param fileImages     文件附件流集合
     * @param orderId        订单ID
     * @param attachmentType 附件类型
     */
    private boolean dealPrintImgData(IBizPrintService printService, List<BufferedImage> fileImages, Long orderId,
                                     Integer attachmentType) {
        AttachmentTypeEnum attachment = AttachmentTypeEnum.getAttachment(attachmentType);
        if (Objects.isNull(attachment)) {
            return false;
        }

        // 获取单据中的附件信息
        List<BizFileResp> sysFileList = printService.getAttachment(orderId, attachment);
        if (CollUtil.isEmpty(sysFileList)) {
            return false;
        }

        for (BizFileResp bizFileResp : sysFileList) {
            // 损坏文件 直接过滤掉
            if (StringUtils.equals(FileConstants.FILE_CORRUPTED, bizFileResp.getFileSize())) {
                continue;
            }

            // PDF 處理
            if (StringUtils.equals(FileConstants.SUFFIX_PDF, bizFileResp.getFileExt().toLowerCase())) {
                this.doCheckAndPrecessPdf(bizFileResp, bizFileResp.getFileId(), fileImages);
                continue;
            }

            // 图片处理
            List<String> imgSuffix = Lists.newArrayList(FileConstants.SUFFIX_JPEG, FileConstants.SUFFIX_JPG, FileConstants.SUFFIX_PNG);
            if (imgSuffix.contains(bizFileResp.getFileExt().toLowerCase())) {
                InputStream inputStream = InputStream.nullInputStream();
                try {
                    inputStream = FileDownloadUtils.downloadFile(bizFileResp);
                    // 使用ImageIO读取图片文件
                    BufferedImage bufferedImage = ImageIO.read(inputStream);
                    fileImages.add(bufferedImage);
                } catch (Exception e) {
                    // throw new ServiceException(e);
                    log.error("打印模板添加附件出错了：{}", e.getMessage());
                } finally {
                    if (inputStream != null) {
                        try {
                            inputStream.close();
                        } catch (IOException e) {
                            // throw new ServiceException(e);
                            log.error("打印模板关闭流文件出错了：{}", e.getMessage());
                        }
                    }
                }
            }
        }
        return CollUtil.isNotEmpty(fileImages);
    }

    public File getBatchPrintDataByExcel(SysRuleBill bill, SysPrintTemplate template, List<Long> orderIds) {
        try {
            //检查是否配置模板
            if (Objects.isNull(template) || Objects.isNull(template.getRelatedId())) {
                throw new ServiceException(BusinessCenterErrorCode.E39451);
            }

            //检查是否是xlsx类型的excel模板
            SysFileRelated fileRelated = fileRelatedSearchService.getFileRelatedById(template.getRelatedId());
            if (Objects.isNull(fileRelated) || StringUtils.isEmpty(fileRelated.getFileExt())) {
                throw new ServiceException(BusinessCenterErrorCode.E39452);
            }
            if (!StringUtils.equals("xlsx", fileRelated.getFileExt().toLowerCase())) {
                throw new ServiceException(BusinessCenterErrorCode.E39453);
            }

            List<SysPrintTemplateData> tmpDataList = sysPrintTemplateDataService.listDataById(
                    bill.getId());
            if (CollUtil.isEmpty(tmpDataList)) {
                throw new ServiceException(BusinessCenterErrorCode.E39454);
            }

            // 调用接口处理业务数据
            IBizPrintService printService = printTemplateContext.getBizInterface(
                    bill.getBillCode(), tmpDataList.get(NumberConstants.ZERO).getDataCode());
            // 调用接口处理业务数据
            List<BizExcelPrintCodeAccountVo> bizExcelPrintCodeAccountVos = printService.loadOrderCodeAndAccountIds(orderIds);
            // 获取关联附件信息
            SysPrintBillSetUpRespVo printBill = sysPrintBillSetUpService.getPrintBillSetUpByBillId(template.getBillId(), template.getTemplateId());
            //处理页面数据
            String excelName = concatStr(bill.getBillCode(), ".xlsx");
            // 制单人审批签名信息
            List<Map<String, String>> electronicSignaturePathList = new ArrayList<>();
            List<MultipartFile> fileDatas = this.handlerBaseData4ExcelBatch(fileRelated, bill, orderIds, printService,
                    bizExcelPrintCodeAccountVos, excelName, electronicSignaturePathList);
            if (CollUtil.isEmpty(fileDatas)) {
                throw new ServiceException(BusinessCenterErrorCode.E39460);
            }
            boolean hasAttachment = false;
            if (orderIds.size() <= NumberConstants.ONE) {
                // 附件以及产品关联附件处理
                SysPrintTemplateData templateData = tmpDataList.stream()
                        .filter(data -> !Objects.equals(data.getBillId(), NumberConstants.LONG_MINUS_ONE))
                        .findFirst().orElse(null);
                //Pdf附件地址
                List<BufferedImage> fileImages = Lists.newArrayList();
                if (Objects.nonNull(templateData)) {
                    hasAttachment = dealPrintImgData(printService, fileImages, orderIds.get(NumberConstants.ZERO), printBill.getAttachmentType());
                }
                if (CollUtil.isNotEmpty(fileImages)) {
                    FileItem item = getImagesFileItem(excelName, fileImages);
                    fileDatas.add(new CommonsMultipartFile(item));
                }
            }
            // 附件处理
            List<MultipartFile> fileContontList = Lists.newArrayList();
            Map<Long, BizAttachmentVo> fillAttachmentInformation = printService.getFillAttachmentInformation(orderIds);
            for (Map.Entry<Long, BizAttachmentVo> entry : fillAttachmentInformation.entrySet()) {
                FileItem fileItem = getContactFileItem(entry.getKey(), fillAttachmentInformation.get(entry.getKey()));
                CommonsMultipartFile multipartFile = new CommonsMultipartFile(fileItem);
                fileDatas.add(multipartFile);
                fileContontList.add(multipartFile);
            }
            List<File> files = new ArrayList<>(fileDatas.size());
            List<File> contentFiles = new ArrayList<>(fileContontList.size());
            //获得输出流转成输入流
            for (int i = 0; i < fileDatas.size(); i++) {
                String uniquePrefix = generateUniquePrefix();
                String uniqueExcelFile = PATH_TEMP + uniquePrefix + XLS_FILE + ".xlsx";
                File fileExcel = new File(uniqueExcelFile);
                MultipartFile file = fileDatas.get(i);
                try (InputStream stream = file.getInputStream()) {
                    try (OutputStream outputStream = new FileOutputStream(fileExcel)) {
                        byte[] buffer = new byte[1024];
                        int length;
                        while ((length = stream.read(buffer)) != -1) {
                            outputStream.write(buffer, 0, length);
                        }
                    }
                } catch (Exception e) {
                    log.error("excel文件读写失败", e);
                    throw new ServiceException(BusinessCenterErrorCode.E39502);
                }
                File newfile = new File(fileExcel.getAbsolutePath());
                if (fileContontList.contains(file)) {
                    contentFiles.add(newfile);
                } else {
                    files.add(newfile);
                }
            }
            // 审批签名已按单据写入 electronicSignaturePathList，避免批量打印串签名。
            Map<String, String> signatureMap = Maps.newHashMap();
            // 调用接口处理业务数据
            BizExcelPrintCodeAccountVo bizExcelPrintCodeAccountVo = null;
            if (orderIds.size() == 1) {
                bizExcelPrintCodeAccountVo = printService.loadOrderCodeAndAccountId(orderIds.get(0));
            }
            MergePdfParams params = new MergePdfParams()
                    .setFiles(files)
                    .setElectronicSignaturePathList(electronicSignaturePathList)
                    .setContentFiles(contentFiles)
                    .setNeedAttachment(orderIds.size() <= 1)
                    .setFileName(getFileName(bill, bizExcelPrintCodeAccountVo, FileExtEnum.PDF))
                    .setHasAttachment(hasAttachment)
                    .setBillId(template.getBillId())
                    .setSignatureMap(signatureMap);

            return dealMergePdf(params);
        } catch (ServiceException e) {
            log.error("excel打印失败", e);
            throw e;
        } catch (Exception e) {
            log.error("excel打印失败：{}！", e.getMessage(), e);
            throw new ServiceException(BusinessCenterErrorCode.E39502);
        }
    }

    private FileItem getImagesFileItem(String fileName, List<BufferedImage> fileImages) {
        FileItem item = new DiskFileItemFactory().createItem("file",
                MediaType.MULTIPART_FORM_DATA_VALUE,
                true,
                "IMG" + fileName);
        ExcelWriter writer;
        try {
            writer = EasyExcelFactory.write(item.getOutputStream())
                    .excelType(ExcelTypeEnum.XLSX)
                    .build();
        } catch (IOException e) {
            throw new ServiceException(e);
        }
        //处理列表数据，并填充
        //添加pdf,jpg,jpeg,png 等类型图片  //遍历附件 根据附件添加sheet页
        if (CollUtil.isNotEmpty(fileImages)) {
            int i = 0;
            for (BufferedImage bufferedImage : fileImages) {
                this.createImageSheet(writer, bufferedImage, "",
                        "", "附件" + i, i + 2, fileImages.size() + 1);
                i++;
            }
        }
        writer.finish();
        return item;
    }

    private FileItem getContactFileItem(Long orderId, BizAttachmentVo attachmentVo) {
        if (Objects.isNull(attachmentVo)) {
            return null;
        }
        FileItem item = new DiskFileItemFactory().createItem("file",
                MediaType.MULTIPART_FORM_DATA_VALUE,
                true,
                "contact" + orderId);
        ExcelWriter writer;
        try (InputStream inputStream = new DefaultResourceLoader()
                .getResource("classpath:print/" + attachmentVo.getFileName()).getInputStream()) {
            // 创建单元格样式
            WriteCellStyle headWriteCellStyle = new WriteCellStyle();
            headWriteCellStyle.setBottomBorderColor(IndexedColors.SKY_BLUE.getIndex());
            headWriteCellStyle.setLeftBorderColor(IndexedColors.SKY_BLUE.getIndex());
            headWriteCellStyle.setRightBorderColor(IndexedColors.SKY_BLUE.getIndex());
            headWriteCellStyle.setTopBorderColor(IndexedColors.SKY_BLUE.getIndex());
            headWriteCellStyle.setBorderBottom(BorderStyle.THIN);
            headWriteCellStyle.setBorderLeft(BorderStyle.THIN);
            headWriteCellStyle.setBorderRight(BorderStyle.THIN);
            headWriteCellStyle.setBorderTop(BorderStyle.THIN);

            // 创建水平样式策略
            HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, headWriteCellStyle);
            log.info("打印模板 内置模板填充 获取打印模板");
            writer = EasyExcelFactory.write(item.getOutputStream())
                    .excelType(ExcelTypeEnum.XLSX)
                    .registerWriteHandler(horizontalCellStyleStrategy)
                    .withTemplate(inputStream)
                    .build();
            log.info("打印模板 内置模板填充 获取成功");
        } catch (IOException e) {
            throw new ServiceException(e);
        }
        log.info("打印模板 内置模板填充 填充数据开始");
        //处理列表数据，并填充
        WriteSheet writeSheet = EasyExcel.writerSheet().build();
        // 如果有多个list 模板上必须有{前缀.} 这里的前缀就是 data1，然后多个list必须用 FillWrapper包裹
        // 获取系统小数位设置
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<String, SysParamSetting> settingMap =
                sysUserService.getByParamKeyList(List.of(SysParamKeyEnum.DECIMAL_DIGIT.getParamKey(),
                        SysParamKeyEnum.ZERO_SWITCH.getParamKey()), user);
        String dataStr = JhJsonUtils.dataProcessingJsonStr(attachmentVo.getObject(), settingMap);
        JSONObject obj = JSONObject.parseObject(dataStr);
        writer.fill(obj, writeSheet);
        for (Map.Entry<String, Object> entry : obj.entrySet()) {
            // 列表数据处理
            getListProperties(entry.getValue(), entry.getKey(), writer, writeSheet);
        }
        log.info("打印模板 内置模板填充 填充数据结束");
        writer.finish();
        return item;
    }

    private List<MultipartFile> handlerBaseData4ExcelBatch(SysFileRelated sysFileRelated,
                                                           SysRuleBill bill, List<Long> orderIds, IBizPrintService service, List<BizExcelPrintCodeAccountVo> vos,
                                                           String fileName, List<Map<String, String>> electronicSignaturePathList) throws IOException {
        InputStream stream = this.getInputStream(sysFileRelated);
        ByteArrayOutputStream bos = getBos(stream);
        // 解析打印模板绑定字段 - 以数据源分组  excel模板字段存放
        boolean isSplit = false;
        Map<String, List<String>> dataGroupMap = this.getBindGroupByData4Excel(new ByteArrayInputStream(bos.toByteArray()), null);
        if (dataGroupMap.containsKey("列表")) {
            isSplit = true;
        }
        // 解析打印模板绑定数据源
        List<String> tmpDataNameList = PrintTemplateUtil.getTemplateDataCode(dataGroupMap);
        if (CollUtil.isEmpty(tmpDataNameList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39457);
        }
        // 查询数据源
        List<SysPrintTemplateData> tmpDataList = sysPrintTemplateDataService.listDataByName(
                bill.getId(), tmpDataNameList);
        // excel数据存放
        if (CollUtil.isEmpty(tmpDataList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39457);
        }
        Map<Long, Map<String, String>> electronicSignaturePathMap = new HashMap<>(orderIds.size());
        orderIds.forEach(orderId -> electronicSignaturePathMap.put(orderId, Maps.newHashMap()));
        // 调用业务数据源
        List<Map<String, Object>> bizDataList = this.callBizService(tmpDataList, bill, orderIds);
        if (CollUtil.isEmpty(bizDataList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39458);
        }
        Map<Long, Long> accountMap = vos.stream()
                .collect(Collectors.toMap(BizExcelPrintCodeAccountVo::getOrderId, BizExcelPrintCodeAccountVo::getCollectionAccountId, (k1, k2) -> k1));
        // 将查询出的数据存放
        List<Map<String, Object>> rsList = new ArrayList<>(bizDataList);
        // 生成参数
        List<PrintModel> params = CollUtil.trans(bizDataList, bizData ->
                createCommonParam(bizData, accountMap.get(bizData.get(FORM_ID)))).stream().toList();
        // 调用通用数据源
        Map<Long, Map<String, Object>> commonData = new HashMap<>();
        params.forEach(param -> commonData.put(param.getFormId(), this.callCommonService(tmpDataList, param, bill)));
        rsList.forEach(bizData -> bizData.putAll(commonData.get(bizData.get(FORM_ID))));
        //订单编号
        List<String> orderCodeList = Lists.newArrayList();
        //产品编号
        List<String> productCodeList = Lists.newArrayList();
        //模板数据
        List<String> specialFields = service.specialFields();
        // 处理数据集合，以及模板写入数据
        List<MultipartFile> fileDatas = new ArrayList<>(orderIds.size());
        Map<Long, JSONObject> fillDataMap = new HashMap<>(orderIds.size());
        //处理数据集合，以及模板写入数据
        for (int i = 0; i < orderIds.size(); i++) {
            Map<String, Object> bizData = rsList.get(i);
            JSONObject fillData = new JSONObject();
            //模板列表数据
            for (Map.Entry<String, Object> stringObjectEntry : bizData.entrySet()) {
                //模板填充
                if (stringObjectEntry.getValue() instanceof JSONObject) {
                    String key = stringObjectEntry.getKey();
                    if (dataGroupMap.containsKey(key)) {
                        List<String> keys = dataGroupMap.get(key);
                        JSONObject obj = JSON.parseObject(stringObjectEntry.getValue().toString());
                        //提前特殊处理，放置新元素
                        service.specialProcessingFields(obj, "");
                        // 单据级特殊数据（如付款申请单的「关联订单集合-所有源单编号」）
                        service.specialDealProcessingFields(obj, orderIds.get(i));
                        service.specialPrintPreviewFields(obj);
                        for (String printKey : keys) {
                            if (specialFields.contains(printKey)) {
                                //特殊字段处理
                                String specialValue = service.specialProcessingFields(obj, printKey);
                                fillData.put(printKey, specialValue);
                            } else {
                                //正常字段处理
                                String data = JhJsonUtils.findValueByKey(obj, printKey);
                                if (StringUtils.isNotEmpty(data) && isHtmlRichText(data)) {
                                    data = this.processRichTextFromString(data);
                                    fillData.put(printKey, data);
                                } else {
                                    // 数字文本（不含账号等超长数字）转为数值类型填充，避免导出的Excel出现“数字为文本类型”的绿色角标
                                    fillData.put(printKey, JhJsonUtils.convertNumericString(data));
                                }
                            }
                        }
                        Long formId = (Long) obj.get(FORM_ID);
                        if (Objects.nonNull(formId)) {
                            fillDataMap.put(formId, fillData);
                        }
                    }
                    JSONObject obj = JSON.parseObject(stringObjectEntry.getValue().toString());
                    try {
                        // 调用业务数据源
                        IBizPrintService printService = printTemplateContext.getBizInterface(
                                bill.getBillCode(), tmpDataList.get(0).getDataCode());
                        // 调用接口处理业务数据
                        printService.dealPrintData(obj, orderCodeList, productCodeList);
                    } catch (Exception e) {
                        log.info("公共数据不需要做特殊处理");
                    }
                }
            }
        }
        Map<Long, List<JSONObject>> listDataMap = new HashMap<>(orderIds.size());
        // 列表数据组装与插行计数前应用单据级打印数据处理：仅差旅报销单需要（多段行程合成行），
        // 其他单据的 specialDealProcessingFields 在下方填充循环内按单调用
        if (Objects.equals(bill.getBillCode(), SysRuleBillCodeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getCode())) {
            for (int i = 0; i < rsList.size(); i++) {
                PrintRowExpandUtil.applySpecialDealProcessing(service, rsList.get(i), orderIds.get(i));
            }
        }
        dealPrintListDataHandler(dataGroupMap, rsList, listDataMap);
        // 按单统计模板首个列表分组的数据条数, 供填充前对模板预插行(防止明细覆盖表尾)
        Map<Long, Integer> expandSizeMap = new HashMap<>(orderIds.size());
        for (Map<String, Object> rsMap : rsList) {
            Long formId = (Long) rsMap.get(FORM_ID);
            if (Objects.nonNull(formId)) {
                expandSizeMap.put(formId, PrintRowExpandUtil.countFirstListGroupData(dataGroupMap, rsMap));
            }
        }
        if (!isSplit) {
            orderIds.forEach(orderId -> {
                JSONObject fillData = fillDataMap.get(orderId);
                if (fillData == null) {
                    return;
                }
                Map<String, String> orderSignatureMap = electronicSignaturePathMap.computeIfAbsent(orderId, key -> Maps.newHashMap());
                orderSignatureMap.putAll(service.getSignatureMap(Collections.singletonList(orderId)));
                handlerCreator(fillData, orderSignatureMap);
                List<JSONObject> listData = listDataMap.get(orderId);
                FileItem item = getFileItem(fileName, bos, orderId, fillData, listData, expandSizeMap.get(orderId));
                fileDatas.add(new CommonsMultipartFile(item));
                electronicSignaturePathList.add(orderSignatureMap);
            });
            return fileDatas;
        }
        //读取模板文档
        // 每单制单人签名与审批签名预处理(与上方 !isSplit 分支一致)
        orderIds.forEach(orderId -> {
            JSONObject fillData = fillDataMap.get(orderId);
            if (fillData == null) {
                return;
            }
            Map<String, String> orderSignatureMap = electronicSignaturePathMap.computeIfAbsent(orderId, key -> Maps.newHashMap());
            orderSignatureMap.putAll(service.getSignatureMap(Collections.singletonList(orderId)));
            handlerCreator(fillData, orderSignatureMap);
        });
        extracted(orderIds, fileName, bos, fillDataMap, listDataMap, fileDatas, electronicSignaturePathList,
                electronicSignaturePathMap, expandSizeMap);
        return fileDatas;
    }

    private void extracted(List<Long> ids, String file, ByteArrayOutputStream bos, Map<Long, JSONObject> map,
                           Map<Long, List<JSONObject>> listMap, List<MultipartFile> files,
                           List<Map<String, String>> electronicSignaturePathList,
                           Map<Long, Map<String, String>> electronicSignaturePathMap,
                           Map<Long, Integer> expandSizeMap) {
        Integer templateListCount = readListCount(new ByteArrayInputStream(bos.toByteArray()));
        if (templateListCount == 0) {
            throw new ServiceException(BusinessCenterErrorCode.E39461);
        }
        ids.forEach(orderId -> {
            JSONObject fillData = map.get(orderId);
            if (fillData == null) {
                return;
            }
            Map<String, String> orderSignatureMap = electronicSignaturePathMap.computeIfAbsent(orderId, key -> Maps.newHashMap());

            List<JSONObject> listData = listMap.get(orderId);
            Integer expandSize = Objects.isNull(expandSizeMap) ? null : expandSizeMap.get(orderId);
            if (listData.size() <= templateListCount) {
                FileItem item = getFileItem(file, bos, orderId, fillData, listData, expandSize);
                files.add(new CommonsMultipartFile(item));
                electronicSignaturePathList.add(orderSignatureMap);
                return;
            }
            List<List<JSONObject>> lists = PageUtil.splitList(listData, templateListCount);
            lists.forEach(list -> {
                FileItem item = getFileItem(file, bos, orderId, fillData, list, null);
                files.add(new CommonsMultipartFile(item));
                electronicSignaturePathList.add(orderSignatureMap);
            });
        });
    }

    @NotNull
    private FileItem getFileItem(String fileName,
                                 ByteArrayOutputStream bos,
                                 Long orderId,
                                 JSONObject fillData,
                                 List<JSONObject> listData,
                                 Integer expandSize) {
        FileItem item = new DiskFileItemFactory().createItem("file",
                MediaType.MULTIPART_FORM_DATA_VALUE,
                true,
                orderId + fileName);
        ExcelWriter writer;
        try {
            // 明细数据多于模板占位行时, 创建 writer 前对模板字节做插行预处理, 防止明细覆盖表尾(备注/合计/审批人等)
            byte[] templateBytes = bos.toByteArray();
            if (Objects.nonNull(expandSize) && expandSize > 1) {
                templateBytes = PrintRowExpandUtil.expandTemplateRows(templateBytes, expandSize);
            }
            writer = EasyExcelFactory.write(item.getOutputStream())
                    .excelType(ExcelTypeEnum.XLSX)
                    .withTemplate(new ByteArrayInputStream(templateBytes))
                    .registerWriteHandler(new MergeLineHandler())
                    .build();
        } catch (IOException e) {
            throw new ServiceException(e);
        }

        WriteSheet sheet = EasyExcelFactory.writerSheet(0)
                .registerWriteHandler(new JhExcelHandler(1, 1))
                .build();
        //文本填充
        writer.fill(fillData, sheet);
        if (CollUtil.isNotEmpty(listData)) {
            // 填充配置，开启组合填充换行
            FillConfig fillConfig = FillConfig.builder()
                    .forceNewRow(Boolean.FALSE)
                    .autoStyle(Boolean.TRUE)
                    .build();
            // 填充列表占位符
            writer.fill(new FillWrapper(listData), fillConfig, sheet);
        }


        log.info("打印模板处理的数据为：base:{},relate:{}", JSON.toJSONString(fillData), JSON.toJSONString(listData));
        writer.finish();
        return item;
    }

    private void dealPrintListDataHandler(Map<String, List<String>> dataGroupMap,
                                          List<Map<String, Object>> rsList,
                                          Map<Long, List<JSONObject>> listDataMap) {
        if (dataGroupMap.containsKey("列表")) {
            List<String> loopListKeys = dataGroupMap.get("列表");
            loopListKeys.remove("行号");
            //根据最后一个"-"分组，防止出现类表中有其他数据集合中的数据
            // 使用Java 8的Stream API进行处理
            Map<String, List<String>> groupedMap = loopListKeys.stream()
                    .map(item -> {
                        int lastDashIndex = item.lastIndexOf("-");
                        // 假设拆分后的第一部分作为key，key整体作为值添加到对应的列表中
                        return new AbstractMap.SimpleEntry<>(item.substring(0, lastDashIndex), item);
                    })
                    .collect(Collectors.groupingBy(
                            Map.Entry::getKey, // 使用Entry的Key进行分组
                            Collectors.mapping(Map.Entry::getValue, Collectors.toList()) // 收集每个Key对应的Value到List中
                    ));
            Map<Long, JSONObject> allDataMap = new HashMap<>(rsList.size());
            rsList.forEach(rsMap -> {
                JSONObject allData = new JSONObject();
                allData.putAll(rsMap);
                allDataMap.put((Long) rsMap.get(FORM_ID), allData);
            });
            allDataMap.forEach((formId, allData) -> {
                //主体数据填充暂存类
                JSONObject singleData = new JSONObject();

                //循环数据填充暂存类
                List<JSONObject> loopDataArray = new ArrayList<>();

                //在循环中获得数据key
                List<String> loopKeys = new ArrayList<>();

                for (Map.Entry<String, List<String>> entry : groupedMap.entrySet()) {
                    String key = entry.getKey();
                    Map<String, Object> map = JhJsonUtils.findByKey(allData, key);
                    if (Objects.isNull(map)) {
                        continue;
                    }
                    if (map.get(key) instanceof JSONObject) {
                        List<String> singleKeys = entry.getValue();
                        for (String singleKey : singleKeys) {
                            //实体key
                            singleData.put(key, JhJsonUtils.findValueByKey(allData, singleKey));
                        }
                    } else if ((map.get(key) instanceof JSONArray)) {
                        loopKeys.addAll(entry.getValue());
                        //循环key
                        // 将字符串转换成JSONArray对象
                        JSONArray jsonArray = JSONArray.parseArray(JSONObject.toJSONString(map.get(key)));
                        jsonArray = rebuildApproveListByTemplateSlots(jsonArray, entry.getValue());
                        // 将JSONArray转换成List<JSONObject>
                        if (CollUtil.isNotEmpty(jsonArray)) {
                            loopDataArray.addAll(jsonArray.toJavaList(JSONObject.class));
                        }
                    }
                }


                int i = 1;
                List<JSONObject> loopListDate = new ArrayList<>();
                for (JSONObject loopJSONData : loopDataArray) {
                    JSONObject loopData = new JSONObject();
                    boolean hasValue = false;
                    for (String key : loopKeys) {
                        //先从循环体中获得数据
                        String value = JhJsonUtils.findValueByKey(loopJSONData, key);
                        if (StringUtils.isEmpty(value)) {
                            //如果数据不在循环体中，从数据基本实体中获取
                            value = JhJsonUtils.findValueByKey(singleData, key);
                        }
                        if (StringUtils.isNotEmpty(value)) {
                            hasValue = true;
                        }
                        // 数字文本（不含账号等超长数字）转为数值类型填充，避免导出的Excel出现“数字为文本类型”的绿色角标
                        loopData.put(key, JhJsonUtils.convertNumericString(value));
                    }
                    // 全空行(如未产生审批记录时的空审批行)不参与填充, 防止列表填充越界覆盖表尾内容
                    if (!hasValue) {
                        continue;
                    }

                    loopData.put("行号", i);
                    loopData.put("占位", "");
                    loopListDate.add(loopData);
                    i++;
                }
                listDataMap.put(formId, loopListDate);
            });
        }
    }

    /**
     * 调用业务数据源接口
     *
     * @param tmpDataList 数据源
     * @param bill        单据
     * @param orderIds    订单id
     * @return 数据
     */
    public List<Map<String, Object>> callBizService(List<SysPrintTemplateData> tmpDataList,
                                                    SysRuleBill bill,
                                                    List<Long> orderIds) {
        // 业务数据源
        List<SysPrintTemplateData> bizTmpDataList = tmpDataList.stream()
                .filter(d -> !Objects.equals(d.getBillId(), -1L)).toList();

        List<Long> templateDataIds = tmpDataList.stream().map(SysPrintTemplateData::getTemplateDataId).toList();
        Map<Long, List<SysPrintTemplateDataColumnVo>> dataColumnMap = getPrintDataColumnMap(templateDataIds);
        List<Map<String, Object>> dataList = new ArrayList<>();
        for (SysPrintTemplateData tmpData : bizTmpDataList) {
            //单据编号
            String dataCode = tmpData.getDataCode();
            //单据名称
            String dataName = tmpData.getDataName();

            //查询打印数据源
            List<SysPrintTemplateDataColumnVo> list = dataColumnMap.getOrDefault(tmpData.getTemplateDataId(), new ArrayList<>());

            // 创建一个总的Map来合并所有层级的结果
            Map<String, String> totalCodeMap = new HashMap<>();

            // 遍历顶级节点
            for (SysPrintTemplateDataColumnVo vo : list) {
                totalCodeMap.putAll(sysPrintTemplateDataService.buildCodeMap(vo, dataCode, dataName));
            }

            //key和value互换
            Map<String, String> invertedMap = new HashMap<>();
            for (Map.Entry<String, String> entry : totalCodeMap.entrySet()) {
                String enValue = entry.getValue();

                if (enValue.startsWith(tmpData.getDataCode() + "-")) {
                    enValue = enValue.replace(tmpData.getDataCode() + "-", "");
                }
                invertedMap.put(enValue, entry.getKey());
            }

            // 获取数据源接口
            IBizPrintService printService = printTemplateContext.getBizInterface(
                    bill.getBillCode(), tmpData.getDataCode());
            // 调用接口获取数据
            List<PrintModel> printDatas = printService.getPrintDataList(orderIds);
            if (CollUtil.isEmpty(printDatas)) {
                throw new NullPointerException("数据有误,请刷新页面重试");
            }
            printDatas.forEach(printData -> {
                Map<String, Object> data = new HashMap<>();
                Object obj = handlerJsonData4Excel(invertedMap, printData);
                data.put(dataName, obj);
                data.put(FORM_ID, printData.getFormId());
                dataList.add(data);
            });
        }
        return dataList;
    }

    /**
     * 字符串拼接
     *
     * @param strings
     * @return
     */
    private String concatStr(String... strings) {
        return Arrays.stream(strings).filter(StringUtils::isNotBlank).collect(Collectors.joining(StringUtils.EMPTY));
    }

    /**
     * 制单人签名处理
     *
     * @param data 打印数据
     */
    private void handlerCreator(JSONObject data, Map<String, String> electronicSignaturePathMap) {
        // 制单人信息设置
        Map<String, Object> signatureMap = JhJsonUtils.findByKey(data, PrintSignatureConstants.ELECTRONIC_SIGNATURE_PATH_KEY);
        Object signature = Objects.nonNull(signatureMap) ?
                signatureMap.getOrDefault(PrintSignatureConstants.ELECTRONIC_SIGNATURE_PATH_KEY, null) : null;
        data.put(PrintSignatureConstants.ELECTRONIC_SIGNATURE_PATH_KEY, StringUtils.EMPTY);
        if (Objects.nonNull(signatureMap) && Objects.nonNull(signature) && StringUtils.isNotBlank((String) signature)) {
            Map<String, Object> creatorIdMap = JhJsonUtils.findByKey(data, PrintSignatureConstants.CREATOR_ID);
            if (Objects.nonNull(creatorIdMap)) {
                String creatorKey = PrintSignatureConstants.CREATOR_PREFIX.concat(String.valueOf(creatorIdMap.get(PrintSignatureConstants.CREATOR_ID)));
                data.put(PrintSignatureConstants.ELECTRONIC_SIGNATURE_PATH_KEY, creatorKey);
                electronicSignaturePathMap.put(creatorKey, (String) signature);
            }
        }

        if (CollUtil.isEmpty(electronicSignaturePathMap)) {
            electronicSignaturePathMap.put(StringUtils.EMPTY, StringUtils.EMPTY);
        }
    }

    /**
     * 获取文件名
     *
     * @param bill                       单据
     * @param bizExcelPrintCodeAccountVo 打印参数
     * @param fileExtEnum                文件扩展名
     * @return 文件名
     */
    private String getFileName(SysRuleBill bill, BizExcelPrintCodeAccountVo bizExcelPrintCodeAccountVo, FileExtEnum fileExtEnum) {
        // 自定义表单申请单按“表单类型_单据编号_打印时间戳”规范命名，名称优先取表单类型名（如“请假单”），取不到时回退单据大类名
        if (CharSequenceUtil.equals(SysRuleBillCodeEnum.CUSTOM_FORM_APPLY.getCode(), bill.getBillCode())) {
            String orderName = Objects.nonNull(bizExcelPrintCodeAccountVo) && CharSequenceUtil.isNotBlank(bizExcelPrintCodeAccountVo.getOrderName())
                    ? bizExcelPrintCodeAccountVo.getOrderName() : bill.getBillName();
            String timestamp = DateUtil.format(new Date(), DatePattern.PURE_DATETIME_PATTERN);
            if (Objects.isNull(bizExcelPrintCodeAccountVo) || CharSequenceUtil.isBlank(bizExcelPrintCodeAccountVo.getOrderCode())) {
                return orderName.concat(StrPool.UNDERLINE).concat(timestamp).concat(StrPool.DOT).concat(fileExtEnum.getDescription());
            }
            return orderName.concat(StrPool.UNDERLINE).concat(bizExcelPrintCodeAccountVo.getOrderCode())
                    .concat(StrPool.UNDERLINE).concat(timestamp).concat(StrPool.DOT).concat(fileExtEnum.getDescription());
        }
        if (Objects.isNull(bizExcelPrintCodeAccountVo) || CharSequenceUtil.isBlank(bizExcelPrintCodeAccountVo.getOrderCode())) {
            return bill.getBillName().concat(StrPool.DOT).concat(fileExtEnum.getDescription());
        }
        return bill.getBillName().concat(StrPool.DASHED).concat(bizExcelPrintCodeAccountVo.getOrderCode())
                .concat(StrPool.DOT).concat(fileExtEnum.getDescription());
    }

    private void setFile(String fileTmpName) {
        File file = new File(fileTmpName);
        if (!file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
            file.setExecutable(true);
            file.setReadable(true);
            file.setWritable(true);
        }
    }
}
