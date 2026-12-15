package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.mail.api.dto.GetRestrictCreateArchivesMailDto;
import com.huake.erp.mail.api.dto.SelectRestrictCreateArchivesDto;
import com.huake.erp.mail.api.dto.MailAccountSettingDto;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Set;

/**
 * 邮件账户设置远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-12
 */
@FeignClient(contextId = "remoteMailAccountSettingService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "setting")
public interface RemoteMailAccountSettingService {

    /**
     * 检查邮件账户是否可以归档
     *
     * @param orgId       组织ID
     * @param fromAddress 发件地址
     * @return 是否可以归档
     */
    @IgnoreAuth
    @PostMapping("mailAccountCanArchives")
    BaseResult<Boolean> mailAccountCanArchives(@RequestParam("orgId") Long orgId,
                                               @RequestParam("fromAddress") String fromAddress);

    /**
     * 根据类型获取邮件设置
     *
     * @param orgId               组织ID
     * @param mailSettingTypeList 邮件设置类型列表
     * @return 邮件设置列表
     */
    @IgnoreAuth
    @PostMapping("getMailSettingByTypes")
    BaseResult<List<MailAccountSettingDto>> getMailSettingByTypes(@RequestParam("orgId") Long orgId,
                                                               @RequestBody List<Integer> mailSettingTypeList);

    /**
     * 根据邮箱账号查询设置
     *
     * @param mailAccountList 邮箱账号列表
     * @return 邮件设置列表
     */
    @PostMapping("queryByMailAccounts")
    BaseResult<List<MailAccountSettingDto>> queryByMailAccounts(@RequestBody Set<String> mailAccountList);

    /**
     * 查询限制创建档案
     *
     * @param reqDto 请求参数
     * @return 统计数量
     */
    @IgnoreAuth
    @PostMapping("selectRestrictCreateArchives")
    BaseResult<Long> selectRestrictCreateArchives(@RequestBody SelectRestrictCreateArchivesDto reqDto);

    /**
     * 获取限制创建档案邮件
     *
     * @param reqDto 请求参数
     * @return 邮件地址列表
     */
    @IgnoreAuth
    @PostMapping("getRestrictCreateArchivesMail")
    BaseResult<List<String>> getRestrictCreateArchivesMail(@RequestBody GetRestrictCreateArchivesMailDto reqDto);
}
