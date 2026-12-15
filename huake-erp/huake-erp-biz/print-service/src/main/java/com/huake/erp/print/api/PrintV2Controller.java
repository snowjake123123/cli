package com.huake.erp.print.api;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.print.api.vo.PrintPreviewReqVo;
import com.huake.erp.print.api.vo.PrintTicketReqVo;
import com.huake.erp.print.api.vo.PrintUrlRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 新版打印（浏览器调，经网关，ERP 登录 Token）
 *
 * @author kian
 * @since 2026-11-02
 */
@Api(tags = "新版打印")
@RestController
@RequestMapping("/biz/print-v2")
public class PrintV2Controller {

    @Resource
    private PrintV2Service printV2Service;

    /**
     * 新版打印：打印预览（一张）或批量打印（多张）
     *
     * @param req 打印方式、单据、标题
     * @return 带票据的预览地址（新标签页打开）
     */
    @ApiOperation("新版打印（打印预览 / 批量打印）：返回带票据的预览地址")
    @PostMapping("/preview")
    public BaseResult<PrintUrlRespVo> preview(@RequestBody @Validated PrintPreviewReqVo req) {
        PrintUrlRespVo vo = new PrintUrlRespVo();
        vo.setUrl(printV2Service.preview(req));
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 进入 ql-print 页面（模板库、设计器）
     *
     * @param req 要去的 ql-print 页面
     * @return 带票据的地址
     */
    @ApiOperation("进入 ql-print 页面：返回带一次性票据的地址")
    @PostMapping("/ticket")
    public BaseResult<PrintUrlRespVo> ticket(@RequestBody @Validated PrintTicketReqVo req) {
        PrintUrlRespVo vo = new PrintUrlRespVo();
        vo.setUrl(printV2Service.ticket(req.getNext()));
        return BaseResult.ofSuccess(vo);
    }
}
