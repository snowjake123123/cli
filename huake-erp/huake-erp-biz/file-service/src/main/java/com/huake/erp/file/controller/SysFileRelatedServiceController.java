package com.huake.erp.file.controller;

import com.huake.erp.file.service.PrivateFileGuard;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Collection;

/**
 * 附件关联信息表服务
 *
 * @author 杨海生
 * @since 2025-07-11
 */
@RestController
@RequestMapping(ApiUrlConstant.FILES + "related")
@Api(tags = "附件关联信息表服务")
public class SysFileRelatedServiceController {

    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private PrivateFileGuard privateFileGuard;

    /**
     * 根据业务id集合删除相关文件关联记录
     *
     * @param objIds 业务id集合
     */
    @ApiOperation(value = "根据业务id集合删除相关文件关联记录")
    @PostMapping("deleteFileRelatedByObjIds")
    public BaseResult<Void> deleteFileRelatedByObjIds(@RequestBody Collection<Long> objIds) {
        sysFileRelatedService.deleteFileRelatedByObjIds(objIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 根据业务id集合删除相关文件关联记录
     *
     * @param objIds 业务id集合
     */
    @ApiOperation(value = "根据业务id集合删除相关文件关联记录")
    @PostMapping("deleteFileRelatedByObjIdsAndObjType")
    public BaseResult<Void> deleteFileRelatedByObjIdsAndObjType(@RequestBody Collection<Long> objIds, @RequestParam("objType") Integer objType) {
        privateFileGuard.rejectType(objType);
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(objIds, objType);
        return BaseResult.ofSuccess();
    }
}
