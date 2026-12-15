package com.huake.erp.wms.vo.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 入库检验单查询参数
 *
 * @author sunxk
 * @since 2023-04-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class WmsInQualityInspectionSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -4618958667484882518L;

    @ApiModelProperty("源单id")
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("源单类型 集合")
    private List<Integer> sourceBillType;

    /**
     * 源制单人id集合
     */
    @ApiModelProperty(value = "源制单人id集合")
    private List<Long> sourceBillUserIds;

    @ApiModelProperty("单据开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("单据结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("入库检验单号")
    private String inspectionCode;

    @ApiModelProperty("单据状态 集合 1-未完成 2-执行中  3-已完成")
    private List<Integer> inspectionStatus;

    @ApiModelProperty("检验员id 集合")
    private List<Long> inspectorId;

    @ApiModelProperty("审核状态 集合")
    private List<Integer> approvalStatus;

    @ApiModelProperty("检验类型 集合 0-初检 1-复检")
    private List<Integer> inspectionType;

    @ApiModelProperty("检验结果 集合0-未检验 1-部分合格 2-不合格 3-合格")
    private List<Integer> inspectionResult;

    @ApiModelProperty("单据日期asc 升序  desc降序 默认降序")
    private String createDateSort = "desc";


}

