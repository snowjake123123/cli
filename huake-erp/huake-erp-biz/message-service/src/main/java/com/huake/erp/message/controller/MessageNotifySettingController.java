package com.huake.erp.message.controller;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.message.service.MessageNotifySettingService;
import com.huake.erp.message.vo.NotifyBadgeUpdateReq;
import com.huake.erp.message.vo.NotifyGroupUpdateReq;
import com.huake.erp.message.vo.NotifyItemUpdateReq;
import com.huake.erp.message.vo.NotifySettingVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 消息通知配置（消息管理“通知配置”页签）
 *
 * @author kian
 * @since 2026-10-27
 */
@RestController
@RequestMapping(ApiUrlConstant.MESSAGE + "notify")
@Api(tags = "消息通知配置")
public class MessageNotifySettingController {

    @Resource
    private MessageNotifySettingService messageNotifySettingService;

    /**
     * 当前用户在当前组织下的通知配置
     *
     * @return 分组配置与显示未读数字
     */
    @GetMapping("setting")
    @ApiOperation(value = "查询通知配置")
    public BaseResult<NotifySettingVo> getSetting() {
        return BaseResult.ofSuccess(messageNotifySettingService.getSetting(SecurityUtil.getUser()));
    }

    /**
     * 修改单个配置项的接收提醒开关
     *
     * @param req 配置项与开关
     * @return 是否成功
     */
    @PostMapping("setting/item")
    @SysLog(value = "修改消息接收提醒", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "修改接收提醒开关")
    public BaseResult<Boolean> updateItem(@Validated @RequestBody NotifyItemUpdateReq req) {
        messageNotifySettingService.updateItem(SecurityUtil.getUser(), req.getItemCode(), req.getEnabled());
        return BaseResult.ofSuccess(true);
    }

    /**
     * 整组（一级模块）开启或关闭接收提醒，必选项不受影响
     *
     * @param req 一级模块与开关
     * @return 是否成功
     */
    @PostMapping("setting/group")
    @SysLog(value = "整组修改消息接收提醒", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "整组修改接收提醒开关")
    public BaseResult<Boolean> updateGroup(@Validated @RequestBody NotifyGroupUpdateReq req) {
        messageNotifySettingService.updateGroup(SecurityUtil.getUser(), req.getGroupCode(), req.getEnabled());
        return BaseResult.ofSuccess(true);
    }

    /**
     * 修改“显示未读数字”
     *
     * @param req 是否显示
     * @return 是否成功
     */
    @PostMapping("setting/badge")
    @SysLog(value = "修改显示未读数字", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "修改显示未读数字")
    public BaseResult<Boolean> updateBadge(@Validated @RequestBody NotifyBadgeUpdateReq req) {
        messageNotifySettingService.updateBadge(SecurityUtil.getUser(), req.getShowUnreadBadge());
        return BaseResult.ofSuccess(true);
    }

    /**
     * 恢复默认
     *
     * @return 是否成功
     */
    @PostMapping("setting/reset")
    @SysLog(value = "恢复默认通知配置", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "恢复默认通知配置")
    public BaseResult<Boolean> reset() {
        messageNotifySettingService.reset(SecurityUtil.getUser());
        return BaseResult.ofSuccess(true);
    }

    /**
     * 页眉是否显示未读数字
     *
     * @return 是否显示
     */
    @GetMapping("badge")
    @ApiOperation(value = "查询是否显示未读数字")
    public BaseResult<Boolean> getBadge() {
        return BaseResult.ofSuccess(messageNotifySettingService.getShowUnreadBadge(SecurityUtil.getUser()));
    }
}
