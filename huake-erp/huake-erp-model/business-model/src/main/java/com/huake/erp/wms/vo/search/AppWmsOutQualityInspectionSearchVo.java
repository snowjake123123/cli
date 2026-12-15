package com.huake.erp.wms.vo.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 出库检验单查询条件
 *
 * @author jiangzc
 * @since 2024-01-30
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "AppWmsOutQualityInspectionSearchVo", description = "手机端-出库检验单查询条件")
public class AppWmsOutQualityInspectionSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -254214221232044152L;
    /**
     * 单据开始时间
     */
    @ApiModelProperty("单据开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    /**
     * 单据结束时间
     */
    @ApiModelProperty("单据结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    /**
     * 审核状态集合 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 6 空
     */
    @ApiModelProperty(value = "审核状态集合 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 6 空")
    private List<Integer> flowStateList;

    /**
     * 单据状态集合 0-未完成 1-执行中  2-已完成
     */
    @ApiModelProperty(value = "单据状态集合 1-未完成 2-执行中 3-已完成")
    private List<Integer> inspectionStatuses;

    /**
     * 检验结果 集合 0-未检验 1-部分合格 2-不合格 3-合格
     */
    @ApiModelProperty("检验结果 集合 0-未检验 1-部分合格 2-不合格 3-合格")
    private List<Integer> inspectionResults;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

}
