package com.huake.erp.log.helper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.io.Serializable;

/**
 * 实体查询助手类
 * 基于 FieldChangeLogEntityEnum 枚举配置，通过 MyBatis Plus 的 BaseMapper 查询实体对象
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Slf4j
@Component
public class EntityQueryHelper {

    private final ApplicationContext applicationContext;

    public EntityQueryHelper(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    /**
     * 根据实体名称和ID查询实体对象
     *
     * @param entityName 实体名称（对应枚举中配置的 entityName）
     * @param entityId   实体主键ID
     * @return 实体对象，如果查询失败则返回 null
     */
    public Object queryEntity(String entityName, Long entityId) {
        if (entityName == null || entityId == null) {
            return null;
        }

        try {
            // 从枚举中获取实体类配置
            FieldChangeLogEntityEnum entityEnum = FieldChangeLogEntityEnum.getByEntityName(entityName);
            if (entityEnum == null) {
                log.warn("未找到实体映射配置: entityName={}", entityName);
                return null;
            }

            return queryEntityByClass(entityEnum.getEntityClass(), entityId);
        } catch (Exception e) {
            log.error("查询实体对象失败: entityName={}, entityId={}", entityName, entityId, e);
            return null;
        }
    }

    /**
     * 根据实体类和ID查询实体对象
     *
     * @param entityClass 实体类 Class 对象
     * @param entityId    实体主键ID
     * @return 实体对象，如果查询失败则返回 null
     */
    public Object queryEntityByClass(Class<?> entityClass, Serializable entityId) {
        if (entityClass == null || entityId == null) {
            return null;
        }

        try {
            // 获取 Mapper Bean
            // MyBatis Plus 的 Mapper 命名规范：实体类名 + Mapper
            // 例如：InqSaleInquiry -> InqSaleInquiryMapper
            String mapperBeanName = getMapperBeanName(entityClass);
            BaseMapper<?> mapper = getMapper(mapperBeanName);

            if (mapper == null) {
                log.warn("未找到 Mapper: entityClass={}, mapperBeanName={}",
                        entityClass.getSimpleName(), mapperBeanName);
                return null;
            }

            // 调用 selectById 方法
            return mapper.selectById(entityId);
        } catch (Exception e) {
            log.error("查询实体对象失败: entityClass={}, entityId={}",
                    entityClass.getSimpleName(), entityId, e);
            return null;
        }
    }

    /**
     * 获取 Mapper Bean 名称
     * 规则：实体类简单名称首字母小写 + "Mapper"
     * 例如：InqSaleInquiry -> inqSaleInquiryMapper
     *
     * @param entityClass 实体类 Class 对象
     * @return Mapper Bean 名称
     */
    private String getMapperBeanName(Class<?> entityClass) {
        String simpleName = entityClass.getSimpleName();
        // 首字母小写
        String beanPrefix = Character.toLowerCase(simpleName.charAt(0)) + simpleName.substring(1);
        return beanPrefix + "Mapper";
    }

    /**
     * 从 Spring 容器中获取 Mapper Bean
     *
     * @param mapperBeanName Mapper Bean 名称
     * @return BaseMapper 实例，如果找不到则返回 null
     */
    @SuppressWarnings("unchecked")
    private BaseMapper<?> getMapper(String mapperBeanName) {
        try {
            return (BaseMapper<?>) applicationContext.getBean(mapperBeanName);
        } catch (Exception e) {
            log.debug("获取 Mapper Bean 失败: mapperBeanName={}", mapperBeanName);
            return null;
        }
    }
}
