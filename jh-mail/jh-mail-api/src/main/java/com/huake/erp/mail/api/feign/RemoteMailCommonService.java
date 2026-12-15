package com.huake.erp.mail.api.feign;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.vo.resp.BpFollowUpRecordRespVo;
import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordRespVo;
import com.huake.erp.mail.api.vo.MailFromArchivesVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 邮件公共服务远程接口
 *
 * @author 杨海生
 * @since 2025-07-12
 */
@FeignClient(contextId = "remoteMailCommonService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "common")
public interface RemoteMailCommonService {

    /**
     * 处理业务伙伴邮件已读记录
     *
     * @param page 分页数据
     */
    @PostMapping("dealBpMailSeenRecord")
    BaseResult<Page<BpFollowUpRecordRespVo>> dealBpMailSeenRecord(@RequestBody Page<BpFollowUpRecordRespVo> page);

    /**
     * 处理客户邮件已读记录
     *
     * @param records 跟进记录列表
     * @param userId  用户ID
     */
    @PostMapping("dealCrmMailSeenRecord")
    BaseResult<List<CrmFollowUpRecordRespVo>> dealCrmMailSeenRecord(@RequestBody List<CrmFollowUpRecordRespVo> records, @RequestParam("userId") Long userId);

    /**
     * 搜索邮件发件人建档信息
     *
     * @param allFroms    发件人邮箱地址集合
     * @param isCheckTime 是否检查时间
     * @return 邮件发件人建档信息映射
     */
    @PostMapping("searchMailFromArchivesInfo")
    BaseResult<Map<String, MailFromArchivesVo>> searchMailFromArchivesInfo(@RequestBody Set<String> allFroms,
                                                                           @RequestParam("isCheckTime") Boolean isCheckTime);

    /**
     * 搜索邮件发件人供应商建档信息
     *
     * @param allFroms 发件人邮箱地址集合
     * @return 邮件发件人供应商建档信息映射
     */
    @PostMapping("searchMailFromSupplierArchivesInfo")
    BaseResult<Map<String, MailFromArchivesVo>> searchMailFromSupplierArchivesInfo(@RequestBody Set<String> allFroms);

    /**
     * 根据邮件获取邮件昵称信息(mail_recipients_suggest 表中根据邮件查询表明)
     *
     * @param addressList 邮件地址集合
     * @return 邮箱对应的昵称映射
     */
    @PostMapping("searchMailNicknameFromAddress")
    BaseResult<Map<String, String>> searchMailNicknameFromAddress(@RequestBody Set<String> addressList);
}
