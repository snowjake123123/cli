package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomExternalCustomerFollow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 企微客户跟进人关系数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomExternalCustomerFollowMapper extends JhBaseMapper<WecomExternalCustomerFollow> {

    /**
     * 查询企微客户与跟进人的镜像关系。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomExternalCustomerFollow selectRelation(@Param("externalCustomerId") Long externalCustomerId,
                                               @Param("internalUserId") Long internalUserId,
                                               @Param("tenantId") Long tenantId);

    /**
     * 显式插入企微客户跟进关系。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertRelation(@Param("relation") WecomExternalCustomerFollow relation);

    /**
     * 显式更新企微客户跟进关系。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateRelation(@Param("relation") WecomExternalCustomerFollow relation);

    /**
     * 全量同步成功后，将本次未出现的跟进关系标记为删除。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markMissingInactive(@Param("corpAppId") Long corpAppId,
                            @Param("tenantId") Long tenantId,
                            @Param("syncTaskId") Long syncTaskId,
                            @Param("updateBy") Long updateBy,
                            @Param("updateTime") java.util.Date updateTime);
}
