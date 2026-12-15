package com.huake.erp.hr.controller;

import com.huake.erp.hr.service.PerfEvaluationFunnelService;
import com.huake.erp.hr.vo.req.EvaluationFunnelReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 绩效被考核人漏斗筛选 服务类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Api(tags = "绩效被考核人漏斗筛选控制层")
@RestController
@RequestMapping(ApiUrlConstant.HR + "/perf/evaluation/funnel")
public class PerfEvaluationFunnelController {

    @Resource
    private PerfEvaluationFunnelService perfEvaluationFunnelService;

    /**
     * 获取评估状态
     *
     * @param paramVo 请求参数
     * @return 评估状态
     */
    @PostMapping("/evaluation/status")
    @ApiOperation("评估状态")
    public BaseResult<List<Integer>> getEvaluationStatus(@RequestBody EvaluationFunnelReqVo paramVo) {
        return BaseResult.ofSuccess(perfEvaluationFunnelService.getEvaluationStatus(paramVo));
    }

    /**
     * 获取部门名称
     *
     * @param paramVo 请求参数
     * @return 部门名称
     */
    @PostMapping("/dept/name")
    @ApiOperation("部门名称")
    public BaseResult<List<String>> getDeptName(@RequestBody EvaluationFunnelReqVo paramVo) {
        return BaseResult.ofSuccess(perfEvaluationFunnelService.getDeptName(paramVo));
    }

    /**
     * 获取岗位名称
     *
     * @param paramVo 请求参数
     * @return 岗位名称
     */
    @PostMapping("/post/name")
    @ApiOperation("岗位名称")
    public BaseResult<List<String>> getPostName(@RequestBody EvaluationFunnelReqVo paramVo) {
        return BaseResult.ofSuccess(perfEvaluationFunnelService.getPostName(paramVo));
    }

    /**
     * 获取被考核人名称
     *
     * @param paramVo 请求参数
     * @return 被考核人名称
     */
    @PostMapping("/assessor")
    @ApiOperation("获取被考核人名称")
    public BaseResult<List<SysUser>> getAssessor(@RequestBody EvaluationFunnelReqVo paramVo) {
        return BaseResult.ofSuccess(perfEvaluationFunnelService.getAssessor(paramVo));
    }

    /**
     * 评估人名称
     *
     * @param paramVo 请求参数
     * @return 评估人名称
     */
    @PostMapping("/appraiser")
    @ApiOperation("评估人名称")
    public BaseResult<List<SysUser>> getAppraiser(@RequestBody EvaluationFunnelReqVo paramVo) {
        return BaseResult.ofSuccess(perfEvaluationFunnelService.getAppraiser(paramVo));
    }

    /**
     * 考核周期
     *
     * @param paramVo 请求参数
     * @return 考核周期
     */
    @PostMapping("/cycle/type")
    @ApiOperation("考核周期")
    public BaseResult<List<String>> getCycleType(@RequestBody EvaluationFunnelReqVo paramVo) {
        return BaseResult.ofSuccess(perfEvaluationFunnelService.getCycleType(paramVo));
    }

}
