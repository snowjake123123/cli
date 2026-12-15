package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.vo.req.ContractCategoryReqVo;
import com.huake.erp.model.system.entity.SysContractCategory;
import com.huake.erp.model.system.vo.resp.ContractCategoryRespVo;
import com.huake.erp.model.system.vo.resp.ContractCategoryTreeDepthVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 合同分类 Mapper 接口
 */
@Mapper
public interface SysContractCategoryMapper extends BaseMapper<SysContractCategory> {

    /**
     * 根据分类id集合查询子分类的个数
     *
     * @param categoryIds 分类id集合
     * @return 子分类个数
     */
    Long countChildByIds(@Param("categoryIds") List<Long> categoryIds);

    /**
     * 根据分类id查询关联合同的个数 (预留)
     *
     * @param categoryIds 分类id
     * @return 关联合同的个数
     */
    Long countContractByCategoryIds(@Param("categoryIds") List<Long> categoryIds);

    /**
     * 合同分类分页（联查上级分类中文名称）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<ContractCategoryRespVo> selectCategoryPage(Page<ContractCategoryRespVo> page,
                                                    @Param("reqVo") ContractCategoryReqVo reqVo);

    /**
     * 查询节点在树中的深度（从该节点向上到根）
     */
    int getNodeDepth(@Param("contractType") Integer contractType,
                     @Param("orgId") Long orgId,
                     @Param("categoryId") Long categoryId);

    /**
     * 查询子树深度及子节点 id 集合
     */
    ContractCategoryTreeDepthVo getTreeDepth(@Param("contractType") Integer contractType,
                                             @Param("orgId") Long orgId,
                                             @Param("categoryId") Long categoryId);


    SysContractCategory getOrgNonGroupedCategory(@Param("contractType") Integer contractType, @Param("orgId") Long currentOrgId);
}
