package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.system.entity.SysContract;
import com.huake.erp.model.system.vo.req.SysContractByBillReqVo;
import com.huake.erp.model.system.vo.req.SysContractPageReqVo;
import com.huake.erp.model.system.vo.resp.ContractCategoryRespVo;
import com.huake.erp.model.system.vo.resp.ContractRespVo;
import com.huake.erp.model.system.vo.resp.ContractSourceBillVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 合同表 Mapper 接口
 *
 * @author antigravity
 * @since 2026-05-15
 */
@Mapper
public interface SysContractMapper extends JhBaseMapper<SysContract> {

    /**
     * 分页查询合同列表
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<ContractRespVo> pageContract(Page<ContractRespVo> page, @Param("reqVo") SysContractPageReqVo reqVo);

    /**
     * 根据合同ID批量查询分类信息
     *
     * @param contractIds 合同ID集合
     * @return 分类信息列表
     */
    List<ContractRespVo> selectCategoryByContractIds(@Param("contractIds") List<Long> contractIds);

    /**
     * 根据合同类型查询已绑定该类型合同的所有分类
     *
     * @param reqVo 查询条件
     * @return 绑定的分类列表
     */
    Page<ContractCategoryRespVo> selectBoundCategoryList(Page<ContractCategoryRespVo> page, @Param("reqVo") SysContractPageReqVo reqVo);

    /**
     * 查询合同详情
     *
     * @param contractId 合同ID
     * @param orgId      组织ID
     * @return 合同详情
     */
    ContractRespVo selectContractDetail(@Param("contractId") Long contractId, @Param("orgId") Long orgId);

    /**
     * 根据单据ID查询已绑定的合同
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    Page<ContractRespVo> selectContractByBill(Page<ContractRespVo> page, @Param("reqVo") SysContractByBillReqVo reqVo);

    /**
     * 查询合同是否有全景权限
     *
     * @param permissionVo 权限查询条件
     * @return 是否有全景权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);

    /**
     * 按组织读取合同，含回收站；写操作可加行锁。
     */
    SysContract selectIncludingDeleted(@Param("id") Long id, @Param("orgId") Long orgId, @Param("lock") boolean lock);

    /**
     * 锁定来源单据，串行化同一来源的新增和恢复。
     */
    ContractSourceBillVo selectSourceBill(@Param("billType") Integer billType, @Param("billId") Long billId,
                                          @Param("orgId") Long orgId, @Param("lock") boolean lock);

    /**
     * 查询来源的全部历史合同，不能被逻辑删除过滤。
     */
    List<SysContract> selectBillContracts(@Param("billType") Integer billType, @Param("billId") Long billId,
                                          @Param("orgId") Long orgId);

    /**
     * 归档、删除、恢复操作的条件更新，包含审计信息。
     */
    int changeState(@Param("id") Long id, @Param("orgId") Long orgId, @Param("action") String action,
                    @Param("userId") Long userId);

    /**
     * 批量移除权限范围内仍处于回收站的合同。
     */
    int clearRecycle(@Param("reqVo") SysContractPageReqVo reqVo, @Param("clearedFlag") int clearedFlag);

    /**
     * 服务端按合同类型定位菜单，例外权限不信任客户端菜单头。
     */
    Long selectMenuId(@Param("permission") String permission);

    /**
     * 查询固定业务分类ID。
     */
    Long selectFixedCategory(@Param("orgId") Long orgId, @Param("code") String code, @Param("codePattern") String codePattern);
}
