package com.huake.erp.file.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 附件关联信息表(SysFileRelated)表数据库访问层
 *
 * @author sunxk
 * @since 2023-11-20
 */
@Mapper
public interface SysFileRelatedMapper extends JhBaseMapper<SysFileRelated> {

    /**
     * 锁定指定文件在所有租户及组织中的引用名称，不修改关联归属。
     *
     * @param fileId 待修复文件 ID
     * @return 已锁定引用的 ID 与显示名称
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysFileRelated> lockHistoryRepairNames(@Param("fileId") Long fileId);

    /**
     * 批量更新指定文件已锁定引用的异常显示名称。
     *
     * @param rows 待更新的引用名称
     * @param fileId 待修复文件 ID
     * @return 匹配记录数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateHistoryRepairNames(@Param("rows") List<SysFileRelated> rows, @Param("fileId") Long fileId);

    /**
     * 批量查询文件id信息 忽略租户
     *
     * @param objIds objIds
     * @return #{@link SysFile}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysObjFileVo> getFileRelatedByObjIds(@Param("objIds") List<Long> objIds, @Param("objType") Integer objType);


    /**
     * 根据文件ID集合删除相关文件关联记录
     *
     * @param fileIds 文件ID集合
     * @return 删除成功数量
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteRelatedByFileIdsAndObj(@Param("fileIds") Collection<Long> fileIds, @Param("objId") Long objId, @Param("objType") Integer objType);


    /**
     * 根据业务id集合删除相关文件关联记录
     *
     * @param objIds          业务id集合
     * @param privatePatterns 私有读文件的存储路径匹配模式，命中的关联不删
     * @return 删除成功数量
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteFileRelatedByObjIds(@Param("objIds") Collection<Long> objIds, @Param("privatePatterns") Collection<String> privatePatterns);


    /**
     * 根据业务id集合删除相关文件关联记录
     *
     * @param objIds 业务id集合
     * @return 删除成功数量
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteFileRelatedByObjIdsAndObjType(@Param("objIds") Collection<Long> objIds, @Param("objType") Integer objType);


    /**
     * 通过主键id删除关联记录
     *
     * @param relateIds 主键ids
     * @return int
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteRelatedByRelateIds(@Param("relateIds") Collection<Long> relateIds);

    /**
     * 根据文件id集合获取文件信息
     *
     * @param fileIds 文件id集合
     * @return 文件对象集合
     */
    List<SysFile> listFileByIds(@Param("fileIds") Set<Long> fileIds);

    /**
     * 通过业务id和业务类型查询关联的文件信息
     *
     * @param objId 文件id集合
     * @return 文件对象集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysFile> queryFilesByObjIdAndType(@Param("objId") Long objId, @Param("objType") Integer objType);

    /**
     * 通过关联id批量查询关联的文件信息
     *
     * @param relatedIds 关联id集合
     * @return 文件对象集合
     */
    @MapKey("relatedId")
    @InterceptorIgnore(tenantLine = "true")
    Map<Long, SysFileRelated> getFileRelatedIdMap(@Param("relatedIds") Collection<Long> relatedIds);

    /**
     * 查询文件关联记录
     *
     * @param relatedId 关联id
     * @return #{@link SysFileRelated}
     */
    @InterceptorIgnore(tenantLine = "true")
    SysFileRelated getFileRelatedById(@Param("relatedId") Long relatedId);


    /**
     * 通过objId+objType 查询附件关联relatedId信息
     *
     * @param objIds  关联业务ids
     * @param objType 对象类型
     * @return 实例对象
     */
    List<Long> listRelatedIdsByObjIdsAndObjType(@Param("objIds") Collection<Long> objIds, @Param("objType") Integer objType);

    /**
     * 批量保存文件关联信息
     *
     * @param fileRelatedList 文件关联信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("fileRelatedList") List<SysFileRelated> fileRelatedList);

    @InterceptorIgnore(tenantLine = "true")
    List<SysFileRelated> selectFileBytes0();

    @InterceptorIgnore(tenantLine = "true")
    void updateBatchFileBytes(@Param("fileRelatedList") List<SysFileRelated> fileRelatedList);

    @InterceptorIgnore(tenantLine = "true")
    void updateFileId(@Param("existFileId") Long existFileId, @Param("removeFileIds") List<Long> removeFileIds);

    /**
     * 业务对象关联着的某个有效文件（关联行的 file_bytes 是真实字节数）。
     *
     * @param objType 业务类型
     * @param objId   业务对象
     * @param fileId  文件
     * @return 文件（fileBytes 取自关联行），没有返回 null
     */
    @InterceptorIgnore(tenantLine = "true")
    SysFile selectRelatedFile(@Param("objType") Integer objType, @Param("objId") Long objId, @Param("fileId") Long fileId);

    /**
     * 一批业务对象关联着的有效文件（只取 obj_id、file_id）。
     *
     * @param objType 业务类型
     * @param objIds  业务对象
     * @return 关联
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysFileRelated> selectLiveRelations(@Param("objType") Integer objType, @Param("objIds") Collection<Long> objIds);

    /**
     * 仍有关联记录的文件ID（加锁读：读最新提交的数据，不受事务快照影响）
     *
     * @param fileIds 文件ID集合
     * @return 仍有关联记录的文件ID
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> referencedFileIds(@Param("fileIds") Collection<Long> fileIds);

    /**
     * 查询群发单显单收件人副本缺失的附件关联待补数据(跨库，幂等可重跑)
     * <p>
     * 返回实体仅含待补字段(relatedId 由调用方生成)；邮件库名取全局变量 ${erp_mail}，
     * 各环境在 starter 配置中维护
     *
     * @return 待补建的附件关联实体列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysFileRelated> listMassSingleShowMissingAttachments();

}

