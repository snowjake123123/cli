package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsInvoiceStub;
import com.huake.erp.fms.vo.req.FmsInvoiceStubReqVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubInputSelectQueryVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubSelectQueryVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubPageVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubSelectRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 发票存根主表(FmsInvoiceStub)数据库访问层
 *
 * @author kimi
 * @since 2026-06-11
 */
@Mapper
public interface FmsInvoiceStubMapper extends BaseMapper<FmsInvoiceStub> {

    /**
     * 分页查询发票存根列表
     *
     * @param reqVo 筛选条件
     * @param page  分页对象
     * @return 分页结果
     */
    @AccessControl
    Page<FmsInvoiceStubPageVo> findPage(@Param("req") FmsInvoiceStubReqVo reqVo,
                                        Page<FmsInvoiceStubPageVo> page);
    @AccessControl
    Page<DownListVo> creatorsFunnel(@Param("req") FmsInvoiceStubReqVo reqVo, Page<DownListVo> page);


    /**
     * 根据ID查询发票存根详情
     *
     * @param id 主键
     * @return 发票存根
     */
    FmsInvoiceStub getDetailById(@Param("id") Long id);

    /**
     * 批量逻辑删除
     *
     * @param ids 主键列表
     * @return 影响行数
     */
    int deleteByIds(@Param("ids") List<Long> ids);

    int checkExistingInvoiceNumber(@Param("code") String code,
                                   @Param("stubId") Long stubId,
                                   @Param("orgId") Long orgId);

    int checkExistingInvoiceMD5(@Param("md5") String md5,
                                @Param("stubId") Long stubId,
                                @Param("orgId") Long orgId);


    /**
     * 开票人漏斗：根据当前筛选条件返回去重开票人
     *
     * @param reqVo 筛选条件
     * @return 去重开票人列表
     */
    @AccessControl
    Page<DownListVo> drawerNameFunnel(@Param("req") FmsInvoiceStubReqVo reqVo,
                                      Page<String> page);

    @AccessControl
    Page<DownListVo> sellerFunnel(@Param("req") FmsInvoiceStubReqVo reqVo,
                                  Page<String> page);

    @AccessControl
    Page<DownListVo> buyerFunnel(@Param("req") FmsInvoiceStubReqVo reqVo,
                                 Page<String> page);

    /**
     * 创建人漏斗：根据当前筛选条件返回去重创建人
     *
     * @param reqVo 筛选条件
     * @return 去重创建人列表
     */
    @AccessControl
    Page<SysUserListVo> createUserFunnel(@Param("req") FmsInvoiceStubReqVo reqVo,
                                         Page<SysUserListVo> page);

    /**
     * 批量更新存根核销信息（带乐观锁）
     *
     * @param list 待更新的存根列表
     * @return 受影响行数
     */
    int batchUpdateWriteOff(@Param("list") List<FmsInvoiceStub> list);

    @InterceptorIgnore(tenantLine = "true")
    void insertBatchAllColumn(@Param("stubsToSave") List<FmsInvoiceStub> stubsToSave);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoiceStub> selectAllStubNoTenant();

    /**
     * 发票存根查询是否存在权限信息
     *
     * @param permissionVo 查询条件
     * @return 是否存在权限
     */
    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);

    Page<FmsInvoiceStubSelectRespVo> getUsableInvoiceStubPage(Page<FmsInvoiceStubSelectRespVo> page,
                                                              @Param("query") FmsInvoiceStubSelectQueryVo queryVo);

    /**
     * 进项发票-可选择发票存根分页（invoice_type=1，未核销金额>0）
     *
     * @param page    分页对象
     * @param queryVo 筛选条件
     * @return 分页结果
     */
    Page<FmsInvoiceStubSelectRespVo> getUsableInputInvoiceStubPage(Page<FmsInvoiceStubSelectRespVo> page,
                                                                   @Param("query") FmsInvoiceStubInputSelectQueryVo queryVo);

    /**
     * 进项发票-选择发票存根-开票人漏斗（invoice_type=1）
     *
     * @param page    分页对象
     * @param queryVo 筛选条件
     * @return 去重开票人列表
     */
    Page<String> allInputInvoiceStubDrawerFunnelList(Page<String> page,
                                                     @Param("query") FmsInvoiceStubInputSelectQueryVo queryVo);

    /**
     * 进项发票-选择发票存根-销售方名称漏斗（invoice_type=1）
     *
     * @param page    分页对象
     * @param queryVo 筛选条件
     * @return 去重销售方名称列表
     */
    Page<String> allInputInvoiceStubSellerFunnelList(Page<String> page,
                                                     @Param("query") FmsInvoiceStubInputSelectQueryVo queryVo);

    /**
     * 进项发票-选择发票存根-购买方名称漏斗（invoice_type=1）
     *
     * @param page    分页对象
     * @param queryVo 筛选条件
     * @return 去重购买方名称列表
     */
    Page<String> allInputInvoiceStubBuyerFunnelList(Page<String> page,
                                                    @Param("query") FmsInvoiceStubInputSelectQueryVo queryVo);

}
