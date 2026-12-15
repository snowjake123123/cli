package com.huake.erp.common.tools.msg;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.vo.ImportResult;
import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 客户导入返回对象
 *
 * @author kimi
 * @since 2024-01-10
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("导入返回对象")
public class ImportValidatorResult {

    private Integer rowNumber;

    private String code;

    /**
     * 所属文件名：单一导入等按文件校验/定位的场景使用（前端展示定位依据）；
     * 批量按行校验场景为 null（定位用 rowNumber）。
     */
    private String fileName;

    private List<ImportResult> results;

    private int state;

    public ImportValidatorResult(List<ImportResult> results, int state) {
        this.results = results;
        this.state = state;
    }


    public int getState() {
        if (ImportResult.containErrorResult(results)) {
            return ImportResultTypeEnum.ERROR.getValue();
        }
        if (ImportResult.containWarnResult(results)) {
            return ImportResultTypeEnum.WARN.getValue();
        }
        return state;
    }

    public static ImportValidatorResult normal(String msg) {
        return new ImportValidatorResult(CollUtil.newArrayList(ImportResult.normal(msg)), ImportResultTypeEnum.NORMAL.getValue());
    }

    public static ImportValidatorResult normal(String msg, Object... args) {
        return new ImportValidatorResult(CollUtil.newArrayList(ImportResult.normal(msg, args)), ImportResultTypeEnum.NORMAL.getValue());
    }

    public static ImportValidatorResult success(String msg) {
        return new ImportValidatorResult(CollUtil.newArrayList(ImportResult.success(msg)), ImportResultTypeEnum.SUCCESS.getValue());
    }

    public static ImportValidatorResult success(String msg, Object... args) {
        return new ImportValidatorResult(CollUtil.newArrayList(ImportResult.success(msg, args)), ImportResultTypeEnum.SUCCESS.getValue());
    }

    public static ImportValidatorResult error(String msg) {
        return new ImportValidatorResult(CollUtil.newArrayList(ImportResult.error(msg)), ImportResultTypeEnum.ERROR.getValue());
    }

    public static ImportValidatorResult error(String msg, Object... args) {
        return new ImportValidatorResult(CollUtil.newArrayList(ImportResult.error(msg, args)), ImportResultTypeEnum.ERROR.getValue());
    }

    public static ImportValidatorResult warn(String msg) {
        return new ImportValidatorResult(CollUtil.newArrayList(ImportResult.warn(msg)), ImportResultTypeEnum.WARN.getValue());
    }

    public static ImportValidatorResult warn(String msg, Object... args) {
        return new ImportValidatorResult(CollUtil.newArrayList(ImportResult.warn(msg, args)), ImportResultTypeEnum.WARN.getValue());
    }

    public static boolean containErrorResult(List<ImportValidatorResult> results) {
        if (CollUtil.isEmpty(results)) {
            return false;
        }
        List<ImportValidatorResult> list = BeanUtil.copyToList(results, ImportValidatorResult.class);
        return list.stream().anyMatch(r -> r.getState() == ImportResultTypeEnum.ERROR.getValue());
    }

    public static boolean containWarnResult(List<ImportValidatorResult> results) {
        if (CollUtil.isEmpty(results)) {
            return false;
        }
        List<ImportValidatorResult> list = BeanUtil.copyToList(results, ImportValidatorResult.class);
        return list.stream().anyMatch(r -> r.getState() == ImportResultTypeEnum.WARN.getValue());
    }


}
