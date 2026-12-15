package com.huake.erp.log.support;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.handler.MybatisEditRecordTableNameHandler;
import com.huake.erp.model.system.entity.SysLog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 日志表 服务实现类
 *
 * @author liuzhouyang
 * @since 2023-01-01
 */
@Service
public class SysLogService extends ServiceImpl<SysLogMapper, SysLog> {

    /**
     * 如果未设置 默认为空
     */
    @Value("${mybatis-plus.configuration.variables.erp_db:}")
    private String erpDb;

    /**
     * 保存日志
     *
     * @param sysLog SysLog对象
     */
    public void saveLog(SysLog sysLog) {
        if (CharSequenceUtil.isNotBlank(erpDb)) {
            MybatisEditRecordTableNameHandler.setPrefixWithSchema(erpDb);
        }
        // 日志由 MQ 异步消费落库，消费线程没有登录上下文，租户以消息体携带的 tenantId 为准，
        // 不能依赖租户拦截器回查 SecurityUtil.getUser()，否则会因凭证过期异常导致消费失败。
        boolean previousIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            baseMapper.insert(sysLog);
        } finally {
            TenantIgnoreContext.setIgnore(previousIgnore);
        }
    }

}
