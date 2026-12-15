package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmOperationRecord;
import com.huake.erp.crm.vo.req.CrmOperationRecordPageVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户操作记录表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-03-17
 */
@Mapper
public interface CrmOperationRecordMapper extends BaseMapper<CrmOperationRecord> {

    /**
     * 客户操作记录分页数据查询
     *
     * @param page   分页信息
     * @param pageVo 分页查询条件信息
     * @return 操作记录
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<CrmOperationRecord> pageCrmOperationRecord(@Param("page") Page<CrmOperationRecord> page,
                                                    @Param("record") CrmOperationRecordPageVo pageVo);

    /**
     * 操作类型动态漏斗
     *
     * @param page   分页信息
     * @param pageVo 查询条件
     * @return 操作类型
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<DownListVo> funnelOperateType(@Param("page") Page<DownListVo> page,
                                       @Param("record") CrmOperationRecordPageVo pageVo);

    @InterceptorIgnore(tenantLine = "true")
    int saveOne(@Param("r") CrmOperationRecord r);

    /**
     * 最新的记录（每一个客户最新一条）
     *
     * @param customerIds 客户id
     * @param type        操作类型
     * @return 最新记录
     */
    List<CrmOperationRecord> getLastRecordByCustomerIds(@Param("customerIds") List<Long> customerIds,
                                                        @Param("type") Integer type);
}
