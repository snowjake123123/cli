package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.mail.api.dto.CountByReceivedNumDto;
import com.huake.erp.mail.api.dto.CountByReplyNumDto;
import com.huake.erp.mail.api.dto.MailResponseRateDto;
import com.huake.erp.mail.api.vo.CountByReceivedNumVo;
import com.huake.erp.mail.api.vo.MailResponseRateVo;
import com.huake.erp.mail.api.vo.receive.MailDetailDto;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Set;

/**
 * 邮件接收信息远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-12
 */
@FeignClient(contextId = "remoteMailReceiveInfoService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "receive/info")
public interface RemoteMailReceiveInfoService {

    /**
     * 清理邮件
     *
     * @param tenantId 租户ID
     */
    @PostMapping("cleanMail")
    BaseResult<Void> cleanMail(@RequestParam("tenantId") Long tenantId);

    /**
     * 根据邮件ID删除邮件
     *
     * @param mailIds 邮件ID集合
     * @param force   是否强制删除
     */
    @PostMapping("deleteByMailIds")
    BaseResult<Void> deleteByMailIds(@RequestBody Set<Long> mailIds, @RequestParam("force") Boolean force);

    /**
     * 清理垃圾邮件
     */
    @IgnoreAuth
    @PostMapping("cleanJunkMails")
    BaseResult<Void> cleanJunkMails();

    /**
     * 根据邮件ID检查邮件接收信息
     *
     * @param mailId 邮件ID
     * @return 邮件接收信息
     */
    @GetMapping("checkMailReceiveInfoById/{mailId}")
    BaseResult<MailDetailDto> checkMailReceiveInfoById(@PathVariable("mailId") Long mailId);

    /**
     * 收件数量统计
     *
     * @param reqDto 统计请求参数
     * @return 收件数量统计结果
     */
    @PostMapping("countByReceivedNum")
    BaseResult<List<CountByReceivedNumVo>> countByReceivedNum(@RequestBody CountByReceivedNumDto reqDto);

    /**
     * 邮件回复率统计
     *
     * @param reqDto 统计请求参数
     * @return 邮件回复率统计结果
     */
    @PostMapping("mailResponseRate")
    BaseResult<List<MailResponseRateVo>> mailResponseRate(@RequestBody MailResponseRateDto reqDto);

    /**
     * 回复数量统计
     *
     * @param reqDto 统计请求参数
     * @return 回复数量统计结果
     */
    @PostMapping("countByReplyNum")
    BaseResult<List<DownListVo>> countByReplyNum(@RequestBody CountByReplyNumDto reqDto);
}
