package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 外出申请保存参数。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("外出申请保存参数")
@EqualsAndHashCode(callSuper = true)
public class HrAttOutSaveReqVo extends HrAttApplySaveBaseReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2970994559891457700L;

    @ApiModelProperty("外出类型")
    private Integer outType;

    @ApiModelProperty("外出类型名称快照")
    private String outTypeName;

    @Valid
    @ApiModelProperty("外出拜访行")
    private List<HrAttOutVisitReqVo> visits;
}
