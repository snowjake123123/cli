package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaParamModifyFieldVo", description = "目标参数批量修改字段")
public class SaleQuotaParamModifyFieldVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3849557825582071811L;
    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

    @ApiModelProperty("修改批次id")
    private String editId;
    /**
     * id主键的集合
     */
    @ApiModelProperty("主键id")
    private List<Long> ids;

    @ApiModelProperty("目标年份")
    private Integer year;

    @ApiModelProperty(value = "销售月度薪酬（元）")
    private BigDecimal monthlySalary;

    @ApiModelProperty(value = "员工福利系数")
    private BigDecimal welfareCoef;

    @ApiModelProperty(value = "销售提成系数")
    private BigDecimal commissionCoef;

    @ApiModelProperty(value = "成本分摊系数")
    private BigDecimal costAllocCoef;

    @ApiModelProperty(value = "平均毛利润率")
    private BigDecimal avgGrossRate;

    @ApiModelProperty(value = "目标净利润率")
    private BigDecimal targetNetRate;

}
