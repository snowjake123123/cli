package com.huake.erp.report.vo.resp.purchase;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 供货商分析报表查询参数
 *
 * @author rex
 * @version 1.0
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单执行分析报表查询参数")
public class PurchasestParam extends PageVO {

    @Serial
    private static final long serialVersionUID = 3287214948532781161L;

    @ApiModelProperty("排序字段名称")
    private String sortName;

    @ApiModelProperty("排序标记 ASC/DESC")
    private String sortMark = "DESC";
}
