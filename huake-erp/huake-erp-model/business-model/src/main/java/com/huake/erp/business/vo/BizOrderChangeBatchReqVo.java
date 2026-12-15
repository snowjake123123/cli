package com.huake.erp.business.vo;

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
 * 订单变更记录-批量查询入参
 *
 * @author xiaokang
 * @since 2026-01-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("订单变更记录-批量查询入参vo")
public class BizOrderChangeBatchReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -3446641596239438330L;

    @ApiModelProperty("订单id集合")
    private List<Long> dataIds;

    @ApiModelProperty("单据类型")
    @NotNull(message = "{NotNull.BizOrderChangeReqVo.sourceType}")
    private Integer sourceType;

    @ApiModelProperty("操作类型枚举值")
    private List<Integer> operateEnumList;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

}
