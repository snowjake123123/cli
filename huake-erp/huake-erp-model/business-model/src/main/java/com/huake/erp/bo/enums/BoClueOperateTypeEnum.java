package com.huake.erp.bo.enums;

import cn.hutool.core.util.StrUtil;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 线索操作日志类别
 *
 * @author lwk
 * @date 2025/03/07
 */
@Getter
public enum BoClueOperateTypeEnum {
    CREATE(1, "创建", "创建了线索"),
    MODIFY(2, "修改", "修改{}：{}->{}"),
    CLAIM(3, "领取", "领取了线索"),
    ASSIGN(4, "分配", "分配线索，{}->{}"),
    RELEASE(5, "释放", "释放了线索"),
    FILE_CREATE(6, "建档", "创建客户档案"),
    FILE_ARCHIVE(7, "归档", "归档联系人"),
    ADD_SCHEDULE(8, "新增日程", "新增日程"),
    DELETE(9, "删除", "删除了线索"),
    IMPORT(10, "导入", "导入了线索"),
    EXPORT(11, "导出", "导出了线索"),
    IMPORT_NUMBER(12, "导入", "导入了 {}条 线索"),
    EXPORT_NUMBER(13, "导出", "导出了 {}条 线索");

    private final Integer code;
    private final String type;
    private final String content;

    BoClueOperateTypeEnum(Integer code, String desc, String content) {
        this.code = code;
        this.type = desc;
        this.content = content;
    }

    /**
     * 枚举map
     */
    private static final Map<Integer, BoClueOperateTypeEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoClueOperateTypeEnum::getCode, Function.identity()));

    /**
     * 详情codes
     */
    public static final List<Integer> DETAILS_CODE = Arrays.stream(BoClueOperateTypeEnum.values()).filter(e ->
            e != BoClueOperateTypeEnum.IMPORT
                    && e != BoClueOperateTypeEnum.EXPORT
                    && e != BoClueOperateTypeEnum.DELETE).map(BoClueOperateTypeEnum::getCode).collect(Collectors.toList());
    /**
     * 列表list
     */
    public static final List<Integer> CODE_LIST = Arrays.stream(BoClueOperateTypeEnum.values()).filter(e ->
            e != BoClueOperateTypeEnum.IMPORT
                    && e != BoClueOperateTypeEnum.EXPORT).map(BoClueOperateTypeEnum::getCode).collect(Collectors.toList());

    /**
     * 获取定义enum
     *
     * @param code code
     */
    public static BoClueOperateTypeEnum getOperateTypeEnum(Integer code) {
        return VALUE_MAP.getOrDefault(code, null);
    }


    /**
     * 根据code获取操作内容
     *
     * @param code code
     */
    public static String getOperateContentByCode(Integer code, Object... params) {
        if (VALUE_MAP.containsKey(code)) {
            BoClueOperateTypeEnum boClueOperateTypeEnum = VALUE_MAP.get(code);
            return StrUtil.format(boClueOperateTypeEnum.getContent(), params);
        }
        return null;
    }

}
