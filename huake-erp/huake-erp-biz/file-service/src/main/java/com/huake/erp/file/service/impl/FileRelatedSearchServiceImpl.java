package com.huake.erp.file.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.vo.req.FileOrderReqVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;


/**
 * 文件查询服务接口
 *
 * @author xiaokang
 * @since 2024-09-23
 */
@Service
public class FileRelatedSearchServiceImpl implements IFileRelatedSearchService {

    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysFileRelatedService fileRelatedService;


    /**
     * 通过特定条件查询
     *
     * @param reqVo 查询参数
     * @return #{@link List<BizFileResp>}
     */
    @Override
    public List<BizFileResp> queryFullByFileReq(FileOrderReqVo reqVo) {
        return sysFileService.getBaseMapper().queryFullByFileReq(reqVo);
    }


    /**
     * 通过objId+objType+auxName 查询附件信息
     *
     * @param objId   关联业务id
     * @param objType 对象类型
     * @param auxName 业务附件类型名称
     * @return 实例对象
     */
    @Override
    public List<BizFileResp> getFilesByObjIdAndAuxName(Long objId, Integer objType, String auxName) {
        return sysFileService.getBaseMapper().getFilesByObjIdAndAuxName(objId, objType, auxName);
    }


    /**
     * 通过objId+objType 查询附件关联relatedId信息
     *
     * @param objIds  关联业务ids
     * @param objType 对象类型
     * @return 实例对象
     */
    @Override
    public List<Long> listRelatedIdsByObjIdsAndObjType(List<Long> objIds, Integer objType) {
        return fileRelatedService.listRelatedIdsByObjIdsAndObjType(objIds, objType);
    }


    /**
     * 通过业务id 业务类型查询文件返回信息
     *
     * @param objIds  业务id集合
     * @param objType 业务类型
     * @return 文件返回信息
     */
    public List<BizFileResp> queryFileRespByObj(List<Long> objIds, Integer objType) {
        if (CollUtil.isEmpty(objIds)) {
            return new ArrayList<>();
        }
        List<Integer> objTypes = new ArrayList<>();
        if (Objects.nonNull(objType)) {
            objTypes.add(objType);
        }
        return queryFileResp(objIds, objTypes);
    }


    /**
     * 通过业务id 业务类型查询文件返回信息
     *
     * @param objIds  业务id集合
     * @param objType 业务类型
     * @return 文件返回信息
     */
    public List<BizFileResp> queryFileResp(List<Long> objIds, List<Integer> objType) {
        if (CollUtil.isEmpty(objIds)) {
            return new ArrayList<>();
        }
        return sysFileService.getBaseMapper().queryFileRespByObj(objIds, objType);
    }

    /**
     * 根据文件关联id 查询文件返回信息
     *
     * @param relatedId 业务关联id
     * @return 文件返回信息
     */
    public BaseResult<BizFileResp> getFileResp(Long relatedId) {
        return BaseResult.ofSuccess(sysFileService.getBaseMapper().getFileResp(relatedId));
    }


    /**
     * 查询业务id和业务类型关联的附件
     *
     * @param objId 业务id
     * @return #{@link BizFileResp}
     */
    public List<BizFileResp> getFullFileByObjIdAndObjType(Long objId, Integer objType) {
        return queryFileRespByObj(Lists.newArrayList(objId), objType);
    }

    @Override
    public Page<BizFileResp> getPageFullFileByObjIdAndObjType(Long objId, Integer objType, Integer pageNum, Integer pageSize) {
        // 获取所有数据
        List<BizFileResp> allFiles = queryFileRespByObj(Lists.newArrayList(objId), objType);

        // 计算起始索引和结束索引
        long startIndex = (pageNum - 1) * pageSize;
        long endIndex = Math.min(startIndex + pageSize, allFiles.size());

        // 检查起始索引是否超出范围
        if (startIndex >= allFiles.size()) {
            return new Page<>(pageNum, pageSize, allFiles.size());
        }

        // 截取当前页的数据
        List<BizFileResp> currentPageFiles = allFiles.subList((int) startIndex, (int) endIndex);

        // 创建 Page 对象并设置相关信息
        Page<BizFileResp> page = new Page<>(pageNum, pageSize, allFiles.size());
        page.setRecords(currentPageFiles);

        return page;
    }


    /**
     * 查询业务id关联的附件
     *
     * @param objId 业务id
     * @return #{@link BizFileResp}
     */
    public List<BizFileResp> getFullFileByObjId(Long objId) {
        return queryFileRespByObj(Lists.newArrayList(objId), null);
    }


    /**
     * 通过关联id查询附件信息
     *
     * @param relatedIds 业务关联id
     * @return #{@link BizFileResp}
     */
    @Override
    public List<BizFileResp> getFullFileByRelatedIds(Collection<Long> relatedIds) {
        if (CollUtil.isEmpty(relatedIds)) {
            return new ArrayList<>();
        }
        return sysFileService.getBaseMapper().getFullFileByRelatedIds(relatedIds);
    }


    /**
     * 查询业务id集合关联的附件
     *
     * @param objId   业务id集合
     * @param objType 业务类型
     * @return objId对应文件信息映射
     */
    public Map<Long, List<BizFileResp>> getFullFileMapByObjId(List<Long> objId, Integer objType) {
        Map<Long, List<BizFileResp>> result = new HashMap<>();
        List<BizFileResp> fileResps = queryFileRespByObj(objId, objType);
        for (BizFileResp fileResp : fileResps) {
            Long id = fileResp.getObjId();
            if (result.containsKey(id)) {
                result.get(id).add(fileResp);
            } else {
                List<BizFileResp> list = new ArrayList<>();
                list.add(fileResp);
                result.put(id, list);
            }
        }
        return result;
    }


    /**
     * 查询业务id关联的附件
     *
     * @param objId 业务id
     * @return #{@link SysFileRelated}
     */
    @Override
    public List<SysFileRelated> getFileRelatedByObjId(Long objId) {
        return fileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>().eq(SysFileRelated::getObjId, objId));
    }


    /**
     * 查询id关联的附件
     *
     * @param relatedId 关联id
     * @return #{@link SysFileRelated}
     */
    public SysFileRelated getFileRelatedById(Long relatedId) {
        return fileRelatedService.getFileRelatedById(relatedId);
    }


    /**
     * 查询文件关联主键映射map
     *
     * @param relatedIds 关联ids
     * @return #{@link Map}
     */
    @Override
    public Map<Long, SysFileRelated> getFileRelatedIdMap(Collection<Long> relatedIds) {
        return fileRelatedService.getFileRelatedIdMap(relatedIds);
    }

    @Override
    public Long getFileCountByObjectId(Long objId, Integer objType) {
        return fileRelatedService.count(new LambdaQueryWrapper<SysFileRelated>().eq(SysFileRelated::getObjId, objId)
                .eq(SysFileRelated::getObjType, objType));
    }

}
