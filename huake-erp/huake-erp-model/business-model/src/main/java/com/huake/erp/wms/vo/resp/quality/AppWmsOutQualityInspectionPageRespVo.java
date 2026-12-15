package com.huake.erp.wms.vo.resp.quality;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 手机端-出库检验单分页数据反参
 *
 * @author jiangzc
 * @since 2024-01-31
 */
@Getter
@Setter
@ApiModel(value = "AppWmsOutQualityInspectionPageRespVo", description = "手机端-出库检验单分页数据返回")
public class AppWmsOutQualityInspectionPageRespVo {

    @Serial
    private static final long serialVersionUID = -6823731407082947607L;
    /**
     * 出库检验单id
     */
    @ApiModelProperty(value = "出库检验单id")
    private Long inspectionId;

    /**
     * 出库检验单号
     */
    @ApiModelProperty(value = "出库检验单号")
    private String inspectionCode;

    /**
     * 检验员id
     */
    @ApiModelProperty(value = "检验员id")
    private Long inspectorId;

    /**
     * 检验员姓名
     */
    @ApiModelProperty(value = "检验员姓名")
    private String inspectorName;


    /**
     * 来源订单id
     */
    @ApiModelProperty(value = "来源订单id")
    private Long sourceBillId;

    /**
     * 来源订单订单
     */
    @ApiModelProperty(value = "来源订单编码")
    private String sourceBillCode;

    /**
     * 来源订单制单人
     */
    @ApiModelProperty(value = "来源订单制单人")
    private String sourceBillUserName;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    /**
     * 检验类型 0-初检 1-复检
     */
    @ApiModelProperty(value = "检验类型 0-初检 1-复检")
    private Integer inspectionType;


    /**
     * 单据状态0-未完成 1-执行中  2-已完成
     */
    @ApiModelProperty(value = "单据状态 1-未完成 2-执行中  3-已完成")
    private Integer inspectionStatus;

    /**
     * 审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空
     */
    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    private Integer flowState;

    /**
     * 检验结果0-未检验 1-部分合格 2-不合格 3-合格
     */
    @ApiModelProperty(value = "检验结果0-未检验 1-部分合格 2-不合格 3-合格")
    private Integer inspectionResult;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

}
