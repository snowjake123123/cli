package com.huake.erp.hr.vo.resp.scheme;

import com.huake.erp.hr.entity.scheme.PerfSchemeCarbonCopyRecipient;
import com.huake.erp.hr.entity.scheme.PerfSchemeContent;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 绩效方案响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-08
 */
@Getter
@Setter
@ToString
@ApiModel("绩效方案响应实体类")
public class PerfSchemeRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3521252176954238880L;

    @ApiModelProperty("基本信息")
    private PerfSchemeBaseRespVo baseVo;

    @ApiModelProperty("考核内容")
    private List<PerfSchemeContent> contents;

    @ApiModelProperty("被考核对象")
    private List<PerfSchemeExamCandidate> examCandidates;

    @ApiModelProperty("所选人员")
    private List<PerfSchemeExamCandidate> selectPersonnel;

    @ApiModelProperty("抄送人信息")
    private List<PerfSchemeCarbonCopyRecipient> carbonCopyRecipients;

}
