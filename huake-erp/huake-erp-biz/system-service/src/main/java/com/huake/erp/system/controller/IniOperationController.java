package com.huake.erp.system.controller;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 初始化操作类
 *
 * @author heyangyang
 * @since 2025-03-19
 */
@Slf4j
@RestController
@RequestMapping("/infra/")
@Api(tags = "初始化数据")
public class IniOperationController {

    /**
     * 按模式分批删除 Redis 键，需登录
     *
     * @param pattern Redis 匹配模式，原样使用，如 jh_erp:ten:*:menu
     * @return 已删除的键数量
     */
    @PostMapping("del/by/pattern")
    @ApiOperation(value = "按模式分批删除Redis键")
    public BaseResult<Long> delRedisCacheByPattern(@RequestParam("pattern") String pattern) {
        if (CharSequenceUtil.isBlank(pattern)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        long deleted = RedisUtil.unlinkByPattern(pattern);
        log.info("按模式删除Redis键完成，pattern={}，删除{}个", pattern, deleted);
        return BaseResult.ofSuccess(deleted);
    }

}
