package com.huake.erp.system.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SysPrintBillSetUpReqVo;
import com.huake.erp.model.system.vo.resp.SysPrintBillSetUpRespVo;
import com.huake.erp.system.service.SysPrintBillSetUpService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * 单据打印设置 服务类
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "bill/set_up")
@Api(tags = "单据打印设置")
public class SysPrintBillSetUpController {

    @Resource
    private SysPrintBillSetUpService sysPrintBillSetUpService;

    /**
     * 获取单据打印设置
     *
     * @param request 请求参数
     * @return 打印设置
     */
    @GetMapping("/get")
    @ApiOperation(value = "获取单据打印设置")
    public BaseResult<SysPrintBillSetUpRespVo> getPrintBillSetUp(HttpServletRequest request) {
        return sysPrintBillSetUpService.getPrintBillSetUp(request);
    }

    /**
     * 单据打印设置
     *
     * @param reqVo   请求参数
     * @param request 请求参数
     * @return 打印设置
     */
    @PostMapping("/set")
    @ApiOperation(value = "单据打印设置")
    @SysLog(value = "单据打印设置", logType = LogEnumType.UPDATE)
    public BaseResult<SysPrintBillSetUpRespVo> getPrintBillSetUp(@RequestBody SysPrintBillSetUpReqVo reqVo,
                                                                 HttpServletRequest request) {
        return sysPrintBillSetUpService.setPrintBillSetUp(reqVo, request);
    }

}
