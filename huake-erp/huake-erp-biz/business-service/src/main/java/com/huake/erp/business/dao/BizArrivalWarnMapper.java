package com.huake.erp.business.dao;

import cn.hutool.db.sql.LogicalOperator;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.vo.req.BizArrivalWarnReqVo;
import com.huake.erp.business.vo.resp.BizArrivalWarnPageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-06
 */
@Mapper
public interface BizArrivalWarnMapper extends BaseMapper<BizArrivalWarnBase> {

    /**
     * 列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 列表信息
     */
    @DataScope(tableAlias = {"bawb", "bawb"},
            tableColumn = {"sales_order_by", "purchase_order_by"}, logicalOperator = LogicalOperator.OR)
    Page<BizArrivalWarnPageVo> listArrivalWarn(Page<BizArrivalWarnPageVo> page,
                                               @Param("reqVo") BizArrivalWarnReqVo reqVo);

    /**
     * 是否有权限查询
     *
     * @param permissionVo 权限参数
     * @return 是否有权限
     */
    @DataScope(tableAlias = {"bawb", "bawb"},
            tableColumn = {"sales_order_by", "purchase_order_by"}, logicalOperator = LogicalOperator.OR)
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
