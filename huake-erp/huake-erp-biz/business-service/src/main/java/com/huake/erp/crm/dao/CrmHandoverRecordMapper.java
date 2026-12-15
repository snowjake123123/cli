package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmHandoverRecord;
import com.huake.erp.crm.vo.req.CrmHandoverRecordPageVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户交接记录表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-03-20
 */
@Mapper
public interface CrmHandoverRecordMapper extends BaseMapper<CrmHandoverRecord> {

    /**
     * 分页数据查询
     *
     * @param pageVo 检索条件
     * @return 交接数据
     */
    @DataScope(tableAlias = "record", tableColumn = "user_id")
    Page<CrmHandoverRecord> pageCrmOperationRecord(@Param("page") Page<CrmHandoverRecord> page,
                                                   @Param("record") CrmHandoverRecordPageVo pageVo);

    /**
     * 批量客户交接记录
     *
     * @param insertBatch 新增信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void saveBatch(@Param("batch") List<CrmHandoverRecord> insertBatch);
}
