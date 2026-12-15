package com.huake.erp.mail.controller;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.mail.entity.MailReadStatus;
import com.huake.erp.mail.enums.MailReadTraceStatusEnum;
import com.huake.erp.mail.service.MailReadStatusService;
import com.huake.erp.mail.vo.read.MailReadStatusVo;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Locale;

/**
 * 邮件读信状态追踪控制器
 *
 * @author 杨海生
 * @since 2026-01-29
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "read-status")
@Api(tags = "邮件读信状态追踪")
public class MailReadStatusController {

    @Resource
    private MailReadStatusService mailReadStatusService;

    @Resource
    private MessageSource messageSource;

    // 1x1 透明 GIF 图片二进制数据
    private static final byte[] TRANSPARENT_GIF = {
            (byte) 0x47, (byte) 0x49, (byte) 0x46, (byte) 0x38, (byte) 0x39, (byte) 0x61,
            (byte) 0x01, (byte) 0x00, (byte) 0x01, (byte) 0x00, (byte) 0x80, (byte) 0x00,
            (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00,
            (byte) 0x00, (byte) 0x21, (byte) 0xf9, (byte) 0x04, (byte) 0x01, (byte) 0x00,
            (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x2c, (byte) 0x00, (byte) 0x00,
            (byte) 0x00, (byte) 0x00, (byte) 0x01, (byte) 0x00, (byte) 0x01, (byte) 0x00,
            (byte) 0x00, (byte) 0x02, (byte) 0x02, (byte) 0x44, (byte) 0x01, (byte) 0x00,
            (byte) 0x3b
    };

    /**
     * 记录收件人已读（追踪像素回调）
     * 返回 1x1 透明 GIF 图片
     * GET /mail/read-status/logo.png?v={id}
     *
     * @param id MailReadStatus的主键id（通过参数v传递）
     */
    @IgnoreAuth
    @GetMapping("/trace/logo.png")
    @ApiOperation(value = "记录收件人已读")
    public void traceRead(@RequestParam("v") Long id, HttpServletResponse response) throws IOException {
        // 1. 标记为已读
        mailReadStatusService.markAsReadById(id);

        // 2. 返回透明 GIF
        response.setContentType("image/gif");
        try (OutputStream os = response.getOutputStream()) {
            os.write(TRANSPARENT_GIF);
            os.flush();
        }
    }

    /**
     * 根据邮件ID查询读信状态列表
     *
     * @param mailId 邮件ID
     * @return 读信状态列表
     */
    @GetMapping("/list/{mailId}")
    @ApiOperation(value = "根据邮件ID查询读信状态列表")
    public BaseResult<List<MailReadStatusVo>> getReadStatusList(@PathVariable("mailId") Long mailId) {
        List<MailReadStatus> statusList = mailReadStatusService.getReadStatusByMailId(mailId);
        Locale locale = UserLocaleContextHolder.getLocale();
        List<MailReadStatusVo> voList = statusList.stream().map(entity -> {
            MailReadStatusVo vo = BeanUtil.copyProperties(entity, MailReadStatusVo.class);
            // 将状态码转换为国际化描述
            MailReadTraceStatusEnum statusEnum = MailReadTraceStatusEnum.getByCode(entity.getStatus());
            if (statusEnum != null) {
                String i18nKey = String.valueOf(statusEnum.getI18nCode());
                String statusDesc = messageSource.getMessage(i18nKey, null, statusEnum.getDescription(), locale);
                vo.setStatus(statusDesc);
            }
            return vo;
        }).toList();
        return BaseResult.ofSuccess(voList);
    }
}
