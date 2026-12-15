package com.huake.erp.crm.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 客户联系记录统计
 *
 * @author xiaokang
 * @since 2023-12-08
 */
@Getter
@Setter
@ApiModel(value = "CrmContactRecordStatisticVo", description = "CrmContactRecordStatisticVo对象")
public class CrmCustomerTypeStatisticVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3757520886476729444L;

    /**
     * 地理区域
     */
    @ApiModelProperty("地理区域")
    private List<CrmTypeReportVo> regionReportVos;
    /**
     * 跟进状态
     */
    @ApiModelProperty("跟进状态")
    private List<CrmTypeReportVo> traceStatusReportVos;
    /**
     * 客户来源
     */
    @ApiModelProperty("客户来源")
    private List<CrmTypeReportVo> sourceReportVos;
    /**
     * 客户等级
     */
    @ApiModelProperty("客户等级")
    private List<CrmTypeReportVo> levelReportVos;
    /**
     * 客户类型
     */
    @ApiModelProperty("客户类型")
    private List<CrmTypeReportVo> typeReportVos;
    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型")
    private List<CrmTypeReportVo> businessTypeReportVos;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CrmTypeReportVo {
        @ApiModelProperty("名称")
        private String name;
        @ApiModelProperty("数量")
        private Integer count;
        @ApiModelProperty("占比")
        @BigDecimalCustomize(scale = 2)
        private BigDecimal percent;


    }
}
