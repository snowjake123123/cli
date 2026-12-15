package com.huake.erp.common.config.agent;

import cn.hutool.core.util.IdUtil;
import cn.hutool.crypto.SecureUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.model.base.constants.AgentCons;
import org.springframework.stereotype.Service;

/**
 * AI Agent 确认令牌：签发、读取、抢占执行、缓存结果
 *
 * @author kian
 * @since 2026-10-20
 */
@Service
public class AgentConfirmTokenService {

    /**
     * 计算请求体哈希：服务端对反序列化后的入参按字段名排序序列化，客户端无需参与
     *
     * @param reqVo 入参
     * @return SHA-256 十六进制
     */
    public String bodyHash(Object reqVo) {
        String canonical = JSON.toJSONString(JSON.toJSON(reqVo), JSONWriter.Feature.MapSortField);
        return SecureUtil.sha256(canonical);
    }

    /**
     * 签发确认令牌
     *
     * @param record 令牌记录
     * @return 确认令牌
     */
    public String issue(AgentConfirmRecord record) {
        String token = AgentCons.CONFIRM_TOKEN_PREFIX + IdUtil.fastSimpleUUID();
        record.setIssuedAt(System.currentTimeMillis());
        RedisUtil.strSet(AgentCons.CACHE_CONFIRM + token, record, AgentCons.CONFIRM_TOKEN_TTL_SECONDS);
        return token;
    }

    /**
     * 读取令牌记录
     *
     * @param token 确认令牌
     * @return 记录，不存在返回 null
     */
    public AgentConfirmRecord get(String token) {
        return RedisUtil.strGet(AgentCons.CACHE_CONFIRM + token);
    }

    /**
     * 抢占执行权，防止同一令牌并发执行
     *
     * @param token 确认令牌
     * @return 是否抢占成功
     */
    public boolean lock(String token) {
        return Boolean.TRUE.equals(RedisUtil.strSetIfAbsent(AgentCons.CACHE_CONFIRM_LOCK + token, "1",
                AgentCons.CONFIRM_TOKEN_TTL_SECONDS));
    }

    /**
     * 释放执行权（执行失败时允许重试）
     *
     * @param token 确认令牌
     */
    public void unlock(String token) {
        RedisUtil.delete(AgentCons.CACHE_CONFIRM_LOCK + token);
    }

    /**
     * 执行成功：缓存结果数据并作废令牌
     *
     * @param token    确认令牌
     * @param dataJson 结果数据 JSON
     */
    public void complete(String token, String dataJson) {
        RedisUtil.strSet(AgentCons.CACHE_CONFIRM_RESULT + token, dataJson == null ? "null" : dataJson,
                AgentCons.CONFIRM_TOKEN_TTL_SECONDS);
        RedisUtil.delete(AgentCons.CACHE_CONFIRM + token);
    }

    /**
     * 已执行成功的结果数据 JSON
     *
     * @param token 确认令牌
     * @return 结果 JSON，未执行返回 null
     */
    public String result(String token) {
        return RedisUtil.strGet(AgentCons.CACHE_CONFIRM_RESULT + token);
    }
}
