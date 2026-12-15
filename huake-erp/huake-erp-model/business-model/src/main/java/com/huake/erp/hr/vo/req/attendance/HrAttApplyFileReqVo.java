package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 考勤申请附件维护参数。
 *
 * @author xiaokang
 * @since 2026-09-24
 */
@Getter
@Setter
@ApiModel("考勤申请附件维护参数")
public class HrAttApplyFileReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6367057871694381626L;

    @ApiModelProperty("申请ID")
    @NotNull
    private Long applyId;

    @ApiModelProperty("附件新增、修改和删除关系")
    @Valid
    @NotNull
    private BizFileReq fileReq;
}
