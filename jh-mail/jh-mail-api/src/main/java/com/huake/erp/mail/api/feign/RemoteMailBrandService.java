package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.mail.api.dto.MailBrandDto;
import com.huake.erp.mail.api.dto.SaveBatchMailBrandOrgDto;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 邮件品牌远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-12
 */
@FeignClient(contextId = "remoteMailBrandService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "brand")
public interface RemoteMailBrandService {

    /**
     * 根据品牌ID获取邮件品牌信息
     *
     * @param brandId 品牌ID
     * @return 邮件品牌信息
     */
    @GetMapping("getMailBrand")
    @IgnoreAuth
    BaseResult<MailBrandDto> getMailBrand(@RequestParam("brandId") Long brandId);

    /**
     * 批量保存邮箱品牌
     *
     * @param reqDto 请求参数
     * @return 保存结果
     */
    @PostMapping("saveBatchMailBrandOrg")
    BaseResult<Integer> saveBatchMailBrandOrg(@RequestBody SaveBatchMailBrandOrgDto reqDto);
}
