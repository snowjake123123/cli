package com.huake.erp.wms.vo.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 出库检验单查询条件
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsOutQualityInspectionSearchVo", description = "出库检验单查询条件")
public class WmsOutQualityInspectionSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 321324079442966004L;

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
     * 单据日期排序 asc 升序  desc降序
     */
    @ApiModelProperty(value = "单据日期排序 asc 升序  desc降序")
    private String documentDateSort;

    /**
     * 单据状态集合 0-未完成 1-执行中  2-已完成
     */
    @ApiModelProperty(value = "单据状态集合 1-未完成 2-执行中  3-已完成")
    private List<Integer> inspectionStatuses;

    /**
     * 检验员id集合
     */
    @ApiModelProperty(value = "检验员id集合")
    private List<Long> inspectorIds;

    /**
     * 检验类型集合0-初检 1-复检
     */
    @ApiModelProperty(value = "检验类型集合0-初检 1-复检")
    private List<Integer> inspectionTypes;

    /**
     * 源制单人id集合
     */
    @ApiModelProperty(value = "源制单人id集合")
    private List<Long> sourceBillUserIds;

    /**
     * 审核状态集合 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 6 空
     */
    @ApiModelProperty(value = "审核状态集合 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 6 空")
    private List<Integer> flowStateList;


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

    /**
     * 主键id集合
     */
    @ApiModelProperty(value = "主键id集合", hidden = true)
    private List<Long> inspectionIds;
}
