package com.huake.erp.file.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.co.vo.resp.plan.CoPlanManagePageRespVo;
import com.huake.erp.file.vo.req.FileManagePageReqVo;
import com.huake.erp.file.vo.resp.FileCountRespVo;
import com.huake.erp.file.vo.resp.FileFunnelVo;
import com.huake.erp.file.vo.resp.FileManagePageRespVo;
import com.huake.erp.file.vo.resp.FileObjVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.entity.SysFile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author xiaokang
 * @since 2023-01-12
 */
@Mapper
public interface SysFileManagerMapper extends JhBaseMapper<SysFile> {


    /**
     * 获取所有文件列表信息
     *
     * @param page 分页组件
     * @param req  查询条件
     * @return 文件列表信息
     */
    Page<FileManagePageRespVo> queryAllFilePageNew(Page<CoPlanManagePageRespVo> page, @Param("req") FileManagePageReqVo req);

    /**
     * 获取所有文件个数
     *
     * @param req 查询条件
     * @return 文件个数
     */
    @InterceptorIgnore(tenantLine = "true")
    Integer fileCount(@Param("req") FileManagePageReqVo req);

    /**
     * 获取所有文件个数
     *
     * @param req 查询条件
     * @return 文件个数
     */
    @InterceptorIgnore(tenantLine = "true")
    FileCountRespVo queryFileCount(@Param("req") FileManagePageReqVo req);

    /**
     * 获取所有文件列表漏斗信息
     *
     * @param req 查询条件
     * @return 漏斗信息
     */
    List<FileFunnelVo> funnel(@Param("req") FileManagePageReqVo req);


    /**
     * 查询文件关联的业务ID和业务类型
     *
     * @param fileIds 文件ids
     * @return #{@link FileObjVo}
     */
    List<FileObjVo> getFileObjVos(@Param("fileIds") List<Long> fileIds);

    List<UserIdName> creatorFunnel(@Param("req") FileManagePageReqVo req);
}




