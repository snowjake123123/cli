package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.mail.api.dto.CountBySendNumDto;
import com.huake.erp.mail.api.dto.SelectMailInfoDto;
import com.huake.erp.mail.api.dto.SendMailCountDto;
import com.huake.erp.mail.api.dto.TotalBySendDto;
import com.huake.erp.mail.api.vo.CountBySendNumVo;
import com.huake.erp.mail.api.vo.SelectMailInfoVo;
import com.huake.erp.mail.api.vo.SendMailCountVo;
import com.huake.erp.mail.api.vo.MailUserMailFromVo;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 邮件发送信息远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-12
 */
@FeignClient(contextId = "remoteMailSendInfoService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "send/info")
public interface RemoteMailSendInfoService {

    /**
     * 根据用户ID列表获取邮件发件人信息（指定时间段）
     *
     * @param reqDto 查询条件
     * @return 邮件发件人信息列表
     */
    @PostMapping("getMailFromByUserIds")
    BaseResult<List<MailUserMailFromVo>> getMailFromByUserIds(@RequestBody CountBySendNumDto reqDto);

    /**
     * 发件数量统计
     *
     * @param reqDto 查询条件
     * @return 发件数量统计结果
     */
    @PostMapping("sendMailCount")
    BaseResult<List<SendMailCountVo>> sendMailCount(@RequestBody SendMailCountDto reqDto);

    /**
     * 查询邮件信息
     *
     * @param reqDto 查询条件
     * @return 邮件信息列表
     */
    @PostMapping("selectMailInfo")
    BaseResult<List<SelectMailInfoVo>> selectMailInfo(@RequestBody SelectMailInfoDto reqDto);

    /**
     * 发件数量统计 (供应链报表)
     *
     * @param reqDto 查询条件
     * @return 发件数量统计结果
     */
    @PostMapping("countBySendNum")
    BaseResult<List<CountBySendNumVo>> countBySendNum(@RequestBody CountBySendNumDto reqDto);

    /**
     * 发件总数统计 (供应链报表)
     *
     * @param reqDto 查询条件
     * @return 发件总数
     */
    @PostMapping("totalBySend")
    BaseResult<Long> totalBySend(@RequestBody TotalBySendDto reqDto);

    /**
     * 定时发送邮件
     */
    @IgnoreAuth
    @PostMapping("sendTimeMails")
    BaseResult<Void> sendTimeMails();
}
