package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.mail.api.vo.MailUserMailFromVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.api.vo.receive.MailDetailDto;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 邮件接收记录远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-12
 */
@FeignClient(contextId = "remoteMailReceiveRecordService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "receive/record")
public interface RemoteMailReceiveRecordService {

    /**
     * 根据邮件信息查询详情
     *
     * @param mailVo           邮件信息（包含邮件ID和分发类型）
     * @param updateSeenStatus 是否更新已读状态
     * @return 邮件详情
     */
    @PostMapping("queryDetailByMailId")
    BaseResult<MailDetailDto> queryDetailByMailId(@RequestBody MailVo mailVo,
                                                 @RequestParam("updateSeenStatus") Boolean updateSeenStatus);

    /**
     * 回收邮件
     *
     * @param receiveMailIds 收件邮件ID列表
     */
    @PostMapping("recycle")
    BaseResult<Void> recycle(@RequestBody List<MailVo> receiveMailIds);

    /**
     * 批量标记邮件
     *
     * @param markVo 标记信息
     */
    @PostMapping("batchFlagMail")
    BaseResult<Void> batchFlagMail(@RequestBody Object markVo);

    /**
     * 根据用户ID列表获取邮件发件人信息
     *
     * @param userIds 用户ID列表
     * @param orgId   组织ID
     * @return 邮件发件人信息列表
     */
    @PostMapping("getMailFromByUserIds")
    BaseResult<List<MailUserMailFromVo>> getMailFromByUserIds(@RequestBody List<Long> userIds,
                                                              @RequestParam("orgId") Long orgId);
}
