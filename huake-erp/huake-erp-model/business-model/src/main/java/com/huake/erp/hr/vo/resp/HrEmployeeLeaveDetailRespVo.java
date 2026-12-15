package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrEmployeeLeaveApply;
import com.huake.erp.hr.entity.HrEmployeeLeaveHandover;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 员工离职详情
 *
 * @author lwk
 * @since 2026-05-18
 */
@Data
@ApiModel("员工离职详情")
public class HrEmployeeLeaveDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 758173066622417610L;

    @ApiModelProperty("申请信息")
    private HrEmployeeLeaveApply apply;

    @ApiModelProperty("交接人信息")
    private List<HrEmployeeLeaveHandover> handoverList;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> files;
}
