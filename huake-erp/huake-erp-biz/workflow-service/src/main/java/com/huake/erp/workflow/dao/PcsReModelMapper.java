package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.model.workflow.vo.dto.PcsReModelVo;
import com.huake.erp.model.workflow.vo.req.PcsReModelPageV2Vo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsReModelMapper extends BaseMapper<PcsReModel> {

    /**
     * 查询流程模型(含BPMN)
     *
     * @param modelId 模型ID
     * @return 对象
     */
    @InterceptorIgnore(tenantLine = "true")
    PcsReModelVo getWithBpmn(@Param("id") Long modelId);

    /**
     * 根据菜单ID查询流程模型
     *
     * @param menuId 菜单ID
     * @param orgId  组织ID
     * @param operation 操作场景 默认0-提交场景 3-取消提交
     * @return 流程模型
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PcsReModel> getByMenuId(@Param("menuId") Long menuId,
                                 @Param("orgId") Long orgId,
                                 @Param("operation") Integer operation);

    /**
     * 查询模型列表-分页
     *
     * @param pageVo 查询条件
     * @param page   分页参数
     * @return 集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<PcsReModelVo> getListV2(@Param("record") PcsReModelPageV2Vo pageVo, @Param("page") Page<PcsReModel> page);


    /**
     * 查询单据的模型列表
     *
     * @param billId 系统单据ID
     * @param orgId  组织ID
     * @return 集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PcsReModel> getListForBill(@Param("billId") Long billId,
                                    @Param("orgId") Long orgId);

    /**
     * 查询流程模型的运行实例数
     *
     * @param modelIdList 模型ID集合
     * @param orgId       组织ID
     * @return 运行实例数
     */
    List<Map<String, Long>> getExecutionCountForModel(@Param("modelIdList") List<Long> modelIdList,
                                                      @Param("orgId") Long orgId);

    /**
     * 根据ID查询
     *
     * @param id    主键id
     * @param orgId 组织id
     * @return 对象
     */
    @InterceptorIgnore(tenantLine = "true")
    PcsReModel selectByPrimaryKey(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 查询流程模型是否已经部署
     *
     * @param model 流程模型
     * @param orgId 组织id
     * @return 数量
     */
    @InterceptorIgnore(tenantLine = "true")
    long selectCountDeployProcess(@Param("record") PcsReModel model, @Param("orgId") Long orgId);

    /**
     * 根据ID查询
     *
     * @param idList 主键id集合
     * @return 对象
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PcsReModel> selectByPrimaryKeys(@Param("idList") List<Long> idList);

    /**
     * 查询流程模型的组织列表
     *
     * @param billId 系统单据ID
     * @param orgId  默认组织ID
     * @return 组织列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getOrganizationIdListByBillId(@Param("billId") Long billId, @Param("orgId") Long orgId);
}

