package com.huake.erp.product.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 产品档案售后记录分页查询实体类
 *
 * @author jiangzc
 * @since 2023-03-23
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "产品档案售后记录分页查询实体类")
public class ProductAfterSalesRecordReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -601927555651182924L;

    @ApiModelProperty(value = "产品id")
    @NotNull(message = "{NotNull.ProductAfterSalesRecordReqVo.pdId}")
    private Long pdId;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "单据状态", notes = "1未完成 2执行中 3已完成 4 已作废")
    private List<Integer> orderStatus;

    @ApiModelProperty(value = "源单类型", notes = "12内销订单 13出口订单")
    private List<Integer> sourceOrderTypes;

    @ApiModelProperty(value = "售后日期排序标记", notes = "0:降序，1:升序")
    private Integer afterSalesDateSortMark;

}
