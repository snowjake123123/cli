package com.huake.erp.pm.vo.req;

import com.huake.erp.model.base.vo.BizCoordinatorReqVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 批量修改生产领料单协作人信息
 *
 * @author heyangyang
 * @since 2025-07-22
 */

@Getter
@Setter
public class PmProductionRequisitionCoordinatorReqVo extends BizCoordinatorReqVo implements Serializable {

    @ApiModelProperty(value = "批量修改范围参数")
    private PmProductionRequisitionReqVo reqVo;

}
