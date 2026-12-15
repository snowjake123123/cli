package com.huake.erp.common.tools.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ClassUtil;
import cn.hutool.core.util.ReflectUtil;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.enums.CellExtraTypeEnum;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.excel.metadata.CellExtra;
import com.alibaba.excel.read.metadata.holder.ReadRowHolder;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Excel导入监听器
 *
 * @param <T> 泛型
 * @author wangkai
 * @since 2023-03-20
 */
@Getter
@Slf4j
public class ExcelMergeListener<T> extends AnalysisEventListener<T> {

    /**
     * 起始表头行号
     */
    private final Integer headRowIndex;
    /**
     * 起始数据行号
     */
    private final Integer dataRowIndex;
    /**
     * 存放读取后的数据
     */
    private List<T> dataList = new ArrayList<>();
    /**
     * 存放校验后的错误信息
     */
    private List<String> commentList = new ArrayList<>();
    /**
     * 校验结果
     */
    private boolean validResult = true;
    /**
     * 最大行数
     */
    private int rowCount = 0;
    /**
     * 最大列数
     */
    private int colCount = 0;
    /**
     * 合并单元格
     * -- GETTER --
     * 返回解析出来的合并单元格List
     */
    @Getter
    private List<CellExtra> extraMergeInfoList = new ArrayList<>();

    @Override
    public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
        log.info("表头信息：{}", JSON.toJSONString(headMap));
        Integer rowIndex = context.readRowHolder().getRowIndex();
        if (rowIndex == headRowIndex - 1) {
            log.info("需要校验的表头信息：{}", JSON.toJSONString(headMap));
            Class<?> clazz = context.readWorkbookHolder().getClazz();
            Field[] fields = ReflectUtil.getFields(clazz, field -> field.isAnnotationPresent(ExcelProperty.class));
            for (Field field : fields) {
                ExcelProperty excelProperty = field.getAnnotation(ExcelProperty.class);
                int index = excelProperty.index();
                if (index >= 0) {
                    String fieldName = headMap.get(index);
                    String[] value = excelProperty.value();
                    if (value.length > 0 && CharSequenceUtil.isNotBlank(fieldName)) {
                        if (!Objects.equals(fieldName, value[0])
                                && !Objects.equals(fieldName, "*" + value[0])
                                && !Objects.equals(fieldName, value[0] + "*")) {
                            throw new ServiceException(CommonErrorCode.IMPORTED_TEMPLATE_ERROR_DETAIL,
                                    context.readRowHolder().getRowIndex() + 1,
                                    index + 1,
                                    fieldName,
                                    value[0]);
                        }
                    }
                }
            }
        }
    }

    /**
     * 构造器
     *
     * @param headRowIndex 起始表头行号
     * @param dataRowIndex 起始数据行号
     */
    public ExcelMergeListener(Integer headRowIndex, Integer dataRowIndex) {
        this.headRowIndex = headRowIndex == null ? 0 : headRowIndex;
        this.dataRowIndex = dataRowIndex == null ? this.headRowIndex + 1 : dataRowIndex;
    }

    /**
     * 读取数据，逐行读取
     *
     * @param data            每行数据
     * @param analysisContext 内置参数
     */
    @Override
    public void invoke(T data, AnalysisContext analysisContext) {
        ReadRowHolder readRowHolder = analysisContext.readRowHolder();
        if (readRowHolder.getCellMap().size() > colCount) {
            colCount = readRowHolder.getCellMap().size();
        }
        Integer rowIndex = readRowHolder.getRowIndex();
        if (rowIndex < dataRowIndex) {
            return;
        }
        if (ClassUtil.equals(data.getClass().getSuperclass(), "rowIndex", Boolean.TRUE)) {
            BeanUtil.setProperty(data, "rowIndex", rowIndex + 1);
        }
        dataList.add(data);
    }

    /**
     * 解析完毕之后执行
     */
    @Override
    public void doAfterAllAnalysed(AnalysisContext analysisContext) {
        rowCount = dataList.size();
        if (dataList.size() > NumberConstants.FIFTY_THOUSAND) {
            throw new ServiceException(CommonErrorCode.IMPORTED_DATA_ROWS_RESTRICTION);
        }
    }

    /**
     * 读取额外信息：合并单元格
     */
    @Override
    public void extra(CellExtra extra, AnalysisContext context) {
        if (Objects.requireNonNull(extra.getType()) == CellExtraTypeEnum.MERGE) {
            if (extra.getRowIndex() >= headRowIndex && !BeanUtil.isEmpty(context.readRowHolder().getCurrentRowAnalysisResult())) {
                extraMergeInfoList.add(extra);
            }
        }
    }

}
