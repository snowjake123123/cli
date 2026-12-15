package com.huake.erp.business.service.print;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.filter.ContextValueFilter;
import com.deepoove.poi.XWPFTemplate;
import com.deepoove.poi.config.Configure;
import com.deepoove.poi.config.ConfigureBuilder;
import com.deepoove.poi.data.PictureRenderData;
import com.deepoove.poi.data.PictureType;
import com.deepoove.poi.data.Pictures;
import com.deepoove.poi.policy.HackLoopTableRenderPolicy;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.print.enity.ImageInfo;
import com.huake.erp.business.print.enity.InputStreamCache;
import com.huake.erp.business.util.PrintTemplateContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.FileUrlHandleUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.file.util.FileUploadUtils;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.entity.SysPrintTemplate;
import com.huake.erp.model.system.entity.SysPrintTemplateData;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysPrintTemplateDataService;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.ICommonPrintService;
import com.huake.erp.user.util.PrintTemplateUtil;
import io.netty.util.CharsetUtil;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.fileupload.FileItem;
import org.apache.commons.fileupload.disk.DiskFileItemFactory;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFPicture;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.commons.CommonsMultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLConnection;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * word文档打印模板
 *
 * @author heyangyang
 * @since 2024-03-07
 */
@Service
@Slf4j
public class BizWordPrintService {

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

    // 公司ID
    private static final String PRINT_ORG_ID_KEY = "printOrgId";
    // 用户ID
    private static final String PRINT_USER_ID_KEY = "printUserId";
    // 客户ID
    private static final String PRINT_CUSTOMER_ID_KEY = "printCustomerId";
    // 联系人ID
    private static final String PRINT_CUSTOMER_CONTACT_ID_KEY = "printCustomerContactId";

    private static final String FIELD_PATTERN = "\\{\\{@?([^}]*)}}";

    private static final String IMG_PATTERN = "\\{\\{@[^}]*}}";

    private static final String FIELD_SOURCE_PATTERN = "\\{\\{@?(.*)}}";

    private static final String PICTURE_IMG_PATTERN = "\\{\\{[^}](.*)}}";

    private static final String IMG_FIELD_PATTERN = "\\{\\{@?([^_]*)_?.*}}";

    /**
     * 打印数据获取
     *
     * @param template 打印模板
     * @param orderId  业务订单ID
     * @return HashMap
     */
    public String getPrintData(SysPrintTemplate template, Long orderId) {
        try {
            XWPFTemplate xwpfTemplate = handlerBaseData(template, orderId);
            String fileName = IdUtil.fastUUID().replaceAll(StrPool.DASHED, StringUtils.EMPTY) + ".doc";
            FileItem item = new DiskFileItemFactory().createItem("file",
                    MediaType.MULTIPART_FORM_DATA_VALUE,
                    true,
                    fileName);
            xwpfTemplate.writeAndClose(item.getOutputStream());
            MultipartFile[] fileDatas = new MultipartFile[]{new CommonsMultipartFile(item)};
            List<SysFile> reqFiles = new ArrayList<>();
            for (MultipartFile file : fileDatas) {
                SysFile sysFile = new SysFile();
                try (InputStream inputStream = file.getInputStream()) {
                    sysFile.setMd5Code(DigestUtil.md5Hex(inputStream));
                    sysFile.setFileRealName(file.getName());
                    reqFiles.add(sysFile);
                } catch (Exception e) {
                    log.error("文件计算MD5值失败！sysFile = {}", file);
                }
            }
            List<SysFileVo> uploadedFile = sysFileService.dealSysFilesByMd5Code(reqFiles);
            if (!uploadedFile.isEmpty()) {
                return uploadedFile.get(0).getFilePath();
            }
            List<SysFile> sysFiles = BeanUtil.copyToList(uploadedFile, SysFile.class);
            List<SysFile> files = FileUploadUtils.upload(fileDatas, FileObjTypeEnum.PRINT_TEMPLATE.getObjType(), sysFiles, template.getTenantId(), template.getOrgId());
            log.info(JSON.toJSONString(JSON.toJSONString(files)));
            if (CollUtil.isNotEmpty(files)) {
                return files.get(0).getFilePath();
            }
            throw new ServiceException(BusinessCenterErrorCode.E39462);
        } catch (ServiceException e) {
            e.printStackTrace();
            throw e;
        } catch (Exception e) {
            throw new ServiceException(e);
        }
    }

    /**
     * 模板下载
     *
     * @param response 相应数据
     * @param template 模板数据
     * @param orderId  订单数据
     */
    public void download(HttpServletResponse response, SysPrintTemplate template, Long orderId) {
        try {
            XWPFTemplate xwpfTemplate = handlerBaseData(template, orderId);

            response.setContentType("application/octet-stream");
            String downloadFilename = URLEncoder.encode(template.getTemplateName(), CharsetUtil.UTF_8);
            response.setHeader("Content-disposition", "attachment;filename=" + downloadFilename);
            OutputStream out = response.getOutputStream();
            BufferedOutputStream bos = new BufferedOutputStream(out);
            xwpfTemplate.write(bos);
            bos.flush();
            out.flush();
        } catch (IOException e) {
            throw new ServiceException(e);
        }
    }

    /**
     * 公共数据处理
     *
     * @return
     */
    private XWPFTemplate handlerBaseData(SysPrintTemplate template, Long orderId) throws IOException {
        // 查询系统单据
        SysRuleBill bill = sysRuleBillService.getById(template.getBillId());
        SysFileRelated fileRelated = fileRelatedSearchService.getFileRelatedById(template.getRelatedId());
        if (Objects.isNull(fileRelated)) {
            throw new ServiceException(BusinessCenterErrorCode.E39457);
        }

        InputStreamCache streamCache = getInputStream(FileUrlHandleUtil.handlerUrl(fileRelated.getFilePath()));

        // 解析打印模板绑定字段 - 以数据源分组
        Map<String, List<String>> dataGroupMap = getBindGroupByData(streamCache);

        // 解析打印模板绑定数据源
        List<String> tmpDataCodeList = PrintTemplateUtil.getTemplateDataCode(dataGroupMap);
        if (CollUtil.isEmpty(tmpDataCodeList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39457);
        }

        // 查询数据源
        List<SysPrintTemplateData> tmpDataList = sysPrintTemplateDataService.listData(
                bill.getId(), tmpDataCodeList);
        Map<String, Object> rsMap = new HashMap<>();
        if (CollUtil.isEmpty(tmpDataList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39457);
        }

        String sourceContext = readByExtractor(streamCache.getInputStream());
        // 单独设置图片信息
        List<ImageInfo> imageSizeInfoList = getImages(sourceContext);

        // 图片引用数据处理
        imageSizeInfoList.addAll(getPictureImage(streamCache.getInputStream()));

        // 调用业务数据源
        Map<String, Object> bizData = callBizService(tmpDataList, bill, orderId, imageSizeInfoList);
        if (CollUtil.isEmpty(bizData)) {
            throw new ServiceException(BusinessCenterErrorCode.E39458);
        }
        rsMap.putAll(bizData);
        // 生成参数
        PrintModel param = createCommonParam(bizData);
        // 调用通用数据源
        Map<String, Object> commonData = callCommonService(tmpDataList, param, imageSizeInfoList);
        rsMap.putAll(commonData);

        // list 数据处理
        List<String> listProperties = Lists.newArrayList();
        for (Map.Entry<String, Object> stringObjectEntry : rsMap.entrySet()) {
            getListProperties(stringObjectEntry.getValue(), stringObjectEntry.getKey(), listProperties);
        }

        ConfigureBuilder builder = Configure.builder();
        HackLoopTableRenderPolicy policy = new HackLoopTableRenderPolicy();
        for (String property : listProperties) {
            builder.bind(property, policy);
        }
        Configure configure = builder.build();
        log.info("打印模板处理的数据为：{}", JSON.toJSONString(rsMap));
        XWPFTemplate xwpfTemplate = XWPFTemplate.compile(streamCache.getInputStream(), configure).render(rsMap);
        streamCache.destroyCache();
        return xwpfTemplate;
    }


    /**
     * 获取list数据集合
     *
     * @param bus            需要处理的对象信息
     * @param prefix         前缀信息
     * @param listProperties list集合
     */
    private void getListProperties(Object bus, String prefix, List<String> listProperties) {
        String jsonString = JSONObject.toJSONString(bus);

        if (JSON.isValidArray(jsonString)) {
            // 添加到list集合中
            listProperties.add(prefix);
            // 处理列表数据
            JSONArray array = (JSONArray) bus;
            handlerTabulation(array);
            if (array.size() > 0) {
                getListProperties(array.get(0), prefix, listProperties);
            }
        }

        if (JSON.isValidObject(jsonString) && !(bus instanceof PictureRenderData)) {
            JSONObject parse = (JSONObject) bus;
            for (Map.Entry<String, Object> entry : parse.entrySet()) {
                String newPrefix = getPrefix(prefix, entry.getKey());
                getListProperties(entry.getValue(), newPrefix, listProperties);
            }
        }
    }

    /**
     * 解析使用到的字段信息
     *
     * @param streamCache 流信息
     * @return 字段信息
     */
    private Map<String, List<String>> getBindGroupByData(InputStreamCache streamCache) throws IOException {
        Map<String, List<String>> result = Maps.newHashMap();
        // 普通文字内容
        String sourceContext = readByExtractor(streamCache.getInputStream());
        Pattern compile = Pattern.compile(FIELD_PATTERN);
        Matcher matcher = compile.matcher(sourceContext);
        List<String> fileds = Lists.newArrayList();
        while (matcher.find()) {
            String key = matcher.group(1);
            if (CharSequenceUtil.isNotBlank(key)) {
                fileds.add(key);
            }
        }

        // 图片内容
        List<ImageInfo> pictureImage = getPictureImage(streamCache.getInputStream());
        for (ImageInfo imageInfo : pictureImage) {
            fileds.add(imageInfo.getFiled());
        }

        for (String field : fileds) {
            String[] split = field.split("\\.");
            if (split.length <= 1) {
                continue;
            }
            List<String> fieldList = result.get(split[0]);
            if (Objects.isNull(fieldList)) {
                fieldList = Lists.newArrayList();
            }
            fieldList.add(field);
            result.put(split[0], fieldList);
        }
        return result;
    }

    /**
     * 获取输入流
     *
     * @param templateUrl 模板地址
     * @return 缓存的流数据
     * @throws IOException io异常
     */
    private InputStreamCache getInputStream(String templateUrl) throws IOException {
        if (StringUtils.isEmpty(templateUrl)) {
            return null;

        }
        java.net.URL url = new java.net.URL(templateUrl);
        URLConnection con = url.openConnection();
        InputStreamCache result;
        try (InputStream inputStream = con.getInputStream()) {
            result = new InputStreamCache(inputStream);
        } catch (FileNotFoundException e) {
            throw new ServiceException(BusinessCenterErrorCode.E39459);
        }
        return result;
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
     * 获取图片大小信息
     *
     * @param content 文档内容
     * @return 图片信息
     */
    public List<ImageInfo> getImages(String content) {
        List<ImageInfo> result = Lists.newArrayList();
        Pattern pattern = Pattern.compile(IMG_PATTERN);
        Matcher matcher = pattern.matcher(content);
        while (matcher.find()) {
            ImageInfo imageInfo = new ImageInfo();
            imageInfo.setSource(matcher.group());
            imageInfo.setImageField(getImageField(imageInfo.getSource()));
            imageInfo.setFiled(getField(imageInfo.getSource()));
            result.add(imageInfo);
        }
        return result;
    }

    /**
     * 获取图片字段
     *
     * @param source 图片数据
     * @return 图片字段
     */
    private String getImageField(String source) {
        Pattern pattern = Pattern.compile(IMG_FIELD_PATTERN);
        Matcher matcher = pattern.matcher(source);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    /**
     * 获取图片需要处理的地址
     *
     * @param source 图片信息
     * @return 图片字段
     */
    private String getField(String source) {
        Pattern pattern = Pattern.compile(FIELD_SOURCE_PATTERN);
        Matcher matcher = pattern.matcher(source);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    /**
     * 获取引用图片信息
     *
     * @param inputStream 缓存流信息
     * @return 图片信息
     */
    private List<ImageInfo> getPictureImage(InputStream inputStream) throws IOException {
        XWPFDocument doc = new XWPFDocument(inputStream);
        List<ImageInfo> result = Lists.newArrayList();
        Pattern pattern = Pattern.compile(PICTURE_IMG_PATTERN);
        docImages(doc, pattern, result);

        tablesImages(doc, pattern, result);
        return result;
    }

    private void docImages(XWPFDocument doc, Pattern pattern, List<ImageInfo> result) {
        paragraphsImages(doc.getParagraphs(), pattern, result);
    }

    private void tablesImages(XWPFDocument doc, Pattern pattern, List<ImageInfo> result) {
        List<XWPFTable> xwpfTables = doc.getTables();
        for (XWPFTable xwpfTable : xwpfTables) {
            List<XWPFTableRow> xwpfTableRows = xwpfTable.getRows();
            for (XWPFTableRow xwpfTableRow : xwpfTableRows) {
                List<XWPFTableCell> xwpfTableCells = xwpfTableRow.getTableCells();
                for (XWPFTableCell xwpfTableCell : xwpfTableCells) {
                    paragraphsImages(xwpfTableCell.getParagraphs(), pattern, result);
                }
            }
        }
    }

    private void paragraphsImages(List<XWPFParagraph> xwpfTableCell, Pattern pattern, List<ImageInfo> result) {
        for (XWPFParagraph paragraph : xwpfTableCell) {
            for (XWPFRun run : paragraph.getRuns()) {
                for (XWPFPicture embeddedPicture : run.getEmbeddedPictures()) {
                    Matcher matcher = pattern.matcher(embeddedPicture.getDescription());
                    while (matcher.find()) {
                        String source = matcher.group();
                        ImageInfo imageInfo = new ImageInfo();
                        imageInfo.setSource(source);
                        imageInfo.setImageField(getImageField(imageInfo.getSource()));
                        imageInfo.setFiled(getField(imageInfo.getSource()));
                        result.add(imageInfo);
                    }
                }
            }
        }
    }


    /**
     * 读取word文档内容
     *
     * @param is 内容流数据
     * @return 返回word数据
     */
    public String readByExtractor(InputStream is) {
        XWPFDocument doc = null;
        try {
            doc = new XWPFDocument(is);
        } catch (IOException e) {
            log.error(e.getMessage(), e);
        }
        XWPFWordExtractor extractor = new XWPFWordExtractor(doc);
        return extractor.getText();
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
                                              Long orderId,
                                              List<ImageInfo> imageInfoList) {
        // 业务数据源
        List<SysPrintTemplateData> bizTmpDataList = tmpDataList.stream()
                .filter(d -> !Objects.equals(d.getBillId(), -1L)).toList();
        Map<String, Object> data = new HashMap<>();
        for (SysPrintTemplateData tmpData : bizTmpDataList) {
            // 获取数据源接口
            IBizPrintService printService = printTemplateContext.getBizInterface(
                    bill.getBillCode(), tmpData.getDataCode());
            // 调用接口获取数据
            PrintModel printData = printService.getPrintData(orderId);

            data.put(tmpData.getDataCode(), handlerJsonData(printData, tmpData.getDataCode(), imageInfoList));
        }
        return data;
    }

    /**
     * 调用通用数据源接口
     *
     * @param tmpDataList   数据源
     * @param imageInfoList 图片信息
     * @return 数据
     */
    public Map<String, Object> callCommonService(List<SysPrintTemplateData> tmpDataList,
                                                 PrintModel param, List<ImageInfo> imageInfoList) {
        // 业务数据源
        List<SysPrintTemplateData> commonTmpDataList = tmpDataList.stream()
                .filter(d -> Objects.equals(d.getBillId(), -1L)).toList();
        Map<String, Object> data = new HashMap<>();
        for (SysPrintTemplateData tmpData : commonTmpDataList) {
            // 获取数据源接口
            ICommonPrintService printService = printTemplateContext.getCommonInterface(tmpData.getDataCode());
            // 调用接口获取数据
            Object printData = printService.getPrintData(param);

            data.put(tmpData.getDataCode(), handlerJsonData(printData, tmpData.getDataCode(), imageInfoList));
        }
        return data;
    }

    /**
     * 格式化数据
     *
     * @param printData     需要处理的数据
     * @param dataCode      前缀
     * @param imageInfoList 图片信息
     * @return 格式化后的数据
     */
    private Object handlerJsonData(Object printData, String dataCode, List<ImageInfo> imageInfoList) {
        String jsonString = JSON.toJSONString(printData, (ContextValueFilter) (context, object, name, value) -> {
            if (value instanceof BigDecimal bigDecimal) {
                return NumberUtil.round(bigDecimal, NumberConstants.TWO, RoundingMode.UP);
            }
            return value;
        });
        JSONObject json = JSONObject.parse(jsonString);
        // 图片处理
        handlerImageData(json, dataCode, imageInfoList);
        return json;
    }

    /**
     * 处理图片信息
     *
     * @param printData  数据信息
     * @param prefix     前缀
     * @param imageInfos 图片信息
     */
    @SneakyThrows
    private void handlerImageData(JSONObject printData, String prefix, List<ImageInfo> imageInfos) {
        if (CollUtil.isEmpty(imageInfos)) {
            return;
        }
        String jsonString = JSONObject.toJSONString(printData);

        if (JSON.isValidArray(jsonString)) {
            JSONArray array = JSONArray.parseArray(jsonString);
            handlerImageData((JSONObject) array.get(0), prefix, imageInfos);
        }

        if (JSON.isValidObject(jsonString)) {
            JSONObject parse = JSONObject.parse(jsonString);
            for (Map.Entry<String, Object> entry : parse.entrySet()) {
                String newPrefix = getPrefix(prefix, entry.getKey());

                for (ImageInfo imageInfo : imageInfos) {
                    if (!StringUtils.equals(imageInfo.getImageField(), newPrefix)) {
                        continue;
                    }
                    imageInfo.setImagePath((String) entry.getValue());
                    printData.put(entry.getKey(), null);
                    if (!StringUtils.equals(imageInfo.getFiled(), imageInfo.getImageField())) {
                        String newFiled = imageInfo.getFiled().substring(imageInfo.getFiled().lastIndexOf(".") + 1);
                        String[] split = newFiled.split("_");
                        if (split.length != 3) {
                            continue;
                        }
                        printData.put(newFiled, Pictures.ofUrl(imageInfo.getImagePath(), PictureType.PNG)
                                .size(Integer.parseInt(split[1]), Integer.parseInt(split[2]))
                                .create());
                    } else {
                        InputStreamCache imageInputStream;
                        try {
                            imageInputStream = this.getInputStream(imageInfo.getImagePath());
                            if (imageInputStream != null) {
                                printData.put(entry.getKey(), Pictures.ofStream(imageInputStream.getInputStream(), PictureType.PNG).create());
                            }
                        } catch (ServiceException e) {
                            printData.remove(entry.getKey());
                        }
                    }
                }
                if (entry.getValue() instanceof JSONObject) {
                    handlerImageData((JSONObject) entry.getValue(), newPrefix, imageInfos);
                }
            }
        }
    }

    /**
     * 列表数据处理 增加行号
     *
     * @param array 数据
     */
    private JSONArray handlerTabulation(JSONArray array) {
        for (int i = 0; i < array.size(); i++) {
            String jsonString = array.getString(i);
            if (JSON.isValidObject(jsonString)) {
                JSONObject jsonObject = array.getJSONObject(i);
                jsonObject.put("lineNumber", i + 1);
                array.set(i, jsonObject);
            }
        }
        return array;
    }

    /**
     * 生成通用数据接口参数
     *
     * @param bizData 业务数据
     * @return 通用数据参数
     */
    private static PrintModel createCommonParam(Map<String, Object> bizData) {
        PrintModel param = new PrintModel();
        SecurityUserInfo user = SecurityUtil.getUser();
        param.setPrintOrgId(NumberUtil.parseLong(
                (String) bizData.get(PRINT_ORG_ID_KEY),
                user.getOrgId()));
        param.setPrintUserId(NumberUtil.parseLong(
                (String) bizData.get(PRINT_USER_ID_KEY),
                user.getUserId()));
        param.setPrintCustomerId(NumberUtil.parseLong(
                (String) bizData.get(PRINT_CUSTOMER_ID_KEY),
                -1L));
        param.setPrintCustomerContactId(NumberUtil.parseLong(
                (String) bizData.get(PRINT_CUSTOMER_CONTACT_ID_KEY),
                -1L));
        return param;
    }
}
