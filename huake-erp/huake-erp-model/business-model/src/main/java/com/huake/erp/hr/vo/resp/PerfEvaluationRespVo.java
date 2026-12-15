package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.hr.vo.resp.scheme.PerfEvaluationBtnPermissionVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 绩效评估详情获取
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@Getter
@Setter
@ApiModel(description = "绩效评估详情获取", value = "PerfEvaluationRespVo")
public class PerfEvaluationRespVo {

    @ApiModelProperty("绩效评估")
    private PerfEvaluationDetailRespVo evaluation;

    @ApiModelProperty("是否特权用户")
    private Boolean isPrivilegeUser;

    @ApiModelProperty("是否开启自评")
    private Boolean enableSelfEvaluation;

    @ApiModelProperty("快照设置规则")
    private PerfExaminationRuleData snapshotRuleData;

    @ApiModelProperty("考核详情")
    private List<PerfEvaluatorObviousRuleDetailRespVo> evaluatorObviousRuleList;

    @ApiModelProperty("获取打分人的总成绩")
    private List<PerfEvaluatorObviousRespVo> evaluatorObviousList;

    @ApiModelProperty("评估增减分项")
    private List<PerfEvaluatorObviousScoreDetailRespVo> evaluatorObviousScoreList;

    @ApiModelProperty("特权用户评分项")
    private List<PerfEvaluatorPrivilegedScoreDetailRespVo> evaluatorPrivilegedScoreList;

    @ApiModelProperty("评估小结")
    private List<PerfEvaluatorObviousCommentRespVo> evaluatorObviousCommentList;

    @ApiModelProperty("按钮权限")
    private PerfEvaluationBtnPermissionVo btnPermission;

    @ApiModelProperty("转交信息")
    private PerfTransferInfoRespVo perfTransferInfo;

}
