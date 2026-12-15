package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 本位币待执行、已完成及失败相关记录，不暴露持久化内部字段。
 *
 * @author 杨海生
 * @since 2026-10-19
 */
@Getter
@Setter
@ApiModel(value = "OrgBaseCurrencySwitchRecordRespVo", description = "本位币切换记录")
public class OrgBaseCurrencySwitchRecordRespVo {

    /**
     * 切换记录 ID。
     */
    @ApiModelProperty("切换记录ID")
    private Long switchId;

    /**
     * 原本位币代码。
     */
    @ApiModelProperty("原本位币代码")
    private String fromCurrency;

    /**
     * 目标本位币代码。
     */
    @ApiModelProperty("目标本位币代码")
    private String toCurrency;

    /**
     * 记录状态：1 待执行，3 已完成，4 执行失败恢复中，5 已恢复，7 执行前校验失败。
     */
    @ApiModelProperty("状态：1待执行，3已完成，4执行失败恢复中，5已恢复，7执行前校验失败")
    private Integer status;

    /**
     * 按当前语言转换的状态名称。
     */
    @ApiModelProperty("状态名称")
    private String statusName;

    /**
     * 计划执行时间，北京时间，精度到秒。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("计划执行时间，北京时间")
    private Date scheduledTime;

    /**
     * 实际执行时间，北京时间；待执行为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("实际执行时间，北京时间")
    private Date startTime;

    /**
     * 实际结束时间，北京时间；未执行为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("实际结束时间，北京时间")
    private Date endTime;

    /**
     * 实际执行耗时，单位秒；未执行为空。
     */
    @ApiModelProperty("耗时秒数，未执行为空")
    private Long durationSeconds;

    /**
     * 最后新建或改期的用户 ID。
     */
    @ApiModelProperty("操作人ID")
    private Long operatorId;

    /**
     * 操作人在当前组织的姓名。
     */
    @ApiModelProperty("操作人姓名")
    private String operatorName;
}
