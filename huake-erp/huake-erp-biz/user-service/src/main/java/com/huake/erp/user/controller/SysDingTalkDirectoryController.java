package com.huake.erp.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.service.SysDingTalkUserBindingService;
import com.huake.erp.user.vo.req.SysDingTalkMemberPageReqVo;
import com.huake.erp.user.vo.req.SysDingTalkUserBindingReqVo;
import com.huake.erp.user.vo.resp.SysDingTalkMemberPageRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 钉钉通讯录管理接口
 *
 * @author lwk
 * @since 2026-07-22
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "dingtalk/directory")
@Api(tags = "钉钉通讯录管理")
public class SysDingTalkDirectoryController {

    @Resource
    private SysDingTalkUserBindingService userBindingService;

    @PostMapping("sync")
    @SysLog(value = "同步钉钉通讯录", logType = LogEnumType.UPDATE)
    @ApiOperation("触发钉钉通讯录同步")
    public BaseResult<Object> sync() {
        userBindingService.syncManual();
        return BaseResult.ofSuccess();
    }

    @PostMapping("member/page")
    @ApiOperation("分页查询钉钉成员")
    public BaseResult<Page<SysDingTalkMemberPageRespVo>> memberPage(@RequestBody SysDingTalkMemberPageReqVo reqVo) {
        return BaseResult.ofSuccess(userBindingService.memberPage(reqVo));
    }

    @PostMapping("user/binding")
    @SysLog(value = "绑定钉钉用户", logType = LogEnumType.UPDATE)
    @ApiOperation("绑定钉钉成员到久火用户")
    public BaseResult<Object> bind(@RequestBody SysDingTalkUserBindingReqVo reqVo) {
        userBindingService.bind(reqVo);
        return BaseResult.ofSuccess();
    }

    @PostMapping("user/unbind")
    @SysLog(value = "解绑钉钉用户", logType = LogEnumType.UPDATE)
    @ApiOperation("解绑钉钉成员")
    public BaseResult<Object> unbind(@RequestBody List<Long> bindIds) {
        userBindingService.unbind(bindIds);
        return BaseResult.ofSuccess();
    }

    @PostMapping("funnelDingTalkName")
    @ApiOperation("动态漏斗-钉钉用户姓名")
    public BaseResult<Page<DownListVo>> funnelDingTalkName(@RequestBody SysDingTalkMemberPageReqVo reqVo) {
        return BaseResult.ofSuccess(userBindingService.funnelDingTalkName(reqVo));
    }

    @PostMapping("funnelErpUserName")
    @ApiOperation("动态漏斗-久火用户姓名")
    public BaseResult<Page<DownListVo>> funnelErpUserName(@RequestBody SysDingTalkMemberPageReqVo reqVo) {
        return BaseResult.ofSuccess(userBindingService.funnelErpUserName(reqVo));
    }
}
