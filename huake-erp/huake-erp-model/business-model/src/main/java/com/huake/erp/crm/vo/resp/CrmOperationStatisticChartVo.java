package com.huake.erp.crm.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 客户运营统计表
 *
 * @author xiaokang
 * @since 2023-08-23
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmOperationStatisticChartVo", description = "客户运营统计图表")
public class CrmOperationStatisticChartVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3025020560398265993L;


    @ApiModelProperty("新增客户数")
    private Long newAddCustomNumber;

    @ApiModelProperty("新增客户数比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal newAddCustomRate;

    @ApiModelProperty("优化客户数")
    private Long optimizeCustomNumber;

    @ApiModelProperty("优化客户数比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal optimizeCustomRate;

    @ApiModelProperty("未建档客户数")
    private Long unArchivesCustomNumber;

    @ApiModelProperty("成交客户数")
    private Long dealCustomNumber;

    @ApiModelProperty("成交客户数比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal dealCustomRate;

    @ApiModelProperty("未成交客户数")
    private int unDealCustomNumber;

    @ApiModelProperty("未成交客户数比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unDealCustomRate;

    @ApiModelProperty("私海客户数")
    private int privateCustomNumber;

    @ApiModelProperty("私海客户数比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal privateCustomRate;

    @ApiModelProperty("公海客户数")
    private Long publicCustomNumber;

    @ApiModelProperty("公海客户数比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal publicCustomRate;

    @ApiModelProperty("领取客户数")
    private Long receiveCustomNumber;

    @ApiModelProperty("领取客户数比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal receiveCustomRate;

    @ApiModelProperty("释放客户数")
    private Long releaseCustomNumber;

    @ApiModelProperty("释放客户数比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal releaseCustomRate;

    @ApiModelProperty("强开客户数")
    private Long forceCustomNumber;

    @ApiModelProperty("强开客户数比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal forceCustomRate;

    private List<CrmOperationStatisticVo> children;

}
