package com.huake.erp.file.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 文件关联查询服务远程调用接口
 *
 * @author 杨海生
 * @since 2025-07-11
 */
@FeignClient(contextId = "remoteFileRelatedSearchService", value = ServiceNameConstants.FILE_SERVICE, path = ApiUrlConstant.FILES + "related/search")
public interface RemoteFileRelatedSearchService {

    /**
     * 查询业务id关联的附件
     */
    @IgnoreAuth
    @GetMapping("getFullFileByObjId/{objId}")
    BaseResult<List<BizFileResp>> getFullFileByObjId(@PathVariable("objId") Long objId);

    /**
     * 通过objId+objType 查询附件关联relatedId信息
     */
    @IgnoreAuth
    @PostMapping("listRelatedIdsByObjIdsAndObjType")
    BaseResult<List<Long>> listRelatedIdsByObjIdsAndObjType(@RequestBody List<Long> objIds, @RequestParam("objType") Integer objType);

}
