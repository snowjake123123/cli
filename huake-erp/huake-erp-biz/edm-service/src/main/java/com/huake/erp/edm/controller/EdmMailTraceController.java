package com.huake.erp.edm.controller;


import com.huake.erp.edm.service.EdmMailTraceService;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmMailTrace;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * EDM 邮件追踪
 *
 * @author xiaokang
 * @since 2024-07-17
 */
@RestController
@RequestMapping(ApiUrlConstant.EDM_MAIL + "trace")
@Api(tags = "EDM邮件追踪")
public class EdmMailTraceController {

    @Resource
    private EdmMailTraceService edmMailTraceService;


    /**
     * 保存邮件追踪记录
     *
     * @param mailId 邮件的唯一标识符
     */
    @IgnoreAuth
    @GetMapping("")
    @ApiOperation(value = "保存邮件追踪记录")
    public String traceRecord(@RequestParam("mailId") Long mailId, HttpServletRequest request) {
        return edmMailTraceService.traceRecord(mailId, request);
    }


    /**
     * 查询edm邮件追踪记录
     *
     * @param sendId 邮件的唯一标识符
     */
    @GetMapping("get/{sendId}")
    @ApiOperation(value = "查询edm邮件追踪记录")
    public BaseResult<List<EdmMailTrace>> getRecord(@PathVariable("sendId") Long sendId) {
        return BaseResult.ofSuccess(edmMailTraceService.getRecordBySendId(sendId));
    }


}
