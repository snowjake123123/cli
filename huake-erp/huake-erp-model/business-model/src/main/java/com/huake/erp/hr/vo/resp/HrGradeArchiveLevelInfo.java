package com.huake.erp.hr.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 职级档案职级信息（用于二次查询填充等级）
 *
 * @author lwk
 * @since 2026-06-24
 */
@Getter
@Setter
public class HrGradeArchiveLevelInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long archiveId;

    private Long id;

    private Long levelId;

    private Integer levelEnable;

    private Boolean isPrimary;

    private Date effectiveDate;

    private String levelName;

    private String levelFullMark;

    private Integer channelCategory;
}
