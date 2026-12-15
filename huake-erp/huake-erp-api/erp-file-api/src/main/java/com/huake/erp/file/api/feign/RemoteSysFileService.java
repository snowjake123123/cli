package com.huake.erp.file.api.feign;


import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.file.api.dto.OssUploadItem;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 文件管理
 *
 * @author 杨海生
 * @since 2025-07-10
 */
@FeignClient(contextId = "remoteSysFileService", value = ServiceNameConstants.FILE_SERVICE, path = ApiUrlConstant.FILES)
public interface RemoteSysFileService {

    /**
     * 批量查询文件信息 忽略租户
     *
     * @param objIds 对象ID列表
     * @return 对象ID与文件信息的映射
     */
    @IgnoreAuth
    @PostMapping("getFileMapByObjIds")
    BaseResult<Map<Long, SysObjFileVo>> getFileMapByObjIds(@RequestBody List<Long> objIds);

    /**
     * 批量关联附件到指定的业务数据
     *
     * @param fileReq 业务附件信息-批量保存入参
     * @param objId   业务主键id
     * @return true or false
     */
    @PostMapping("updateFileRelated")
    BaseResult<Boolean> updateFileRelated(@RequestBody BizFileReq fileReq, @RequestParam("objId") Long objId);

    /**
     * 批量关联附件到指定的业务数据
     *
     * @param fileReq 业务附件信息-批量保存入参
     * @return true or false
     */
    @PostMapping("updateFileRelatedSimple")
    BaseResult<Boolean> updateFileRelatedSimple(@RequestBody BizFileReq fileReq);

    /**
     * 根据外网方位地址批量查询文件
     *
     * @param filePaths 文件路径集合
     * @return #{@link SysFile}
     */
    @PostMapping("getSysFileByFileStoragePaths")
    BaseResult<Set<SysFile>> getSysFileByFileStoragePaths(@RequestBody Set<String> filePaths);

    /**
     * 批量关联附件到指定的业务数据
     *
     * @param fileReqList 业务附件信息-批量保存入参
     * @param objId       业务主键id
     * @return true or false
     */
    @PostMapping("updateFileRelatedList")
    BaseResult<Boolean> updateFileRelatedList(@RequestBody List<BizFileReq> fileReqList, @RequestParam("objId") Long objId);

    /**
     * 通过objId查询附件信息
     *
     * @param objId   关联业务id
     * @param objType 对象类型
     * @return 实例对象
     */
    @GetMapping("queryFilesByObjIdAndType/{objId}/{objType}")
    BaseResult<List<SysFile>> queryFilesByObjIdAndType(@PathVariable("objId") Long objId, @PathVariable("objType") Integer objType);

    /**
     * 获取文件访问URL
     *
     * @param filePath 文件存储路径
     * @return 文件访问URL
     */
    @GetMapping("getFileAccessUrl")
    BaseResult<String> getFileAccessUrl(@RequestParam("filePath") String filePath);

    /**
     * 获取文件流
     *
     * @param filePath OSS对象键或当前文件服务配置的外网访问URL
     * @return 文件流字节数组
     */
    @GetMapping("getFileInputStream")
    BaseResult<byte[]> getFileInputStream(@RequestParam("filePath") String filePath);

    /**
     * 批量查询文件信息（忽略租户限制）
     *
     * @param objIds  对象ID列表
     * @param objType 对象类型
     * @return 对象ID与文件信息的映射
     */
    @IgnoreAuth
    @PostMapping("getFileByObjIdsIgnoreTenant")
    BaseResult<Map<Long, SysObjFileVo>> getFileByObjIdsIgnoreTenant(@RequestBody List<Long> objIds,
                                                                    @RequestParam("objType") Integer objType);

    /**
     * 批量下载文件内容
     * file-service 内部使用并行流下载，提升批量下载性能
     *
     * @param filePaths 文件路径列表
     * @return 文件路径 -> 文件内容字节数组 的映射
     */
    @IgnoreAuth
    @PostMapping("batchGetFileInputStream")
    BaseResult<Map<String, byte[]>> batchGetFileInputStream(@RequestBody List<String> filePaths);

    /**
     * 批量上传文件到 OSS
     * file-service 内部使用并行流上传，提升批量上传性能
     *
     * @param items 上传项列表
     * @return 文件路径 -> 是否成功 的映射
     */
    @PostMapping("batchUploadToOss")
    BaseResult<Map<String, Boolean>> batchUploadToOss(@RequestBody List<OssUploadItem> items);

    /**
     * 批量删除指定类型的文件
     * 同时删除：OSS 物理文件、SysFile 记录、SysFileRelated 关联记录
     *
     * @param objIds  业务对象ID列表
     * @param objType 文件类型
     * @return 删除的文件数量
     */
    @PostMapping("batchDeleteFilesByType")
    BaseResult<Integer> batchDeleteFilesByType(@RequestBody List<Long> objIds,
                                               @RequestParam("objType") Integer objType);

    /**
     * 批量删除 OSS 文件
     * 邮件清理等免鉴权定时任务也会调用，无登录用户上下文，需免鉴权放行
     *
     * @param ossPaths OSS 文件路径列表
     * @return 删除的数量
     */
    @IgnoreAuth
    @PostMapping("batchDeleteOssFiles")
    BaseResult<Integer> batchDeleteOssFiles(@RequestBody List<String> ossPaths);

}
