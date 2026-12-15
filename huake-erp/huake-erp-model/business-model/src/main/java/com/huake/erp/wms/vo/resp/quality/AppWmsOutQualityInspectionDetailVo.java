package com.huake.erp.wms.vo.resp.quality;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.wms.vo.req.AppWmsOutQualityInspectionProductEditVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 出库检验单详细信息
 *
 * @author jiangzc
 * @since 2024-01-31
 */

@Getter
@Setter
@ApiModel(value = "AppWmsOutQualityInspectionDetailVo", description = "手机端-出库检验单详细信息")
public class AppWmsOutQualityInspectionDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1229103118964416455L;
    /**
     * 出库检验单基本信息
     */
    @ApiModelProperty(value = "出库检验单基本信息")
    private InspectionBase inspection;

    /**
     * 出库检验单产品信息
     */
    @ApiModelProperty(value = "出库检验单产品信息")
    private List<AppWmsOutQualityInspectionProductEditVo> products;

    /**
     * 附件信息
     */
    @ApiModelProperty("附件信息")
    private List<BizFileResp> files;

    @Getter
    @Setter
    public static class InspectionBase {

        @ApiModelProperty(value = "出库检验单id")
        private Long inspectionId;

        @ApiModelProperty(value = "出库检验单号")
        private String inspectionCode;

        @ApiModelProperty(value = "单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date documentDate;

        @ApiModelProperty(value = "单据状态 1-未完成 2-执行中  3-已完成")
        private Integer inspectionStatus;

        @ApiModelProperty(value = "检验类型 0-初检 1-复检")
        private Integer inspectionType;

        @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
        private Integer flowState;

        @ApiModelProperty(value = "检验结果0-未检验 1-部分合格 2-不合格 3-合格")
        private Integer inspectionResult;

        @ApiModelProperty(value = "检验员姓名")
        private String inspectorName;

        @ApiModelProperty(value = "来源订单制单人")
        private String sourceBillUserName;

        @ApiModelProperty(value = "出库检验单备注")
        private String orderRemarks;
        @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
        private Boolean orderFreezeStatus;
    }

//    @Getter
//    @Setter
//    public static class InspectionProduct {
//
//        @ApiModelProperty(value = "检验单产品主键id")
//        private Long id;
//
//        @ApiModelProperty("产品编号")
//        private String pdCode;
//
//        @ApiModelProperty("产品缩略图")
//        private String pdImg;
//
//        @ApiModelProperty("产品名称")
//        private String pdCnName;
//
//        @ApiModelProperty("产品型号")
//        private String pdCnModel;
//
//        @ApiModelProperty("产品规格")
//        private String specsCnName;
//
//        @ApiModelProperty(value = "检查数量")
//        private BigDecimal inspectionNum;
//
//        @ApiModelProperty(value = "合格数量")
//        private BigDecimal qualifiedNum;
//
//        @ApiModelProperty(value = "不合格数量")
//        private BigDecimal unqualifiedNum;
//    }
}
