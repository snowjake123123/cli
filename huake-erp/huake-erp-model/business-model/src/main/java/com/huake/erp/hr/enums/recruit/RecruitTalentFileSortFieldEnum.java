package com.huake.erp.hr.enums.recruit;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 人才档案列表排序字段枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-25
 */
@Getter
@AllArgsConstructor
public enum RecruitTalentFileSortFieldEnum {
    /** 年龄 */
    AGE(0, "rtf.birth_date"),
    /** 创建时间 */
    CREATE_TIME(1, "rtf.create_time"),
    /** 更新时间 */
    UPDATE_TIME(2, "rtf.update_time");

    private final Integer val;

    private final String desc;

    public static String getDesc(Integer val) {
        for (RecruitTalentFileSortFieldEnum typeEnum : RecruitTalentFileSortFieldEnum.values()) {
            if (typeEnum.val.equals(val)) {
                return typeEnum.desc;
            }
        }
        return null;
    }

}
