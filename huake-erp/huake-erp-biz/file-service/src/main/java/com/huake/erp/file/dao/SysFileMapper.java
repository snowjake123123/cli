package com.huake.erp.file.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.vo.req.FileOrderReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * @author xiaokang
 * @since 2023-01-12
 */
@Mapper
public interface SysFileMapper extends JhBaseMapper<SysFile> {

    /**
     * 筛选全库含明确异常字符的 OSS 文件，不按租户或组织过滤。
     *
     * @return 待处理文件 ID，包含已删除文件
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectHistoryRepairIds();

    /**
     * 在短事务内锁定待修复文件，不执行 OSS 网络请求。
     *
     * @param fileId 文件 ID
     * @return 文件当前快照
     */
    SysFile lockHistoryRepairFile(@Param("fileId") Long fileId);

    /**
     * 更新历史附件名称、后缀及原目录内的 Key 和地址，保留删除状态、摘要和业务 ID。
     *
     * @param file 已验证的修复内容
     * @return 匹配记录数
     */
    int updateHistoryRepairFile(@Param("file") SysFile file);



    /**
     * 查询未被业务引用的文件
     *
     * @return #{@link SysFile}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysFile> getUnRelatedFiles(@Param("daysAgo") Date daysAgo);


    /**
     * 批量物理删除
     *
     * @param fileIds 文件id
     * @return int
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteByFileIds(@Param("fileIds") List<Long> fileIds);

    /**
     * 通过特定条件查询
     *
     * @param reqVo 查询条件
     * @return #{@link BizFileResp}
     */
    List<BizFileResp> queryFullByFileReq(@Param("reqVo") FileOrderReqVo reqVo);

    /**
     * 查询文件
     *
     * @param objId   业务id
     * @param objType 文件类型
     * @param auxName 资料类型
     * @return 查询结果
     */
    List<BizFileResp> getFilesByObjIdAndAuxName(@Param("objId") Long objId,
                                                @Param("objType") Integer objType,
                                                @Param("auxName") String auxName);


    /**
     * 根据外网方位地址批量查询文件
     *
     * @param fileStoragePaths 文件
     * @return #{@link SysFile}
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<SysFile> getSysFileByFilePaths(@Param("fileStoragePaths") Set<String> fileStoragePaths);


    /**
     * 查询业务关联的附件
     *
     * @return 附件集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysFile> getFileByFileIds(@Param("fileIds") Collection<Long> fileIds, @Param("deleteFlag") Integer deleteFlag);


    /**
     * 根据MD5查询当前MD5文件中存在其他相同MD5文件但是未删除文件集合，这些文件依然不能删除
     *
     * @param checkMd5Data
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<String> queryNoDeleteFile(@Param("dataCheck") Set<String> checkMd5Data, @Param("daysAgo") Date daysAgo);

    /**
     * 通过业务id 业务类型查询文件返回信息
     *
     * @param objId   业务id集合
     * @param objType 业务类型
     * @return 文件返回信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizFileResp> queryFileRespByObj(@Param("objId") List<Long> objId, @Param("objType") List<Integer> objType);

    /**
     * 根据文件关联id 查询文件返回信息
     *
     * @param relatedId 业务关联id
     * @return 文件返回信息
     */
    BizFileResp getFileResp(@Param("relatedId") Long relatedId);

    /**
     * 通过关联id查询附件信息
     *
     * @param relatedIds 业务关联id
     * @return #{@link BizFileResp}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizFileResp> getFullFileByRelatedIds(@Param("relatedIds") Collection<Long> relatedIds);


    /**
     * 这些路径里仍被未删除记录使用的。
     *
     * @param paths 存储路径
     * @return 仍在用的路径
     */
    @InterceptorIgnore(tenantLine = "true")
    List<String> selectLivePaths(@Param("paths") Collection<String> paths);

    /**
     * 锁住未删除的文件记录（关联前、最后一次释放前调用，二者按文件串行）。
     *
     * @param fileIds 文件 id
     * @return 锁住的文件 id（已删除的不在其中）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> lockLiveFiles(@Param("fileIds") Collection<Long> fileIds);

    /**
     * 统计私有文件数（通用接口拦截用）：按文件 id、关联 id、存储路径任一条件找到的文件，私有读或路径落在私有目录即计入。
     *
     * @param fileIds         文件 id
     * @param relatedIds      关联 id
     * @param paths           存储路径
     * @param privatePatterns 私有目录的 LIKE 模式
     * @return 私有文件数
     */
    @InterceptorIgnore(tenantLine = "true")
    int countPrivate(@Param("fileIds") Collection<Long> fileIds, @Param("relatedIds") Collection<Long> relatedIds,
                     @Param("paths") Collection<String> paths, @Param("privatePatterns") Collection<String> privatePatterns);

    /**
     * 通过md5Code查询同一访问级别的未删除文件（去重只复用同级别的对象：私有读对象没有公开地址）
     *
     * @param md5Codes    文件 MD5
     * @param privateRead 访问级别：0 公共读，1 私有读
     * @return #{@link SysFile}
     */
    List<SysFile> getByMd5Code(@Param("md5Codes") List<String> md5Codes, @Param("privateRead") int privateRead);


    /**
     * 扫描并标记未关联文件
     */
    @InterceptorIgnore(tenantLine = "true")
    int scanAndFlagUnRelatedFile();


    /**
     * 扫描文件名异常的文件列表
     *
     * @return #{@link SysFile}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysFile> scanRepairFile();

    @InterceptorIgnore(tenantLine = "true")
    int renameFiles(@Param("list") List<SysFile> sysFiles);

    @InterceptorIgnore(tenantLine = "true")
    List<SysFile> getDuplicateFiles();

    @InterceptorIgnore(tenantLine = "true")
    List<SysFile> getMd50Files();

    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateMd5Code(@Param("list") List<SysFile> updateMd5Files);

    @InterceptorIgnore(tenantLine = "true")
    void logicDelete(@Param("fileIds") List<Long> removeFileIds);
}




