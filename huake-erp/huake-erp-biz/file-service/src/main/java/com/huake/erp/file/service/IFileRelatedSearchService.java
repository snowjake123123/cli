package com.huake.erp.file.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.vo.req.FileOrderReqVo;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 文件查询服务接口
 *
 * @author xiaokang
 * @since 2024-09-23
 */
public interface IFileRelatedSearchService {

    /**
     * 通过特定条件查询
     *
     * @param reqVo 查询参数
     * @return #{@link List<BizFileResp>}
     */
    List<BizFileResp> queryFullByFileReq(FileOrderReqVo reqVo);


    /**
     * 通过objId+objType+auxName 查询附件信息
     *
     * @param objId   关联业务id
     * @param objType 对象类型
     * @param auxName 业务附件类型名称
     * @return 实例对象
     */
    List<BizFileResp> getFilesByObjIdAndAuxName(Long objId, Integer objType, String auxName);

    /**
     * 通过objId+objType 查询附件id信息
     *
     * @param objIds  关联业务ids
     * @param objType 对象类型
     * @return 实例对象
     */
    List<Long> listRelatedIdsByObjIdsAndObjType(List<Long> objIds, Integer objType);

    /**
     * 通过业务id 业务类型查询文件返回信息
     *
     * @param objIds  业务id集合
     * @param objType 业务类型
     * @return 文件返回信息
     */
    List<BizFileResp> queryFileRespByObj(List<Long> objIds, Integer objType);


    /**
     * 通过业务id 业务类型查询文件返回信息
     *
     * @param objIds  业务id集合
     * @param objType 业务类型
     * @return 文件返回信息
     */
    List<BizFileResp> queryFileResp(List<Long> objIds, List<Integer> objType);


    /**
     * 根据文件关联id 查询文件返回信息
     *
     * @param relatedId 业务关联id
     * @return 文件返回信息
     */
    BaseResult<BizFileResp> getFileResp(Long relatedId);


    /**
     * 查询业务id和业务类型关联的附件
     *
     * @param objId 业务id
     * @return #{@link BizFileResp}
     */
    List<BizFileResp> getFullFileByObjIdAndObjType(Long objId, Integer objType);

    /**
     * 查询业务id和业务类型关联的附件
     *
     * @param objId 业务id
     * @return #{@link BizFileResp}
     */
    Page<BizFileResp> getPageFullFileByObjIdAndObjType(Long objId, Integer objType, Integer pageNum, Integer pageSize);

    /**
     * 查询业务id关联的附件
     *
     * @param objId 业务id
     * @return #{@link BizFileResp}
     */
    List<BizFileResp> getFullFileByObjId(Long objId);


    /**
     * 通过关联id查询附件信息
     *
     * @param relatedIds 业务关联id
     * @return #{@link BizFileResp}
     */
    List<BizFileResp> getFullFileByRelatedIds(Collection<Long> relatedIds);


    /**
     * 查询业务id集合关联的附件
     *
     * @param objId   业务id集合
     * @param objType 业务类型
     * @return objId对应文件信息映射
     */
    Map<Long, List<BizFileResp>> getFullFileMapByObjId(List<Long> objId, Integer objType);


    // ###################################################################

    /**
     * 查询业务id关联的附件
     *
     * @param objId 业务id
     * @return #{@link SysFileRelated}
     */
    List<SysFileRelated> getFileRelatedByObjId(Long objId);


    /**
     * 查询id关联的附件
     *
     * @param relatedId 关联id
     * @return #{@link SysFileRelated}
     */
    SysFileRelated getFileRelatedById(Long relatedId);

    /**
     * 查询文件关联主键映射map
     *
     * @param relatedIds 附件ids
     * @return Map
     */
    Map<Long, SysFileRelated> getFileRelatedIdMap(Collection<Long> relatedIds);


    Long getFileCountByObjectId(Long objectId, Integer objType);
}
