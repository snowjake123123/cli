package com.huake.erp.hr.vo.req.scheme;

import com.huake.erp.hr.entity.scheme.PerfSchemeCarbonCopyRecipient;
import com.huake.erp.hr.entity.scheme.PerfSchemeContent;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 绩效方案实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Getter
@Setter
@ToString
@ApiModel("绩效方案实体类")
public class PerfSchemeUpsertVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2079722283446012797L;

    @Valid
    @NotNull(message = "{NotNull.PerfSchemeUpsertVo.baseVo}")
    @ApiModelProperty("基础信息")
    private PerfSchemeBaseVo baseVo;

    @Valid
    @NotEmpty(message = "{NotEmpty.PerfSchemeUpsertVo.contents}")
    @ApiModelProperty("考核内容")
    private List<PerfSchemeContent> contents;

    @ApiModelProperty("考核对象")
    private List<PerfSchemeExamCandidate> examCandidates;

    @ApiModelProperty("所选人员")
    private List<PerfSchemeExamCandidate> selectPersonnel;

    @Valid
    @ApiModelProperty("抄送人信息")
    private List<PerfSchemeCarbonCopyRecipient> carbonCopyRecipients;

}
