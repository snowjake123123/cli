package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrEmployeeTransferApply;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 员工调动详情
 *
 * @author lwk
 * @since 2026-05-18
 */
@Data
@ApiModel("员工调动详情")
public class HrEmployeeTransferDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7612803416019568411L;

    @ApiModelProperty("申请信息")
    private HrEmployeeTransferApply apply;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> files;
}
