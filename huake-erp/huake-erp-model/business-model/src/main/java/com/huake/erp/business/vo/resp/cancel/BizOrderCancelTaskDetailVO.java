package com.huake.erp.business.vo.resp.cancel;

import com.huake.erp.business.entity.cancel.BizOrderCancelTaskRel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 订单作废任务详情VO
 *
 * @author xiaokang
 * @since 2024-11-14
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizOrderCancelTaskDetailVO", description = "订单作废任务详情VO")
public class BizOrderCancelTaskDetailVO extends BizOrderCancelTaskVO {

    @Serial
    private static final long serialVersionUID = -30320174631145275L;


    @ApiModelProperty("关联作废订单")
    private List<BizOrderCancelTaskRel> taskRels;


}


