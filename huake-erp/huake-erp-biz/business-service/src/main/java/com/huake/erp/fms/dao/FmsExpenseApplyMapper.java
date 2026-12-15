package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.BizRefundApplyInfosForSaleProfitDTO;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.vo.req.FmsExpenseApplySearchVo;
import com.huake.erp.fms.vo.req.FmsInputRelOrderPageVo;
import com.huake.erp.fms.vo.resp.FmsAccountInfoRespVo;
import com.huake.erp.fms.vo.resp.FmsInputRelOrderPageRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 费用报销申请单(FmsExpenseApply)表数据库访问层
 *
 * @author sunxk
 * @since 2023-06-10
 */
@Mapper
public interface FmsExpenseApplyMapper extends BaseMapper<FmsExpenseApply> {

    /**
     * 通过ID查询单条数据
     *
     * @param applyId 主键
     * @return 实例对象
     */
    FmsExpenseApply queryById(Long applyId);

    /**
     * 查询费用报销申请单
     *
     * @param searchVo 查询条件
     * @return 对象列表
     */
    @DataScope(tableAlias = "fea", tableColumn = "create_by")
    Page<FmsExpenseApply> getExpenseApplyList(Page<FmsExpenseApply> page,
                                              @Param("condition") FmsExpenseApplySearchVo searchVo);


    int updateExpenseBillApplyAmount(@Param("expenseBills") List<FmsExpenseApply> expenseBills);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsExpenseApply> selectAllExpenseApplyNoTenant();

    List<FmsExpenseApply> listLastUseBankAccounts(@Param("userId") Long userId, @Param("orgId") Long orgId);

    @DataScope(tableAlias = "fea", tableColumn = "create_by")
    Page<UserIdName> listTravelApplicant(Page<UserIdName> page, @Param("condition") FmsExpenseApplySearchVo paramVo);

    @InterceptorIgnore(tenantLine = "true")
    void updateBatchNoTenant(@Param("expenseApplies") List<FmsExpenseApply> expenseApplies);

    List<BizRefundApplyInfosForSaleProfitDTO> selectSaleSourceBySaleId(@Param("saleIds") List<Long> saleIds);

    @DataScope(tableAlias = "fea", tableColumn = "create_by")
    Page<DeptIdName> travelFunnelDept(Page<DeptIdName> page, @Param("condition") FmsExpenseApplySearchVo searchVo);

    /**
     * 根据用户ID查询最近五个已完成费用报销单中的收款账户信息（去重）
     *
     * @param userId 用户ID
     * @return 账户信息列表
     */
    List<FmsAccountInfoRespVo> queryRecentByUserId(@Param("userId") Long userId);

    @DataScope(tableAlias = "fea", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("condition") BizOrderPermissionVo permissionVo);

    @DataScope(tableAlias = "fea", tableColumn = "create_by")
    Page<FmsInputRelOrderPageRespVo> selectExpenseApplyForInputInvoice(Page<FmsInputRelOrderPageRespVo> page,
                                                                       @Param("reqVo") FmsInputRelOrderPageVo pageVo);

    @DataScope(tableAlias = "fea", tableColumn = "create_by")
    Page<SysUser> selectExpenseApplyCreatorForInputInvoice(Page<SysUser> page,
                                                           @Param("reqVo") FmsInputRelOrderPageVo pageVo);
}
