package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.mail.api.dto.EmailArchiveMailDto;
import com.huake.erp.mail.api.dto.MailAccountInfoDto;
import com.huake.erp.mail.api.dto.MailNumDto;
import com.huake.erp.mail.api.dto.MyMailsDto;
import com.huake.erp.mail.api.dto.ReceiveMailCountDto;
import com.huake.erp.mail.api.vo.ReceiveMailCountVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 邮件账户信息远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-12
 */
@FeignClient(contextId = "remoteMailAccountInfoService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "account")
public interface RemoteMailAccountInfoService {

    /**
     * 根据分管人ID获取邮箱账号信息
     *
     * @param userId 分管人ID
     * @return 账号信息列表
     */
    @GetMapping("getMailAccountByUserId")
    BaseResult<List<MailAccountInfoDto>> getMailAccountByUserId(@RequestParam("userId") Long userId);

    /**
     * 初始化用户虚拟邮箱账号
     *
     * @param sysUser 用户信息
     */
    @PostMapping("initUserVirtualMailAccount")
    BaseResult<Void> initUserVirtualMailAccount(@RequestBody Object sysUser);

    /**
     * 关闭组织的垃圾邮件开关
     *
     * @param orgId 组织ID
     */
    @PostMapping("closeJunkSwitch")
    BaseResult<Void> closeJunkSwitch(@RequestParam("orgId") Long orgId);

    /**
     * 根据用户ID和账户类型获取邮件账户信息
     *
     * @param userId      用户ID
     * @param accountType 账户类型
     * @return 邮件账户信息
     */
    @GetMapping("getUserMailAccountByType")
    BaseResult<MailAccountInfoDto> getUserMailAccountByType(@RequestParam("userId") Long userId,
                                                            @RequestParam("accountType") Integer accountType);
    /**
     * 根据邮箱地址列表加载邮箱账户信息
     *
     * @param emailList 邮箱地址列表
     * @return 邮箱账户信息列表
     */
    @PostMapping("loadMailAccountInfoByEmails")
    BaseResult<List<MailAccountInfoDto>> loadMailAccountInfoByEmails(@RequestBody List<String> emailList);

    /**
     * 获取账号邮件地址列表
     *
     * @param reqDto 请求参数
     * @return 邮件地址列表
     */
    @PostMapping("getAccountMailList")
    BaseResult<List<String>> getAccountMailList(@RequestBody EmailArchiveMailDto reqDto);

    /**
     * 获取我的邮件数量
     *
     * @param reqDto 请求参数
     * @return 邮件数量
     */
    @PostMapping("getMyMails")
    BaseResult<Integer> getMyMails(@RequestBody MyMailsDto reqDto);

    /**
     * 获取待处理邮件数量
     *
     * @param reqDto 请求参数
     * @return 待处理邮件数量
     */
    @PostMapping("getMailNum")
    BaseResult<Integer> getMailNum(@RequestBody MailNumDto reqDto);

    /**
     * 收件邮件统计
     *
     * @param reqDto 请求参数
     * @return 收件邮件统计结果
     */
    @PostMapping("receiveMailCount")
    BaseResult<List<ReceiveMailCountVo>> receiveMailCount(@RequestBody ReceiveMailCountDto reqDto);
}
