package com.huake.erp.common.controller;

import com.huake.erp.common.service.BusinessMailAddressTipService;
import com.huake.erp.common.service.BusinessMailTipService;
import com.huake.erp.common.vo.BusinessMailTipAddressResultVo;
import com.huake.erp.common.vo.BusinessMailTipResultVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * 邮件提示管理
 *
 * @author xiaokang
 * @since 2024-10-29
 */

@RestController
@Api(tags = "邮件提示管理")
@RequestMapping(ApiUrlConstant.BIZ + "mail/tip")
public class BusinessMailTipController {

    @Resource
    private BusinessMailTipService mailTipService;
    @Resource
    private BusinessMailAddressTipService mailAddressTipService;


    /**
     * 邮件建档提示
     *
     * @param mailList 邮件地址集合
     * @return #{@link BusinessMailTipResultVo}
     */
    @PostMapping("")
    @ApiOperation("邮件建档提示")
    public BaseResult<BusinessMailTipResultVo> getMailTip(@RequestBody Set<String> mailList) {
        return BaseResult.ofSuccess(mailTipService.getMailTip(mailList));
    }

    /**
     * 发件人、收件人 邮箱建档提示
     *
     * @param mailList 批量邮箱列表
     * @return 提示信息
     */
    @PostMapping("address")
    @ApiOperation("发件人、收件人 邮箱建档提示")
    public BaseResult<List<BusinessMailTipAddressResultVo>> getMailTipAddress(@RequestBody Set<String> mailList) {
        return BaseResult.ofSuccess(mailAddressTipService.getMailTipAddress(mailList));
    }

}
