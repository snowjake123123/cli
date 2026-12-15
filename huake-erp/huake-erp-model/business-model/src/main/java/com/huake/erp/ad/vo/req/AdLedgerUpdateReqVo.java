package com.huake.erp.ad.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 广告台账行编辑请求VO（实际开始/结束日期、备注）
 *
 * @author 苗朝府
 * @since 2026-07-30
 */
@Getter
@Setter
@ToString
@ApiModel("广告台账行编辑参数")
public class AdLedgerUpdateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "素材ID不能为空")
    @ApiModelProperty("素材ID（台账行标识）")
    private Long materialId;

    @ApiModelProperty("实际开始日期（填写后资源状态变为执行中）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualStartDate;

    @ApiModelProperty("实际结束日期（填写后资源状态变为已完成）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualEndDate;

    @ApiModelProperty("备注")
    private String remark;
}
