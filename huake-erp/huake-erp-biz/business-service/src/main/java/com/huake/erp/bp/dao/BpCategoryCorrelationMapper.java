package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bp.entity.BpCategoryCorrelation;
import com.huake.erp.bp.vo.req.BpEditCategoryReqVo;
import com.huake.erp.bp.vo.req.BpVerifyArchivesCountReqVo;
import com.huake.erp.bp.vo.resp.BpCategoryCorrelationRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.ArrayList;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-31
 */
@Mapper
public interface BpCategoryCorrelationMapper extends BaseMapper<BpCategoryCorrelation> {

    /**
     * 批量添加供货商分类关联信息
     *
     * @param categoryCorrelationList 供货商分类关联信息
     * @return 插入条数
     */
    int insertBatch(@Param("categoryCorrelationList") List<BpCategoryCorrelation> categoryCorrelationList);

    /**
     * 批量删除供货商分类相关联信息
     *
     * @param value 关联类型
     * @param ids   供货商id
     * @return 删除条数
     */
    int removeBatchIds(@Param("value") Integer value, @Param("ids") List<Long> ids);

    /**
     * 根据供货商id查询所属分类
     *
     * @param id      供货商id
     * @param objType 业务伙伴类型
     * @return 供货商分类信息
     */
    List<BpCategoryCorrelationRespVo> findByObjId(@Param("id") Long id, @Param("objType") Integer objType);

    /**
     * 批量修改分类
     *
     * @param bpEditCategoryReqVo 修改参数对象
     */
    void insertBatchIds(@Param("category") BpEditCategoryReqVo bpEditCategoryReqVo);

    /**
     * 查询所选分类下是否有档案信息
     *
     * @param ids 分类id
     * @return 档案数
     */
    int queryCountByCategoryId(@Param("ids") List<Long> ids);

    /**
     * 查询分类是否存在关联数据
     *
     * @param categoryIdList 分类id集合
     * @param objType        关联类型 0-供货商 1-承运商 2-服务商
     * @return 关联档案的分类id
     */
    List<Long> getCategoryIdByCategoryId(@Param("categoryIdList") ArrayList<Long> categoryIdList,
                                         @Param("objType") Integer objType);

    /**
     * 查询所选分类下是否有供货商档案信息
     *
     * @param reqVo 分类id
     * @return 档案数
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    int querySupplierCountByUngrouped(@Param("reqVo") BpVerifyArchivesCountReqVo reqVo);

    /**
     * 查询所选分类下是否有承运商档案信息
     *
     * @param reqVo 分类id
     * @return 档案数
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    int queryCarrierCountByUngrouped(@Param("reqVo") BpVerifyArchivesCountReqVo reqVo);

    /**
     * 查询所选分类下是否有服务商档案信息
     *
     * @param reqVo 分类id
     * @return 档案数
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    int queryDealingsCountByUngrouped(@Param("reqVo") BpVerifyArchivesCountReqVo reqVo);
}
