package com.huake.erp.mail.vo.send;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Date;

@Getter
@Setter
@ApiModel("群发单显额度")
public class MailSingleShowQuotaVo {
    private LocalDate quotaDate;
    private Integer dailyLimit;
    private Integer reservedCount;
    private Integer consumedCount;
    private Integer remainingCount;

    @ApiModelProperty("额度日期次日零点(北京时间)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date resetAt;
}
