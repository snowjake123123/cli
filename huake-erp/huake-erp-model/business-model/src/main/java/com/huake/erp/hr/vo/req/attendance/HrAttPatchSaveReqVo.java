package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 补卡申请保存参数。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("补卡申请保存参数")
@EqualsAndHashCode(callSuper = true)
public class HrAttPatchSaveReqVo extends HrAttApplySaveBaseReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4479710035596802185L;

    @ApiModelProperty("目标业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date targetDate;

    @ApiModelProperty("久火打卡节点ID，关联 hr_att_day_node.id")
    private Long nodeId;

    @ApiModelProperty("节点方向：1上班 2下班")
    private Integer nodeDirection;

    @ApiModelProperty("应打卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date shouldTime;

    @ApiModelProperty("补卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date patchTime;

    @ApiModelProperty("补卡类型")
    private Integer patchType;

    @ApiModelProperty("提交时本月剩余次数")
    private Integer remainTimes;

}
