package com.huake.erp.system.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.req.SysContactVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Set;

/**
 * 获取系统联系人信息远程服务接口
 *
 * @author 杨海生
 * @since  2025-07-11
 */
@FeignClient(contextId = "remoteSysContactService", value = ServiceNameConstants.SYSTEM_SERVICE, path = ApiUrlConstant.SYSTEM + "contact")
public interface RemoteSysContactService {

    /**
     * 获取所有租户联系人邮箱
     *
     * @return 联系人邮箱集合
     */
    @GetMapping("getAllTenContactMails")
    BaseResult<Set<String>> getAllTenContactMails();

    /**
     * 根据常用邮箱及类型查询联系人信息
     *
     * @param mailList 常用邮箱集合
     * @return 符合条件的联系人信息
     */
    @PostMapping("searchContactByMails")
    BaseResult<List<SysContact>> searchContactByMails(@RequestBody Set<String> mailList);

    /**
     * 通过模块id集合查询联系人列表
     *
     * @param moduleIds 模块ids
     * @return 实例对象列表
     */
    @PostMapping("getContactsByModuleIds")
    BaseResult<List<SysContactVo>> getContactsByModuleIds(@RequestBody List<Long> moduleIds);

    /**
     * 根据常用邮箱及类型查询联系人信息
     *
     * @param mailSuffixList 常用邮箱尾缀集合
     * @return 符合条件的联系人信息
     */
    @PostMapping("searchContactByMailDomain")
    BaseResult<List<SysContact>> searchContactByMailDomain(@RequestBody List<String> mailSuffixList);

    /**
     * 通过常用|备用邮箱账号获取联系人信息
     *
     * @param mailAddress 常用|备用邮箱账号集合
     * @return 联系人信息
     */
    @PostMapping("get/contact/address")
    BaseResult<List<SysContact>> getContactByMailAddress(@RequestBody Set<String> mailAddress);

}
