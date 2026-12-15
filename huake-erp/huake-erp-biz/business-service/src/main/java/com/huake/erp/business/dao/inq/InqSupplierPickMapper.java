package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.inq.InqPurInquirySupplierReqVo;
import com.huake.erp.business.vo.resp.inq.SupplierPickVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 采购询价单-供货商选择查询（数据权限与供货商档案列表页一致：@DataScope bcu.user_id）
 *
 * @author heyangyang
 * @since 2026-09-07
 */
@Mapper
public interface InqSupplierPickMapper {

    /**
     * 按关联、相关、权限范围的顺序分页查询可见供货商。
     *
     * @param page  分页
     * @param reqVo 查询参数（需继承PermissionParamVo供数据权限切面注入）
     * @return 供货商分页
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<SupplierPickVo> pageSupplierPick(Page<SupplierPickVo> page,
                                          @Param("reqVo") InqPurInquirySupplierReqVo reqVo);

    /**
     * 按与列表相同的条件统计可见供货商总数。
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    long countSupplierPick(@Param("reqVo") InqPurInquirySupplierReqVo reqVo);
}
