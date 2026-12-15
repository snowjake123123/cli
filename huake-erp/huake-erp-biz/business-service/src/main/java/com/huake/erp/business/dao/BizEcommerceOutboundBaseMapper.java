package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.business.vo.req.BizEcommerceOutboundPageReqVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundPageRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundTodoUserVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 电商出库单主表Mapper
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Mapper
public interface BizEcommerceOutboundBaseMapper extends BaseMapper<BizEcommerceOutboundBase> {

    /**
     * 分页查询
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    Page<BizEcommerceOutboundPageRespVo> page(Page<BizEcommerceOutboundPageRespVo> page,
                                              @Param("reqVo") BizEcommerceOutboundPageReqVo reqVo);

    /**
     * 按出库单查询待审核人
     *
     * @param billIds 出库单id集合
     * @return 待审核人列表
     */
    List<BizEcommerceOutboundTodoUserVo> listTodoUsersByBillIds(@Param("billIds") List<Long> billIds);

    /**
     * 制单人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 制单人分页
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    Page<UserIdName> funnelPrepared(@Param("page") Page<UserIdName> page,
                                    @Param("reqVo") BizEcommerceOutboundPageReqVo reqVo);

    /**
     * 源制单人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 源制单人分页
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    Page<UserIdName> funnelSourcePrepared(@Param("page") Page<UserIdName> page,
                                          @Param("reqVo") BizEcommerceOutboundPageReqVo reqVo);

    /**
     * 批量更新收款状态
     *
     * @param list 出库单更新数据
     * @return 更新条数
     */
    int batchUpdateReceiptStatusByBillId(@Param("list") List<BizEcommerceOutboundBase> list);

    /**
     * 全景图权限校验
     *
     * @param reqVo 查询参数
     * @return 是否有权限
     */
    Boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo reqVo);
}
