package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.entity.HrGradePostStandardDimension;
import com.huake.erp.hr.entity.HrGradeStandardDimension;
import com.huake.erp.hr.entity.HrGradeStandardItem;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 职级档案关联的职级标准信息
 *
 * @author lwk
 * @since 2026-06-24
 */
@Getter
@Setter
@ApiModel(value = "HrGradeArchiveLevelVo", description = "职级档案关联的职级标准信息")
public class HrGradeArchiveLevelVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("职级在档案的主键id")
    private Long id;

    @ApiModelProperty("职级ID")
    private Long levelId;

    @ApiModelProperty("职级代码")
    private String levelFullMark;

    @ApiModelProperty("职级名称")
    private String levelName;

    @ApiModelProperty("主职级启用状态：0-启用，1-禁用")
    private Integer levelEnable;

    @ApiModelProperty("通道类别 1-专业类2-管理类3-技术类4-合伙类")
    private Integer channelCategory;

    @ApiModelProperty("生效日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date effectiveDate;

    @ApiModelProperty("排序值")
    private Integer sortOrder;

    private Boolean isPrimary;

    @ApiModelProperty("通用标准入围标准项列表")
    private List<HrGradeStandardItem> universalStandardItems;

    @ApiModelProperty("通用标准关键维度列表")
    private List<HrGradeStandardDimension> universalStandardDimensions;

    @ApiModelProperty("岗位职级标准关键维度列表")
    private List<HrGradePostStandardDimension> postStandardDimensions;
}
