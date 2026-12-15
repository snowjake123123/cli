package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 请假申请保存参数。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("请假申请保存参数")
@EqualsAndHashCode(callSuper = true)
public class HrAttLeaveSaveReqVo extends HrAttApplySaveBaseReqVo {

    @Serial
    private static final long serialVersionUID = -5043986274890198452L;

    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    @ApiModelProperty("选择假期类型时读取的规则版本号；提交时用于并发一致性校验")
    private Integer versionNo;

    @ApiModelProperty("假期名称快照")
    private String leaveTypeName;

    @ApiModelProperty("一天换算分钟数")
    private Integer unitMinutes = 0;

    @ApiModelProperty("时长单位：1天 2半天 3小时；服务端按假期规则校正，不作为提交校验依据")
    private Integer durationUnit;

    @ApiModelProperty("天制、半天制请假开始日期（yyyy-MM-dd）；按假期配置单位使用")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("天制、半天制请假结束日期（yyyy-MM-dd）；天制包含结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("半天制开始时段：1上午 2下午")
    private Integer startTimeType;

    @ApiModelProperty("半天制结束时段：1上午 2下午")
    private Integer endTimeType;

    @ApiModelProperty("生育情况")
    private Integer fertilityStatus;

    @ApiModelProperty("预产期，仅产假正常生产场景必填，产检假不要求")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectedDeliveryDate;

    @ApiModelProperty("实际生产日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualDeliveryDate;

    @ApiModelProperty("是否难产 1是 0否")
    private Integer dystociaFlag;

    @ApiModelProperty("胎儿数量")
    private Integer babyCount;

    @ApiModelProperty("是否满4个月流产 1是 0否")
    private Integer miscarriage4monthFlag;

    @ApiModelProperty("怀孕月份，正整数；产检假提交时必填，草稿可不填；按配置的孕月规则校验额度")
    private Integer pregnancyMonth;

    @Valid
    @ApiModelProperty("交接人")
    private List<HrAttApplyPersonReqVo> handovers;
}
