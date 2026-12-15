package com.huake.erp.file.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 系统文件关联服务远程调用接口
 *
 * @author 杨海生
 * @since 2025-07-10
 */
@FeignClient(contextId = "remoteSysFileRelatedService", value = ServiceNameConstants.FILE_SERVICE, path = ApiUrlConstant.FILES + "related")
public interface RemoteSysFileRelatedService {

    /**
     * 根据文件id、objType、objId删除文件关联记录
     */
    @PostMapping("deleteRelatedByIds")
    BaseResult<Void> deleteRelatedByIds(@RequestBody Collection<Long> fileIds,
                                        @RequestParam("objId") Long objId,
                                        @RequestParam("objType") Integer objType);

    /**
     * 根据文件relateIds删除文件关联记录
     */
    @PostMapping("deleteRelatedByRelateIds")
    BaseResult<Void> deleteRelatedByRelateIds(@RequestBody Collection<Long> relateIds);

    /**
     * 根据业务id集合删除相关文件关联记录
     */
    @PostMapping("deleteFileRelatedByObjIds")
    BaseResult<Void> deleteFileRelatedByObjIds(@RequestBody Collection<Long> objIds);

    /**
     * 根据业务id集合删除相关文件关联记录
     */
    @PostMapping("deleteFileRelatedByObjIdsAndObjType")
    BaseResult<Void> deleteFileRelatedByObjIdsAndObjType(@RequestBody Collection<Long> objIds,
                                                         @RequestParam("objType") Integer objType);

    /**
     * 根据文件关联id集合删除文件关联信息
     */
    @PostMapping("deleteRelatedByIdsList")
    BaseResult<Void> deleteRelatedByIds(@RequestBody Collection<Long> relatedIds);

    /**
     * 保存附件和业务关联关系(无需自定义外部文件名称可调用)
     */
    @PostMapping("saveRelatedWithFile")
    BaseResult<Void> saveRelatedWithFile(@RequestBody List<SysFile> sysFiles,
                                         @RequestParam("objType") Integer objType,
                                         @RequestParam("objId") Long objId);

    /**
     * 附件和业务关联(增加外部文件名称)
     */
    @PostMapping("saveFileRelated")
    BaseResult<Void> saveFileRelated(@RequestBody List<SysFileRelated> fileRelateds,
                                     @RequestParam("objType") Integer objType,
                                     @RequestParam("objId") Long objId);

    /**
     * 保存文件关联信息
     */
    @PostMapping("saveFileRelatedList")
    BaseResult<Void> saveFileRelated(@RequestBody List<SysFileRelated> fileRelatedList);

    /**
     * 根据对象ID获取文件关联信息
     */
    @PostMapping("getFileRelatedByObjIds")
    BaseResult<List<SysObjFileVo>> getFileRelatedByObjIds(@RequestBody List<Long> objIds,
                                                          @RequestParam("objType") Integer objType);

    /**
     * 通过objId查询附件信息
     */
    @GetMapping("queryFilesByObjIdAndType/{objId}/{objType}")
    BaseResult<List<SysFile>> queryFilesByObjIdAndType(@PathVariable("objId") Long objId,
                                                       @PathVariable("objType") Integer objType);

    /**
     * 更新主文件
     */
    @PostMapping("updateMainFile")
    BaseResult<Void> updateMainFile(@RequestBody SysFileRelated related);

    /**
     * 查询文件关联主键映射map
     */
    @PostMapping("getFileRelatedIdMap")
    BaseResult<Map<Long, SysFileRelated>> getFileRelatedIdMap(@RequestBody Collection<Long> relatedIds);

    /**
     * 查询id关联的附件
     */
    @GetMapping("getFileRelatedById/{relatedId}")
    BaseResult<SysFileRelated> getFileRelatedById(@PathVariable("relatedId") Long relatedId);

    /**
     * 根据对象IDs和类型获取关联ID列表
     */
    @PostMapping("listRelatedIdsByObjIdsAndObjType")
    BaseResult<List<Long>> listRelatedIdsByObjIdsAndObjType(@RequestBody List<Long> objIds,
                                                            @RequestParam("objType") Integer objType);
}
