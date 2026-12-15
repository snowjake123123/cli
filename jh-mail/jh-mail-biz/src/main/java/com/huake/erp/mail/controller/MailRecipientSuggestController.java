package com.huake.erp.mail.controller;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.service.MailAccountInfoService;
import com.huake.erp.mail.service.MailRecipientsSuggestService;
import com.huake.erp.mail.vo.MailRecipientSuggestQuery;
import com.huake.erp.mail.vo.MailRecipientSuggestVO;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 邮件收件人智能联想 控制器
 *
 * @author 杨海生
 * @since 2026-02-10
 */
@Api(tags = "邮件收件人智能联想")
@RestController
@RequestMapping("/mail/recipient-suggest")
public class MailRecipientSuggestController {

    @Resource
    private MailRecipientsSuggestService mailRecipientsSuggestService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @ApiOperation("收件人智能联想查询")
    @PostMapping("/list")
    public BaseResult<List<MailRecipientSuggestVO>> suggestRecipients(@RequestBody MailRecipientSuggestQuery query) {
        Long userId = SecurityUtil.getCurrentUserId();
        //根据自己分管的邮箱账号
        List<Long> accountIds = mailAccountInfoService.getAccountIdsByUserId(userId);

        if (CollUtil.isEmpty(accountIds)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }

        // 构建查询参数
        List<MailRecipientSuggestVO> result = mailRecipientsSuggestService.suggestRecipients(
                accountIds,
                query.getKeyword(),
                query.getLimit()
        );
        return BaseResult.ofSuccess(result);
    }

    @PostMapping("migrate")
    @ApiOperation(value = "迁移历史联系人数据", notes = "异步执行")
    public BaseResult<String> migrateToRecipientSuggest(
            @RequestParam(value = "batchSize", defaultValue = "500") Integer batchSize,
            @RequestParam(value = "threadCount", defaultValue = "20") Integer threadCount) {
        SecurityUserInfo user = SecurityUtil.getUser();
        CompletableFuture.runAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                mailRecipientsSuggestService.migrateToRecipientSuggest(batchSize, threadCount);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
        return BaseResult.ofSuccess("迁移任务已提交，请查看日志关注进度");
    }
}
