package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 业务附件类型
 *
 * @author wangkai
 * @since 2023-04-11
 */
@Getter
@AllArgsConstructor
public enum FileBizTypeEnum {
    RELEVANT_FILE(1, "产品细节图"),
    PRODUCT_PIC(2, "单品包装图"),
    GENUINE_MARK(3, "正唛图片"),
    SIDE_MARK(4, "侧唛图片"),
    SUPPLIER_CERTIFICATION(5, "供货商资质"),
    SUPPLIER_ATTACHMENT(6, "供货商附件"),


    PD_SPU_RELATION_ATTACHMENT(7, "产品SPU关联附件"),
    PD_SKU_RELATION_ATTACHMENT(8, "产品SKU关联附件"),

    MAIN_INDUSTRY_CN(10, "主营行业-中文应用方案"),
    MAIN_INDUSTRY_EN(11, "主营行业-英文应用方案"),
    PRODUCT_PIC_ONESELF(12, "产品图片-产品档案上传的图片"),
    EDIT_RECORD_BEFORE(13, "编辑记录-修改前"),
    EDIT_RECORD_AFTER(14, "编辑记录-修改后"),

    ID_CARD_FRONT(15, "员工档案-身份证正面照片"),
    ID_CARD_REVERSE(16, "员工档案-身份证反面照片"),
    IDENTIFICATION_PHOTO(17, "员工档案-员工证件照"),
    FORMER_COMPANY_DEPARTURE_CERTIFICATE(18, "员工档案-前公司离职证明");


    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(FileBizTypeEnum.values()).map(FileBizTypeEnum::getBizType).toList();
    private static final Map<Integer, FileBizTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FileBizTypeEnum::getBizType, Function.identity()));

    private final Integer bizType;
    private final String bizName;


    /**
     * FileObjTypeEnum
     *
     * @return #{@link FileObjTypeEnum}
     */
    public static FileBizTypeEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

    /**
     * 检查枚举合法性
     *
     * @param bizType 附件上传类型
     * @return true or false
     */
    public static Boolean checkValue(Integer bizType) {
        return STATUS_ENUM_VALUE_LIST.contains(bizType);
    }

    /**
     * @param bizType 类型
     * @return 结果
     */
    public static String getBizNameByBizType(Integer bizType) {
        FileBizTypeEnum fileBizTypeEnum = parseValue(bizType);
        if (Objects.isNull(fileBizTypeEnum)) {
            return null;
        }
        return fileBizTypeEnum.getBizName();
    }

}
