package com.huake.erp.common.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.service.cache.ReflectionCache;
import com.huake.erp.common.tools.util.ReflectionUtil;
import com.huake.erp.common.tools.util.SecurityUtil;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Objects;

/**
 * 查询服务类
 *
 * @param <M> 实体类Mapper
 * @param <T> 实体类
 */

public abstract class AbstractOrderQueryService<M extends BaseMapper<T>, T> extends ServiceImpl<M, T> implements IOrderQueryService {

    /**
     * 单据归属组织的属性名，实体没有该表字段时退化为不做组织校验
     */
    private static final String ORG_ID_PROPERTY = "orgId";

    private Class<T> entityClass;

    /**
     * 实体对应的组织列名，建 bean 时解析一次
     */
    private final String orgIdColumn;

    @SuppressWarnings("unchecked")
    public AbstractOrderQueryService() {
        // 获取实体类类型
        Type genericSuperclass = this.getClass().getGenericSuperclass();
        if (genericSuperclass instanceof ParameterizedType) {
            Type[] actualTypeArguments = ((ParameterizedType) genericSuperclass).getActualTypeArguments();
            if (actualTypeArguments.length > 1) {
                this.entityClass = (Class<T>) actualTypeArguments[1];
            }
        }
        this.orgIdColumn = Objects.isNull(this.entityClass)
                ? StrUtil.EMPTY
                : ReflectionUtil.getColumnName(this.entityClass, ORG_ID_PROPERTY);
    }

    /**
     * 单据是否存在
     *
     * <p>租户拦截器只补 tenant_id，同租户下按主键可直接命中其它组织的单据，
     * 因此存在性必须一并限定当前上下文组织。</p>
     *
     * @param orderId 单据ID
     * @return true/false
     */
    @Override
    public boolean isOrderExists(Long orderId) {
        if (Objects.isNull(orderId)) {
            return false;
        }
        QueryWrapper<T> eq = new QueryWrapper<T>()
                .eq(ReflectionCache.getFieldNamesWithColumnNames(entityClass), orderId);
        if (StrUtil.isNotEmpty(orgIdColumn)) {
            eq.eq(orgIdColumn, SecurityUtil.getUser().getOrgId());
        }
        return count(eq) > 0L;
    }
}
