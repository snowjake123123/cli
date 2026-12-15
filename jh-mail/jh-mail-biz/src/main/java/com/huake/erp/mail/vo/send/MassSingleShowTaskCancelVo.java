package com.huake.erp.mail.vo.send;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Getter
@Setter
@ApiModel("取消未开始的群发单显定时任务")
public class MassSingleShowTaskCancelVo {
    @NotBlank
    @Size(max = 64)
    private String operationId;
    @NotNull
    private Long expectedVersion;
}
