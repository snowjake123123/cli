package com.huake.erp.pm.vo.req;

import com.huake.erp.model.base.vo.BizCoordinatorReqVo;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-08-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmOutsourcingPackingCoordinatorReqVo", description = "委外拣配单变更协作人")
public class PmOutsourcingPackingCoordinatorReqVo  extends BizCoordinatorReqVo implements Serializable {

    private PmOutsourcingPackingPageReqVo reqVo;
}
