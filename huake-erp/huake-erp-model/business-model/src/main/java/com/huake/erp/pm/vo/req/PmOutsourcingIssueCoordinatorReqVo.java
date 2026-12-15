package com.huake.erp.pm.vo.req;

import com.huake.erp.model.base.vo.BizCoordinatorReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 委外订单变更协作人
 *
 * @author heyangyang
 * @since 2025-08-21
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmOutsourcingIssueCoordinatorReqVo", description = "委外订单变更协作人")
public class PmOutsourcingIssueCoordinatorReqVo extends BizCoordinatorReqVo implements Serializable {

    @ApiModelProperty(value = "批量修改范围参数")
    private PmOutsourcingIssueReqVo reqVo;
}
