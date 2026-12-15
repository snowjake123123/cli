package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsBoxingOrderBase;
import com.huake.erp.wms.vo.req.WmsBoxingOrderQueryReq;
import com.huake.erp.wms.vo.resp.WmsBoxingOrderPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 装箱单基础信息表(WmsBoxingOrderBase)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-06-01
 */
@Mapper
public interface WmsBoxingOrderMapper extends BaseMapper<WmsBoxingOrderBase> {

    /**
     * 查询装箱单分页列表
     *
     * @param queryReq 闪现条件
     * @param page     分页插件
     * @return 装箱单分页列表
     */
    @DataScope(tableAlias = "wbob", tableColumn = "create_by")
    Page<WmsBoxingOrderPageVo> getBoxingList(@Param("queryReq") WmsBoxingOrderQueryReq queryReq,
                                             Page<WmsBoxingOrderPageVo> page,
                                             @Param("orgId") Long orgId);
    /**
     * 根据模板id查询模板是否被引用
     *
     * @param templateId 模板id
     * @return 使用次数
     */
    @InterceptorIgnore(tenantLine = "true")
    int checkTemplateUse(Long templateId);
}
