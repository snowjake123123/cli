package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsBorrowMoneyBillBase;
import com.huake.erp.fms.vo.req.FmsBorrowMoneyBillBaseReqVo;
import com.huake.erp.fms.vo.resp.FmsBorrowMoneyBillBasePageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 借款单持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-12
 */
@Mapper
public interface FmsBorrowMoneyBillMapper extends BaseMapper<FmsBorrowMoneyBillBase> {

    /**
     * 查询借款单列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 借款单列表
     */
    @DataScope(tableAlias = "fbmbb", tableColumn = "create_by")
    Page<FmsBorrowMoneyBillBasePageVo> listBorrowMoneyBill(Page<FmsBorrowMoneyBillBasePageVo> page,
                                                           @Param("reqVo") FmsBorrowMoneyBillBaseReqVo reqVo);

    /**
     * 查询当前登陆人且借款余额大于零的借款单
     *
     * @param page   分页模型
     * @param userId 当前登录用户id
     * @param ids    借款单id集合
     * @return 借款单列表
     */
    Page<FmsBorrowMoneyBillBasePageVo> listBorrowMoneyBillByApprove(Page<FmsBorrowMoneyBillBasePageVo> page,
                                                                    @Param("userId") Long userId,
                                                                    @Param("ids") List<Long> ids,
                                                                    @Param("keyword") String keyword);

    /**
     * 查询借款单id集合
     *
     * @return 借款单id集合
     */
    List<Long> listBillIds();

    /**
     * 查询借款单是否有全景权限
     *
     * @param permissionVo 权限参数
     * @return 是否有全景权限
     */
    @DataScope(tableAlias = "fbmbb", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
