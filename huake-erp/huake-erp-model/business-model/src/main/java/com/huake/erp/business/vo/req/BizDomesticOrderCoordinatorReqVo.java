package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.BizCoordinatorReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 订单协作人变更信息处理
 *
 * @author heyangyang
 * @since 2025-06-12
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "BizDomesticOrderCoordinatorReqVo", description = "内销订单订单协作人变更")
public class BizDomesticOrderCoordinatorReqVo extends BizCoordinatorReqVo implements Serializable {

    @ApiModelProperty(value = "批量修改范围参数")
    private BizDomesticOrderBaseReqVo reqVo;

}
