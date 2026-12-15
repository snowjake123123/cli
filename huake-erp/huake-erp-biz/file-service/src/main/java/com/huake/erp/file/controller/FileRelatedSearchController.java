package com.huake.erp.file.controller;

import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 文件关联查询
 *
 * @author 杨海生
 * @since 2025-07-11
 */
@RestController
@RequestMapping(ApiUrlConstant.FILES + "related/search")
@Api(tags = "文件关联查询")
public class FileRelatedSearchController {

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 查询业务id关联的附件
     *
     * @param objId 业务id
     * @return {@link com.huake.erp.model.system.entity.SysFile}
     */
    @IgnoreAuth
    @ApiOperation(value = "查询业务id关联的附件")
    @GetMapping("getFullFileByObjId/{objId}")
    public BaseResult<List<BizFileResp>> getFullFileByObjId(@PathVariable("objId") Long objId) {
        return BaseResult.ofSuccess(fileRelatedSearchService.getFullFileByObjId(objId));
    }

    /**
     * 通过objId+objType 查询附件关联relatedId信息
     *
     * @param objIds  关联业务ids
     * @param objType 对象类型
     * @return 实例对象
     */
    @IgnoreAuth
    @ApiOperation(value = "通过objId+objType 查询附件关联relatedId信息")
    @PostMapping("listRelatedIdsByObjIdsAndObjType")
    public BaseResult<List<Long>> listRelatedIdsByObjIdsAndObjType(@RequestBody List<Long> objIds, @RequestParam("objType") Integer objType) {
        return BaseResult.ofSuccess(fileRelatedSearchService.listRelatedIdsByObjIdsAndObjType(objIds, objType));
    }
}
