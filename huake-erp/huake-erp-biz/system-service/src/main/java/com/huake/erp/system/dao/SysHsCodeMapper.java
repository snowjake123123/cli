package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysHsCode;
import com.huake.erp.model.system.vo.req.SysHsCodeReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 海关编码
 *
 * @author xiaokang
 * @since 2024-11-02
 */
@Mapper
public interface SysHsCodeMapper extends JhBaseMapper<SysHsCode> {

    Page<SysHsCode> getPage(Page<SysHsCode> page, @Param("condition") SysHsCodeReqVo reqVo);

    List<SysHsCode> queryByList(@Param("condition") SysHsCodeReqVo reqVo);
    List<SysHsCode> queryByListForProduct(@Param("orgId") Long orgId,
                                          @Param("keywords") List<String> keywords);


    List<SysHsCode> queryNormalList(@Param("condition") SysHsCodeReqVo reqVo);

    /**
     * 批量修改海关编码
     *
     * @param sysHsCode 修改入参
     * @param hsIds     修改入参
     * @return 操作是否成功
     */
    Integer batchUpdate(@Param("condition") SysHsCode sysHsCode, @Param("hsIds") List<Long> hsIds);

    /**
     * 校验海关编码数据有无引用
     *
     * @param idList 主键集合
     * @return 删除是否成功
     */
    long checkReferenced(@Param("idList") List<Long> idList, @Param("orgId") Long orgId);

    Integer selectUsefulByCodeAndName(@Param("customsCode") String customsCode, @Param("customsCnName") String customsCnName);

    Page<String> getHsMeterUnitNameList(Page<String> page,
                                        @Param("orgId") Long orgId);
}

