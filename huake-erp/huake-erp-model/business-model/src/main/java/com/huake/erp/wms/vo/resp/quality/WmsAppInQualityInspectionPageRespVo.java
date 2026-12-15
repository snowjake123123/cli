package com.huake.erp.wms.vo.resp.quality;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Getter
@Setter
@ToString
@ApiModel(value = "WmsInQualityInspectionAppPageRespVo", description = "入库检验单手机端列表响应")
public class WmsAppInQualityInspectionPageRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -50227376246638273L;


    @ApiModelProperty("入库检验单id")
    private Long inspectionId;

    @ApiModelProperty("入库检验单号")
    @NotBlank(message = "{NotBlank.WmsAppInQualityInspectionPageRespVo.inspectionCode}")
    private String inspectionCode;

    @ApiModelProperty("单据状态1-未完成 2-执行中  3-已完成")
    private Integer inspectionStatus;


    @ApiModelProperty("检验结果0-未检验 1-部分合格 2-不合格 3-合格")
    private Integer inspectionResult;


    @ApiModelProperty("检验员姓名")
    private String inspectorName;

    @ApiModelProperty("审核状态")
    private Integer approvalStatus;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty("源制单人")
    private String sourceBillUserName;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
