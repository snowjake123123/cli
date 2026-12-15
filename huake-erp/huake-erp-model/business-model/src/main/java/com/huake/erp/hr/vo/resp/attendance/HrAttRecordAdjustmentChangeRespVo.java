package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.Date;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤调整审计中的固定槽结果或实际时间差异。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("考勤调整审计中的固定槽结果差异")
public class HrAttRecordAdjustmentChangeRespVo {

    /**
     * 被调整固定槽的原班次段号1至3。
     */
    @ApiModelProperty("被调整固定槽的原班次段号1至3")
    private Integer segmentNo;

    /**
     * 固定槽方向：1上班 2下班。
     */
    @ApiModelProperty("固定槽方向：1上班 2下班")
    private Integer nodeDirection;

    /**
     * 修改前槽结果，沿用固定槽1至9枚举。
     */
    @ApiModelProperty("修改前槽结果，沿用固定槽1至9枚举")
    private Integer beforeResult;

    /**
     * 修改后槽结果，沿用固定槽1至9枚举。
     */
    @ApiModelProperty("修改后槽结果，沿用固定槽1至9枚举")
    private Integer afterResult;

    /**
     * 修改前槽实际时间，历史仅调整结果的记录为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("修改前槽实际时间，缺卡或历史仅调整结果时为空")
    private Date beforeActualTime;

    /**
     * 修改后槽实际时间，历史仅调整结果的记录为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("修改后槽实际时间，缺卡或历史仅调整结果时为空")
    private Date afterActualTime;
}
