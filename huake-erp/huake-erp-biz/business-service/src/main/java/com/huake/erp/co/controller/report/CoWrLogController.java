package com.huake.erp.co.controller.report;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.service.report.CoWrLogService;
import com.huake.erp.co.vo.req.report.CoWrLogPageReqVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrLogPageRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 工作报告中心-操作日志 Controller
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "wr")
@Api(tags = "工作报告中心-操作日志")
public class CoWrLogController {

    @Resource
    private CoWrLogService coWrLogService;

    /**
     * 操作日志分页
     *
     * @param reqVo 查询参数
     * @return 操作日志分页结果
     */
    @ApiOperation("工作报告中心-操作日志分页")
    @PostMapping("log/page")
    public BaseResult<Page<CoWrLogPageRespVo>> page(@RequestBody CoWrLogPageReqVo reqVo) {
        return coWrLogService.page(reqVo);
    }

    /**
     * 操作日志动态漏斗
     *
     * @param reqVo 查询参数
     * @return 漏斗选项分页结果
     */
    @ApiOperation("工作报告中心-操作日志动态漏斗")
    @PostMapping("log/funnel")
    public BaseResult<Page<CoWrFunnelItemVo>> funnel(@RequestBody CoWrLogPageReqVo reqVo) {
        return coWrLogService.funnel(reqVo);
    }
}
