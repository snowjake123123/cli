package com.huake.erp.system.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysPrintSignatureSetUp;
import com.huake.erp.model.system.vo.resp.SysPrintSignatureSetUpRespVo;
import com.huake.erp.system.service.SysPrintSignatureSetUpService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 审核签名表 服务类
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "print/signature")
@Api(tags = "审核签名设置")
public class SysPrintSignatureSetUpController {

    @Resource
    private SysPrintSignatureSetUpService sysPrintSignatureSetUpService;

    /**
     * 查询审核签名表列表
     *
     * @param userId 请求
     * @return 审核签名列表
     */
    @GetMapping("/check")
    @ApiOperation(value = "审核签名校验")
    public BaseResult<String> check(@RequestParam("userId") Long userId) {
        return sysPrintSignatureSetUpService.check(userId);
    }

    /**
     * 查询审核签名表列表
     *
     * @param request 请求
     * @return 审核签名列表
     */
    @GetMapping("/get")
    @ApiOperation(value = "审核签名查詢")
    public BaseResult<List<SysPrintSignatureSetUpRespVo>> get(HttpServletRequest request) {
        return sysPrintSignatureSetUpService.get(request);
    }

    /**
     * 审核签名设置
     *
     * @param sysPrintSignatureSetUpList 审核签名设置列表
     * @param request                    请求
     * @return 是否设置成功
     */
    @PostMapping("/set")
    @ApiOperation(value = "审核签名设置")
    @SysLog(value = "审核签名设置", logType = LogEnumType.UPDATE)
    public BaseResult<Object> set(@RequestBody List<SysPrintSignatureSetUp> sysPrintSignatureSetUpList,
                                  HttpServletRequest request) {
        return sysPrintSignatureSetUpService.set(sysPrintSignatureSetUpList, request);
    }

}
