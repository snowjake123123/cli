package com.huake.erp.mail.vo.send;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.Date;
import java.util.List;

@Getter
@Setter
@ApiModel("修改未开始的群发单显定时任务")
public class MassSingleShowTaskUpdateVo {
    @NotBlank
    @Size(max = 64)
    private String operationId;
    @NotNull
    private Long expectedVersion;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date plannedStartAt;
    private String utcZoneCode;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date zoneSendTime;
    private List<String> recipients;
}
