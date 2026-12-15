package com.huake.erp.system.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.api.dto.BrandSignInfoDto;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 品牌信息远程调用接口
 *
 * @author 杨海生
 * @since 2025-7-25
 */
@Api(tags = "品牌信息远程调用接口")
@FeignClient(contextId = "remoteSysBrandService", value = ServiceNameConstants.SYSTEM_SERVICE, path = "/system/brand")
public interface RemoteSysBrandService {

    /**
     * 获取品牌信息
     *
     * @param brandId 品牌ID
     * @return 品牌信息
     */
    @ApiOperation(value = "获取品牌信息")
    @GetMapping("getBrandInfo")
    BaseResult<BrandSignInfoDto> getBrandInfo(@RequestParam("brandId") Long brandId);
}
