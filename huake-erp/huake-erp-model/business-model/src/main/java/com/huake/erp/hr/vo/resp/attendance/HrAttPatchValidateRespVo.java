package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 补卡申请资格校验结果。
 *
 * @author sunxk
 * @since 2026-10-08
 */
@Getter
@Setter
@ApiModel("补卡申请资格校验结果")
public class HrAttPatchValidateRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("校验是否通过")
    private Boolean valid;

    @ApiModelProperty("是否限制补卡次数：0不限制、1限制；与节点资格、迟到早退时长上限独立")
    private Integer patchTimesLimitFlag;

    @ApiModelProperty("目标业务日期所在自然月的权威剩余次数；未开启次数限制时返回-1，不能按0处理")
    private Integer remainTimes;

    @ApiModelProperty("目标业务日的考勤组版本ID，与剩余次数及节点资格采用同一版本")
    private Long groupVersionId;

    @ApiModelProperty("违规项列表；校验通过时为空列表")
    private List<HrAttPatchViolationVo> violations;
}
