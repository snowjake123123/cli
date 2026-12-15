package com.huake.erp.system.api.feign;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.api.dto.WmsTransitDisableCheckReqDto;
import com.huake.erp.system.api.dto.WmsTransitDisableCheckRespDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * ERP 调用 WMS 只读门禁事实 Remote。
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@FeignClient(contextId = "remoteWmsInTransitQueryService", value = "${huake.wms.service-name:jh-wms-biz}")
public interface RemoteWmsQueryService {

    /** 查询在途关闭 WMS 事实。 */
    @PostMapping("/internal/wms/v1/in-transit-inventories/disable/check")
    BaseResult<WmsTransitDisableCheckRespDto> checkInTransitDisable(
            @RequestBody WmsTransitDisableCheckReqDto request);

}
