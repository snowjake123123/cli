package com.huake.erp.mail.controller.app;

import com.huake.erp.mail.service.app.MailAccountAppService;
import com.huake.erp.mail.vo.app.resp.AccountDistributeAppRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 移动端单位同事
 *
 * @author heyangyang
 * @since 2024-01-25
 */

@RestController
@RequestMapping(ApiUrlConstant.MAIL_APP + "colleague")
@Api(tags = "移动端单位同事")
public class MailAccountAppController {

    @Resource
    private MailAccountAppService mailAccountAppService;

    /**
     * 分页查询
     *
     * @return
     */
    @GetMapping(value = "distribute")
    @ApiOperation(value = "移动端分发数据获取")
    public BaseResult<List<AccountDistributeAppRespVo>> distribute() {
        return mailAccountAppService.distribute();
    }

}
