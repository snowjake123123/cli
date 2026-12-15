package com.huake.erp.common.tools.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ClassUtil;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Excel导入监听器
 *
 * @param <T> 泛型
 * @author wangkai
 * @since 2023-03-20
 */
@Getter
@Slf4j
public class ExcelListener<T> extends AnalysisEventListener<T> {

    /**
     * 起始表头行号
     */
    private final Integer headRowIndex;
    /**
     * 起始数据行号
     */
    private final Integer dataRowIndex;
    /**
     * 校验工具
     */
    private ExcelImportValidUtil<T> validUtil;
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

    private Class aClass;

    /**
     * 构造器
     *
     * @param headRowIndex 起始表头行号
     * @param dataRowIndex 起始数据行号
     */
    public ExcelListener(Integer headRowIndex, Integer dataRowIndex, ExcelImportValidUtil<T> validUtil, Class aClass) {
        this.headRowIndex = headRowIndex == null ? 0 : headRowIndex;
        this.dataRowIndex = dataRowIndex == null ? this.headRowIndex + 1 : dataRowIndex;
        this.validUtil = validUtil;
        this.aClass = aClass;
    }

    /**
     * 读取数据，逐行读取
     *
     * @param data            每行数据
     * @param analysisContext 内置参数
     */
    @Override
    public void invoke(T data, AnalysisContext analysisContext) {
        if (analysisContext.readRowHolder().getCellMap().size() > colCount) {
            colCount = analysisContext.readRowHolder().getCellMap().size();
        }
        Integer rowIndex = analysisContext.readRowHolder().getRowIndex();
        if (rowIndex < dataRowIndex) {
            return;
        }
        BaseResult<Object> r = validUtil.valid(data);
        if (!r.isSuccess()) {
            validResult = false;
            commentList.add(CharSequenceUtil.blankToDefault(r.getMsg(), "; ").substring(2));
        } else {
            commentList.add("");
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


    @Override
    public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
        log.info("表头信息：{}", JSON.toJSONString(headMap));
        Integer rowIndex = context.readRowHolder().getRowIndex();
        if (rowIndex == headRowIndex - 1) {
            Field[] declaredFields = aClass.getDeclaredFields();
            for (Field declaredField : declaredFields) {
                ExcelProperty annotation = declaredField.getAnnotation(ExcelProperty.class);
                if (annotation != null) {
                    String headName = headMap.get(annotation.index());
                    if (CharSequenceUtil.isBlank(headName) || !headName.equals(annotation.value()[0])) {
                        throw new ServiceException(CommonErrorCode.EXPORT_DATE_ERROR);
                    }
                }
            }
        }
    }
}
