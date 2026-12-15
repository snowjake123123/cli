package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 其他付款单查询条件
 *
 * @author jiangzc
 * @since 2025-12-26
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "FmsOtherReceiptFunnelPageVo", description = "其他付款单漏斗查询条件")
public class FmsOtherReceiptFunnelPageVo extends PageVO {

    @ApiModelProperty(value = "单据日期开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDateBegin;

    @ApiModelProperty(value = "单据日期结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDateEnd;

}
