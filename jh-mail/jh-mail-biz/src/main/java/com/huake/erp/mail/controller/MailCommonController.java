package com.huake.erp.mail.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.vo.resp.BpFollowUpRecordRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordRespVo;
import com.huake.erp.mail.api.vo.MailFromArchivesVo;
import com.huake.erp.mail.service.MailCommonService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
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
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 邮件公共服务控制器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "common")
@Api(tags = "邮件公共服务")
public class MailCommonController {

    @Resource
    private MailCommonService mailCommonService;

    /**
     * 处理业务伙伴邮件已读记录
     *
     * @param page 分页数据
     */
    @PostMapping("dealBpMailSeenRecord")
    @ApiOperation(value = "处理业务伙伴邮件已读记录")
    public BaseResult<Page<BpFollowUpRecordRespVo>> dealBpMailSeenRecord(@RequestBody Page<BpFollowUpRecordRespVo> page) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(mailCommonService.dealBpMailSeenRecord(page, user));
    }

    /**
     * 处理客户邮件已读记录
     *
     * @param records 跟进记录列表
     * @param userId  用户ID
     */
    @PostMapping("dealCrmMailSeenRecord")
    @ApiOperation(value = "处理客户邮件已读记录")
    public BaseResult<List<CrmFollowUpRecordRespVo>> dealCrmMailSeenRecord(@RequestBody List<CrmFollowUpRecordRespVo> records,
                                                                           @RequestParam("userId") Long userId) {
        mailCommonService.dealCrmMailSeenRecord(records, userId);
        return BaseResult.ofSuccess(records);
    }

    /**
     * 搜索邮件发件人建档信息
     *
     * @param allFroms    发件人邮箱地址集合
     * @param isCheckTime 是否检查时间
     * @return 邮件发件人建档信息映射
     */
    @PostMapping("searchMailFromArchivesInfo")
    @ApiOperation(value = "搜索邮件发件人建档信息")
    public BaseResult<Map<String, MailFromArchivesVo>> searchMailFromArchivesInfo(@RequestBody Set<String> allFroms,
                                                                                  @RequestParam("isCheckTime") Boolean isCheckTime) {
        return BaseResult.ofSuccess(mailCommonService.searchMailFromArchivesInfo(allFroms, isCheckTime));
    }

    /**
     * 搜索邮件发件人供应商建档信息
     *
     * @param allFroms 发件人邮箱地址集合
     * @return 邮件发件人供应商建档信息映射
     */
    @PostMapping("searchMailFromSupplierArchivesInfo")
    @ApiOperation(value = "搜索邮件发件人供应商建档信息")
    public BaseResult<Map<String, MailFromArchivesVo>> searchMailFromSupplierArchivesInfo(@RequestBody Set<String> allFroms) {
        return BaseResult.ofSuccess(mailCommonService.searchMailFromSupplierArchivesInfo(allFroms));
    }

    /**
     * 根据邮件获取邮件昵称信息(mail_recipients_suggest 表中根据邮件查询表明)
     *
     * @param addressList 邮件地址集合
     * @return 邮件昵称映射
     */
    @PostMapping("searchMailNicknameFromAddress")
    @ApiOperation(value = "根据邮件获取邮件昵称信息")
    public BaseResult<Map<String, String>> searchMailNicknameFromAddress(@RequestBody Set<String> addressList) {
        return BaseResult.ofSuccess(mailCommonService.searchMailNicknameFromAddress(addressList));
    }
}
