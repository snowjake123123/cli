package com.huake.erp.model.base.vo;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrFormatter;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 文件导入统一返回对象
 *
 * @author wangkai
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("文件导入统一返回对象")
public class ImportResult implements Serializable {
    @Serial
    private static final long serialVersionUID = 1873965542206915219L;

    @ApiModelProperty("提示信息")
    private String msg;

    @ApiModelProperty("提示类型 0-正常 1-成功 2-错误 3-示警")
    private int type;

    public static ImportResult normal(String msg) {
        return new ImportResult(msg, ImportResultTypeEnum.NORMAL.getValue());
    }

    public static ImportResult normal(String msg, Object... args) {
        return new ImportResult(StrFormatter.format(msg, args), ImportResultTypeEnum.NORMAL.getValue());
    }

    public static ImportResult success(String msg) {
        return new ImportResult(msg, ImportResultTypeEnum.SUCCESS.getValue());
    }

    public static ImportResult success(String msg, Object... args) {
        return new ImportResult(StrFormatter.format(msg, args), ImportResultTypeEnum.SUCCESS.getValue());
    }

    public static ImportResult error(String msg) {
        return new ImportResult(msg, ImportResultTypeEnum.ERROR.getValue());
    }

    public static ImportResult error(String msg, Object... args) {
        return new ImportResult(StrFormatter.format(msg, args), ImportResultTypeEnum.ERROR.getValue());
    }

    public static ImportResult warn(String msg) {
        return new ImportResult(msg, ImportResultTypeEnum.WARN.getValue());
    }

    public static ImportResult warn(String msg, Object... args) {
        return new ImportResult(StrFormatter.format(msg, args), ImportResultTypeEnum.WARN.getValue());
    }

    public static boolean containErrorResult(List<ImportResult> results) {
        if (CollUtil.isEmpty(results)) {
            return false;
        }
        return !results.stream().filter(r -> r.getType() == ImportResultTypeEnum.ERROR.getValue()).toList().isEmpty();
    }

    public static boolean containWarnResult(List<ImportResult> results) {
        if (CollUtil.isEmpty(results)) {
            return false;
        }
        return !results.stream().filter(r -> r.getType() == ImportResultTypeEnum.WARN.getValue()).toList().isEmpty();
    }

}
