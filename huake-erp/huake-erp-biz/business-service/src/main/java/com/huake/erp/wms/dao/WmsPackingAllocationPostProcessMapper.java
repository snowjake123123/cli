package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsPackingAllocationPostProcess;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 拣配包装分配后处理记录 Mapper。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Mapper
public interface WmsPackingAllocationPostProcessMapper extends BaseMapper<WmsPackingAllocationPostProcess> {

    /**
     * 按操作 ID 查询当前租户组织的后处理记录。
     */
    WmsPackingAllocationPostProcess selectByOperationId(@Param("operationId") String operationId,
                                                        @Param("orgId") Long orgId);

    /**
     * 加锁查询当前租户组织的后处理记录，避免多节点重复执行副作用。
     */
    WmsPackingAllocationPostProcess selectByIdForUpdate(@Param("id") Long id);

    /**
     * 跨租户查询待处理或失败的后处理记录，由任务逐条恢复安全上下文后执行。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsPackingAllocationPostProcess> selectRetryableIgnoreTenant(@Param("limit") int limit);

    /**
     * 批量统计拣配包装单尚未完成的换配后处理记录。
     *
     * @param packingIds 拣配包装单 ID 列表
     * @return 未完成记录数
     */
    int countIncompleteByPackingIds(@Param("packingIds") List<Long> packingIds);

    /**
     * 标记后处理完成。
     */
    int markCompleted(@Param("id") Long id,
                      @Param("updateBy") Long updateBy,
                      @Param("updateTime") Long updateTime);

    /**
     * 在副作用事务回滚后单独记录失败，已完成记录不会被覆盖。
     */
    int markFailed(@Param("id") Long id,
                   @Param("lastError") String lastError,
                   @Param("updateBy") Long updateBy,
                   @Param("updateTime") Long updateTime);
}
