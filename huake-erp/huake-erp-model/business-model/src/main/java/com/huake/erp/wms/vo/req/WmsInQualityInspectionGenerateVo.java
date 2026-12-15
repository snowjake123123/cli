package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 采购订单|退货申请单生成入库检验单 入参信息
 *
 * @author sunxk
 * @since 2023-04-03
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class WmsInQualityInspectionGenerateVo implements Serializable {

    private static final long serialVersionUID = 289341585323448381L;

    @ApiModelProperty("源单id")
    @NotNull(message = "{NotNull.WmsInQualityInspectionGenerateVo.sourceBillId}")
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    @NotBlank(message = "{NotBlank.WmsInQualityInspectionGenerateVo.sourceBillCode}")
    private String sourceBillCode;

    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("源单类型")
    @NotNull(message = "{NotNull.WmsInQualityInspectionGenerateVo.sourceBillType}")
    private Integer sourceBillType;

    @ApiModelProperty("入库类型")
    private Integer entryType;

    @ApiModelProperty("入库单源单类型")
    private Integer entrySourceType;

    @ApiModelProperty("源制单人")
    @NotBlank(message = "{NotBlank.WmsInQualityInspectionGenerateVo.sourceBillUserName}")
    private String sourceBillUserName;
    private Long sourceBillUserId;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    public WmsInQualityInspectionGenerateVo(Long sourceBillId, String sourceBillCode, Integer sourceBillType,
                                            String sourceBillUserName, Long sourceBillUserId) {
        this.sourceBillId = sourceBillId;
        this.sourceBillCode = sourceBillCode;
        this.sourceBillType = sourceBillType;
        this.sourceBillUserName = sourceBillUserName;
        this.sourceBillUserId = sourceBillUserId;
    }
}

