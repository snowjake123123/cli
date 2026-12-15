package com.huake.erp.common.tools.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelReader;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.enums.CellExtraTypeEnum;
import com.alibaba.excel.metadata.CellExtra;
import com.alibaba.excel.read.builder.ExcelReaderBuilder;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.system.vo.req.ExcelImportErrorVo;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Excel导入工具类
 *
 * @author wangkai
 * @since 2023-03-20
 */
@Slf4j
public final class ExcelImportUtil {

    private ExcelImportUtil() {
    }

    /**
     * 读取Excel文件返回数据集合，不包含表头，默认读取第一个sheet数据
     *
     * @param file      文件
     * @param importVo  导入参数
     * @param validUtil 校验工具
     * @param response  响应对象
     * @param <T>       泛型
     * @return 数据集合
     */
    public static <T> List<T> read(MultipartFile file,
                                   ExcelImportVo importVo,
                                   ExcelImportValidUtil<T> validUtil,
                                   HttpServletResponse response) {
        try {
            importVo.setFileName(file.getOriginalFilename());
            importVo.setFileType(importVo.getFileName().substring(importVo.getFileName().lastIndexOf(".")));
            if (!ExcelTypeEnum.XLS.getValue().equalsIgnoreCase(importVo.getFileType())
                    && !ExcelTypeEnum.XLSX.getValue().equalsIgnoreCase(importVo.getFileType())) {
                throw new ServiceException(CommonErrorCode.IMPORT_SUFFIX_ERROR);
            }
            return read(file.getInputStream(), importVo, validUtil, response);
        } catch (IOException e) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 读取Excel文件返回数据集合，不包含表头，读取第x个sheet数据，不设置sheet就读取全部
     *
     * @param inputStream 文件流
     * @param importVo    导入参数
     * @param validUtil   校验工具
     * @param response    响应对象
     * @param <T>         泛型
     * @return 数据集合
     */
    public static <T> List<T> read(InputStream inputStream,
                                   ExcelImportVo importVo,
                                   ExcelImportValidUtil<T> validUtil,
                                   HttpServletResponse response) {
        try {
            if (ObjectUtil.isNull(inputStream)
                    || inputStream.available() == 0
                    || ObjectUtil.isNull(importVo.getClazz())
                    || CharSequenceUtil.isBlank(importVo.getFileName())) {
                throw new ServiceException(CommonErrorCode.IMPORT_READ_ERROR);
            }
        } catch (Exception e) {
            throw new ServiceException(CommonErrorCode.IMPORT_READ_ERROR);
        }
        List<ByteArrayInputStream> inputList = cloneStream(inputStream);

        ExcelListener<T> listener = new ExcelListener<>(importVo.getHeadRowIndex(),
                importVo.getDataRowIndex(), validUtil, importVo.getClazz());
        ExcelReaderBuilder read = EasyExcelFactory.read(inputList.get(0), importVo.getClazz(), listener)
                .autoCloseStream(true);
        if (ObjectUtil.isNotNull(importVo.getSheetNo())) {
            ExcelTypeEnum excelTypeEnum = null;
            if (Objects.equals(ExcelTypeEnum.XLS.getValue(), importVo.getFileType())) {
                excelTypeEnum = ExcelTypeEnum.XLS;
            } else if (Objects.equals(ExcelTypeEnum.XLSX.getValue(), importVo.getFileType())) {
                excelTypeEnum = ExcelTypeEnum.XLSX;
            }
            if (Objects.isNull(excelTypeEnum)) {
                throw new ServiceException(CommonErrorCode.IMPORT_SUFFIX_ERROR);
            }
            read.excelType(excelTypeEnum).sheet(importVo.getSheetNo()).headRowNumber(importVo.getHeadRowIndex()).doRead();
        } else {
            try (ExcelReader excelReader = read.headRowNumber(importVo.getHeadRowIndex()).build()) {
                excelReader.readAll();
                excelReader.finish();
            } catch (Exception e) {
                throw new ServiceException(CommonErrorCode.IMPORT_READ_ERROR);
            }
        }
        if (!listener.isValidResult()) {
            //校验不通过
            ExcelImportErrorVo errorVo = new ExcelImportErrorVo();

            String fullFileName = URLEncoder.encode(importVo.getFileName(), StandardCharsets.UTF_8);
            while (fullFileName.contains("\\+")) {
                fullFileName = fullFileName.replace("\\+", "%20");
            }
            fullFileName = fullFileName.replace(ExcelTypeEnum.XLSX.getValue(), "")
                    + "_校验失败信息_("
                    + DateUtil.format(new Date(), DatePattern.PURE_DATETIME_FORMATTER)
                    + ")";
            errorVo.setFileName(fullFileName);
            errorVo.setSheetNo(importVo.getSheetNo());
            errorVo.setInputStream(inputList.get(1));
            errorVo.setDataRowIndex(importVo.getDataRowIndex());
            errorVo.setHeadRowIndex(importVo.getHeadRowIndex());
            errorVo.setColIndex(listener.getColCount());
            errorVo.setCommentList(listener.getCommentList());
            ExcelExportUtil.exportComment(errorVo, response);
            return null;
        }
        return listener.getDataList();
    }

    /**
     * 复制文件流
     *
     * @param input 文件流
     * @return 复制后的结果
     */
    private static List<ByteArrayInputStream> cloneStream(InputStream input) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (input) {
            input.transferTo(baos);
            List<ByteArrayInputStream> list = new ArrayList<>();
            list.add(new ByteArrayInputStream(baos.toByteArray()));
            list.add(new ByteArrayInputStream(baos.toByteArray()));
            return list;
        } catch (IOException e) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 存在合并单元格的表格数据读取
     * 读取Excel文件返回数据集合，不包含表头，默认读取第一个sheet数据
     *
     * @param file     文件
     * @param importVo 导入参数
     * @param <T>      泛型
     * @return 数据集合
     */
    public static <T> List<T> read(MultipartFile file,
                                   ExcelImportVo importVo) {
        try {
            importVo.setFileName(file.getOriginalFilename());
            return read(file.getInputStream(), importVo);
        } catch (IOException e) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 存在合并单元格的表格数据读取
     * 读取Excel文件返回数据集合，不包含表头，读取第x个sheet数据，不设置sheet就读取全部
     *
     * @param inputStream 文件流
     * @param importVo    导入参数
     * @param <T>         泛型
     * @return 数据集合
     */
    public static <T> List<T> read(InputStream inputStream,
                                   ExcelImportVo importVo) {
        return read(inputStream, importVo, null);
    }

    /**
     * 一次读取合并单元格数据并执行可选监听器，避免为表头校验再次扫描文件。
     *
     * @param inputStream 文件流
     * @param importVo 导入参数
     * @param extraListener 可选的额外监听器，不替换原合并单元格处理
     * @param <T> 来源行类型
     * @return 填充合并单元格后的数据集合
     */
    public static <T> List<T> read(InputStream inputStream, ExcelImportVo importVo, ReadListener<?> extraListener) {
        if (ObjectUtil.isNull(inputStream)
                || ObjectUtil.isNull(importVo.getClazz())
                || CharSequenceUtil.isBlank(importVo.getFileName())) {
            throw new ServiceException(ResultCode.PARAM_MISS);
        }
        List<ByteArrayInputStream> inputList = cloneStream(inputStream);

        ExcelMergeListener<T> listener = new ExcelMergeListener<>(importVo.getHeadRowIndex(),
                importVo.getDataRowIndex());
        ExcelReaderBuilder read = EasyExcelFactory.read(inputList.get(0), importVo.getClazz(), listener)
                .autoCloseStream(true).extraRead(CellExtraTypeEnum.MERGE);
        if (extraListener != null) {
            read.registerReadListener(extraListener);
        }
        if (ObjectUtil.isNotNull(importVo.getSheetNo())) {
            read.sheet(importVo.getSheetNo()).headRowNumber(importVo.getHeadRowIndex()).doRead();
        } else {
            try (ExcelReader excelReader = read.headRowNumber(importVo.getHeadRowIndex()).build()) {
                excelReader.readAll();
                excelReader.finish();
            } catch (Exception e) {
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
        }
        List<CellExtra> extraMergeInfoList = listener.getExtraMergeInfoList();
        if (CollectionUtils.isEmpty(extraMergeInfoList)) {
            return listener.getDataList();
        }
        return explainMergeData(listener.getDataList(), extraMergeInfoList, listener.getDataRowIndex());
    }

    public static <T> ExcelMergeListener<T> readListener(InputStream inputStream, ExcelImportVo importVo) {
        if (ObjectUtil.isNull(inputStream)
                || ObjectUtil.isNull(importVo.getClazz())
                || CharSequenceUtil.isBlank(importVo.getFileName())) {
            throw new ServiceException(ResultCode.PARAM_MISS);
        }
        List<ByteArrayInputStream> inputList = cloneStream(inputStream);

        ExcelMergeListener<T> listener = new ExcelMergeListener<>(importVo.getHeadRowIndex(),
                importVo.getDataRowIndex());
        ExcelReaderBuilder read = EasyExcelFactory.read(inputList.get(0), importVo.getClazz(), listener)
                .autoCloseStream(true).extraRead(CellExtraTypeEnum.MERGE);
        if (ObjectUtil.isNotNull(importVo.getSheetNo())) {
            read.sheet(importVo.getSheetNo()).headRowNumber(importVo.getHeadRowIndex()).doRead();
        } else {
            try (ExcelReader excelReader = read.headRowNumber(importVo.getHeadRowIndex()).build()) {
                excelReader.readAll();
                excelReader.finish();
            } catch (Exception e) {
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
        }
        return listener;
    }

    public static <T, K> Map<K, List<List<T>>> buildMergeMapData(ExcelImportVo importVo, ExcelMergeListener<T> listener, Function<T, K> keyFunction) {
        List<CellExtra> extraMergeInfoList = listener.getExtraMergeInfoList();
        if (CollectionUtils.isEmpty(extraMergeInfoList)) {
            return listener.getDataList().stream().collect(Collectors.groupingBy(keyFunction,
                    Collectors.mapping(Collections::singletonList, Collectors.toList())));
        }
        Map<K, List<List<T>>> result = new LinkedHashMap<>();
        List<T> mergeData = explainMergeData(listener.getDataList(), extraMergeInfoList, listener.getDataRowIndex());
        Set<String> exists = new HashSet<>();
        for (int i = 0; i < mergeData.size(); i++) {
            T t = mergeData.get(i);
            List<List<T>> lists = result.get(keyFunction.apply(t));
            if (CollectionUtils.isEmpty(lists)) {
                lists = new ArrayList<>();
            }
            List<T> valueTmpList = new ArrayList<>();
            for (CellExtra cellExtra : extraMergeInfoList) {
                String key = cellExtra.getFirstRowIndex() + "-" + cellExtra.getLastRowIndex();
                if (exists.contains(key)) {
                    continue;
                }
                int firstRow = cellExtra.getFirstRowIndex() - importVo.getHeadRowIndex();
                int lastRow = cellExtra.getLastRowIndex() - importVo.getHeadRowIndex();
                if (firstRow > i || lastRow < i) {
                    continue;
                }
                exists.add(key);
                for (int y = firstRow; y <= lastRow; y++) {
                    valueTmpList.add(mergeData.get(y));
                }
            }

            if (CollUtil.isEmpty(valueTmpList)) {
                valueTmpList.add(t);
            }
            lists.add(valueTmpList);
            i = i + valueTmpList.size() - 1;
            result.put(keyFunction.apply(t), lists);
        }
        for (Map.Entry<K, List<List<T>>> entry : result.entrySet()) {
            log.info("获取到的表格数据顺序：{}", entry.getKey());
            for (List<T> ts : entry.getValue()) {
                log.info("数量：" + ts.size());
            }
        }
        return result;
    }

    /**
     * 存在合并单元格的表格数据读取
     * 读取Excel文件返回数据集合，不包含表头，读取第x个sheet数据，不设置sheet就读取全部
     *
     * @param inputStream 文件流
     * @param importVo    导入参数
     * @param <T>         泛型
     * @return 数据集合
     */
    public static <T, K> Map<K, List<List<T>>> readMap(InputStream inputStream, ExcelImportVo importVo,
                                                       Function<T, K> keyFunction) {
        if (ObjectUtil.isNull(inputStream)
                || ObjectUtil.isNull(importVo.getClazz())
                || CharSequenceUtil.isBlank(importVo.getFileName())) {
            throw new ServiceException(ResultCode.PARAM_MISS);
        }
        List<ByteArrayInputStream> inputList = cloneStream(inputStream);

        ExcelMergeListener<T> listener = new ExcelMergeListener<>(importVo.getHeadRowIndex(),
                importVo.getDataRowIndex());
        ExcelReaderBuilder read = EasyExcelFactory.read(inputList.get(0), importVo.getClazz(), listener)
                .autoCloseStream(true).extraRead(CellExtraTypeEnum.MERGE);
        if (ObjectUtil.isNotNull(importVo.getSheetNo())) {
            read.sheet(importVo.getSheetNo()).headRowNumber(importVo.getHeadRowIndex()).doRead();
        } else {
            try (ExcelReader excelReader = read.headRowNumber(importVo.getHeadRowIndex()).build()) {
                excelReader.readAll();
                excelReader.finish();
            } catch (Exception e) {
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
        }
        List<CellExtra> extraMergeInfoList = listener.getExtraMergeInfoList();
        if (CollectionUtils.isEmpty(extraMergeInfoList)) {
            return listener.getDataList().stream().collect(Collectors.groupingBy(keyFunction,
                    Collectors.mapping(Collections::singletonList, Collectors.toList())));
        }
        Map<K, List<List<T>>> result = new LinkedHashMap<>();
        List<T> mergeData = explainMergeData(listener.getDataList(), extraMergeInfoList, listener.getDataRowIndex());
        Set<String> exists = new HashSet<>();
        for (int i = 0; i < mergeData.size(); i++) {
            T t = mergeData.get(i);
            List<List<T>> lists = result.get(keyFunction.apply(t));
            if (CollectionUtils.isEmpty(lists)) {
                lists = new ArrayList<>();
            }
            List<T> valueTmpList = new ArrayList<>();
            for (CellExtra cellExtra : extraMergeInfoList) {
                String key = cellExtra.getFirstRowIndex() + "-" + cellExtra.getLastRowIndex();
                if (exists.contains(key)) {
                    continue;
                }
                int firstRow = cellExtra.getFirstRowIndex() - importVo.getHeadRowIndex();
                int lastRow = cellExtra.getLastRowIndex() - importVo.getHeadRowIndex();
                if (firstRow > i || lastRow < i) {
                    continue;
                }
                exists.add(key);
                for (int y = firstRow; y <= lastRow; y++) {
                    valueTmpList.add(mergeData.get(y));
                }
            }

            if (CollUtil.isEmpty(valueTmpList)) {
                valueTmpList.add(t);
            }
            lists.add(valueTmpList);
            i = i + valueTmpList.size() - 1;
            result.put(keyFunction.apply(t), lists);
        }
        for (Map.Entry<K, List<List<T>>> entry : result.entrySet()) {
            log.info("获取到的表格数据顺序：{}", entry.getKey());
            for (List<T> ts : entry.getValue()) {
                log.info("数量：" + ts.size());
            }
        }
        return result;
    }

    /**
     * 处理合并单元格
     *
     * @param data               解析数据
     * @param extraMergeInfoList 合并单元格信息
     * @param headRowNumber      起始行
     * @return 填充好的解析数据
     */
    private static <T> List<T> explainMergeData(List<T> data, List<CellExtra> extraMergeInfoList, Integer headRowNumber) {
        log.info("处理合并单元格");
        //循环所有合并单元格信息
        extraMergeInfoList.forEach(cellExtra -> {
            int firstRowIndex = cellExtra.getFirstRowIndex() - headRowNumber;
            int lastRowIndex = cellExtra.getLastRowIndex() - headRowNumber;
            int firstColumnIndex = cellExtra.getFirstColumnIndex();
            int lastColumnIndex = cellExtra.getLastColumnIndex();
            //获取初始值
            if (firstColumnIndex >= 0 && firstRowIndex >= 0 && firstRowIndex < data.size()) {
                Object initValue = getInitValueFromList(firstRowIndex, firstColumnIndex, data);
                if (ObjectUtil.isNull(initValue) || CharSequenceUtil.isBlank(initValue.toString())) {
                    return;
                }
                //设置值
                for (int i = firstRowIndex; i <= lastRowIndex; i++) {
                    for (int j = firstColumnIndex; j <= lastColumnIndex; j++) {
                        setInitValueToList(initValue, i, j, data);
                    }
                }
            }
        });
        return data;
    }

    /**
     * 处理合并单元格
     *
     * @param data               解析数据
     * @param extraMergeInfoList 合并单元格信息
     * @param headRowNumber      起始行
     * @return 填充好的解析数据
     */
    private static <T, K> Map<K, List<List<T>>> explainMergeDataMap(List<T> data, List<CellExtra> extraMergeInfoList,
                                                                 Integer headRowNumber, Function<T, K> keyFunction) {
        log.info("处理合并单元格");
        //循环所有合并单元格信息
        Map<K, List<List<T>>> result = new HashMap<>();
        extraMergeInfoList.forEach(cellExtra -> {
            int firstRowIndex = cellExtra.getFirstRowIndex() - headRowNumber;
            int lastRowIndex = cellExtra.getLastRowIndex() - headRowNumber;
            int firstColumnIndex = cellExtra.getFirstColumnIndex();
            int lastColumnIndex = cellExtra.getLastColumnIndex();

            // 设置一个规格的数据
            T object = data.get(firstRowIndex);
            List<List<T>> values = result.get(keyFunction.apply(object));
            if (values == null) {
                values = new ArrayList<>();
            }
            List<T> valueTmp = new ArrayList<>();
            //获取初始值
            if (firstColumnIndex >= 0 && firstRowIndex >= 0 && firstRowIndex < data.size()) {
                Object initValue = getInitValueFromList(firstRowIndex, firstColumnIndex, data);
                if (ObjectUtil.isNull(initValue) || CharSequenceUtil.isBlank(initValue.toString())) {
                    return;
                }
                //设置值
                for (int i = firstRowIndex; i <= lastRowIndex; i++) {
                    for (int j = firstColumnIndex; j <= lastColumnIndex; j++) {
                        setInitValueToList(initValue, i, j, data);
                    }
                    valueTmp.add(data.get(i));
                }
                values.add(valueTmp);
            }
            result.put(keyFunction.apply(object), values);
        });
        return result;
    }

    /**
     * 设置合并单元格的值
     *
     * @param filedValue  值
     * @param rowIndex    行
     * @param columnIndex 列
     * @param data        解析数据
     */
    public static <T> void setInitValueToList(Object filedValue, Integer rowIndex, Integer columnIndex, List<T> data) {
        if (data.size() <= rowIndex) {
            return;
        }
        T object = data.get(rowIndex);
        Field[] fields = ReflectUtil.getFields(object.getClass(), f -> f.isAnnotationPresent(ExcelProperty.class)
                && f.getAnnotation(ExcelProperty.class).index() == columnIndex
                && ObjectUtil.isNull(ReflectUtil.getFieldValue(object, f)));
        if (ArrayUtil.isEmpty(fields)) {
            return;
        }
        Field field = fields[0];
        //提升反射性能，关闭安全检查
        try {
            field.set(object, filedValue);
        } catch (IllegalAccessException e) {
            log.error("设置合并单元格的值异常：" + e.getMessage());
        }
    }


    /**
     * 获取合并单元格的初始值
     * rowIndex对应list的索引
     * columnIndex对应实体内的字段
     *
     * @param firstRowIndex    起始行
     * @param firstColumnIndex 起始列
     * @param data             列数据
     * @return 初始值
     */
    private static <T> Object getInitValueFromList(Integer firstRowIndex, Integer firstColumnIndex, List<T> data) {
        Object filedValue = null;
        T object = data.get(firstRowIndex);
        for (Field field : object.getClass().getDeclaredFields()) {
            //提升反射性能，关闭安全检查
            field.setAccessible(true);
            ExcelProperty annotation = field.getAnnotation(ExcelProperty.class);
            if (annotation != null) {
                if (annotation.index() == firstColumnIndex) {
                    try {
                        filedValue = field.get(object);
                        break;
                    } catch (IllegalAccessException e) {
                        log.error("设置合并单元格的初始值异常：" + e.getMessage());
                    }
                }
            }
        }
        return filedValue;
    }
}


