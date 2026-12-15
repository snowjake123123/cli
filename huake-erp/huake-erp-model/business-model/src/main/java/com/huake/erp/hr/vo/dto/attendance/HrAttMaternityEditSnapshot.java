package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyPersonReqVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 产假修改审批中的完整业务快照。
 *
 * @author xiaokang
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("产假修改审批快照")
public class HrAttMaternityEditSnapshot implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("原申请及新时间、时长、原因快照")
    private HrAttApply apply;

    @ApiModelProperty("新请假明细快照")
    private HrAttLeave leave;

    @ApiModelProperty("新班次覆盖明细")
    private List<HrAttLeaveCover> covers;

    @ApiModelProperty("新交接人列表")
    private List<HrAttApplyPersonReqVo> handovers;

    @ApiModelProperty("审批通过后更新的附件关系")
    private BizFileReq fileReq;
}
